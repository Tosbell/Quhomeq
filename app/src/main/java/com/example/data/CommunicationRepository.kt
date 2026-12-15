package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Telephony
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.util.LruCache
import androidx.core.content.ContextCompat
import com.example.data.local.CallInteractionLogEntity
import com.example.data.local.CommInteractionDao
import com.example.data.local.CommInteractionDatabase
import com.example.data.local.MessageInteractionLogEntity
import com.example.model.AnswerControlStyle
import com.example.model.CallLogEntry
import com.example.model.CallLogType
import com.example.model.CallerAvatarShape
import com.example.model.ChatMessage
import com.example.model.CommunicationSuiteState
import com.example.model.ContactDisplayDesign
import com.example.model.ContactRecord
import com.example.model.ContactsDesignStyle
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.DefaultPhoneDesigns
import com.example.model.DesignBackgroundMode
import com.example.model.FontChoice
import com.example.model.IncomingCallLayout
import com.example.model.KeypadStyle
import com.example.model.ScheduledSmsMessage
import com.example.model.MessageBubbleStyle
import com.example.model.MessageHeaderStyle
import com.example.model.MessageThread
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import kotlin.enums.enumEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ContactCustomOverride(
    val key: String,
    val statusNote: String? = null,
    val isFavorite: Boolean? = null,
    val customAvatarFile: String? = null,
    val customCallBackgroundFile: String? = null,
    val customCallDesignId: String? = null,
    val customMessageDesignId: String? = null,
    val customContactDisplayDesignId: String? = null
)

class CommunicationRepository(
    private val context: Context,
    interactionDaoOverride: CommInteractionDao? = null
) {

    private val interactionDao: CommInteractionDao by lazy {
        interactionDaoOverride ?: CommInteractionDatabase.getInstance(context).commInteractionDao()
    }

    private val prefs: SharedPreferences by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val mediaDir: File by lazy {
        File(context.filesDir, "comm_media").apply { mkdirs() }
    }

    private val imageCacheMaxBytes = 16 * 1024 * 1024
    private val imageCache = object : LruCache<String, Bitmap>(imageCacheMaxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1024)
    }
    private val luminanceCache = ConcurrentHashMap<String, Float>()

    private val cacheLock = Any()
    private var cachedLocalContacts: List<ContactRecord>? = null
    private var cachedContactOverrides: Map<String, ContactCustomOverride>? = null
    @Volatile
    private var legacyLogsMigrated = false

    fun trimMemory(level: Int) {
        when {
            level >= 60 -> {
                imageCache.evictAll()
                luminanceCache.clear()
            }
            level >= 20 -> {
                imageCache.trimToSize(imageCacheMaxBytes / 3)
            }
            level >= 10 -> {
                imageCache.trimToSize(imageCacheMaxBytes / 2)
            }
        }
    }

    fun observeLocalCallLogs(): Flow<List<CallLogEntry>> = flow {
        emitAll(interactionDao.observeCallLogs().map { entities -> entities.map { it.toModel() } })
    }

    fun observeLocalMessageLogs(): Flow<List<ChatMessage>> = flow {
        emitAll(interactionDao.observeMessageLogs().map { entities -> entities.map { it.toModel() } })
    }

    // --- Permission & Role Helpers ---

    fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isDefaultDialer(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = context.getSystemService(RoleManager::class.java)
                rm?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                tm?.defaultDialerPackage == context.packageName
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun buildRequestDefaultDialerIntent(): Intent? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                } else {
                    null
                }
            } else {
                @Suppress("DEPRECATION")
                Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                    putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun placeSystemCall(phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return false
        return try {
            val uri = Uri.fromParts("tel", cleaned, null)
            if (hasPermission(Manifest.permission.CALL_PHONE)) {
                val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                if (tm != null && isDefaultDialer()) {
                    tm.placeCall(uri, null)
                    true
                } else {
                    val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(callIntent)
                    true
                }
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    // --- Media Storage (Zero-permission Photo Picker URIs -> private app files) ---

    suspend fun savePickedImage(uri: Uri, prefix: String, maxEdgePx: Int = 1280): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var decoded: Bitmap? = null
            var rotation = 0f

            // Single-FD seekable fast path avoids opening 3 separate ContentResolver streams
            val pfd = try {
                resolver.openFileDescriptor(uri, "r")
            } catch (_: Throwable) {
                null
            }
            if (pfd != null) {
                try {
                    pfd.use { descriptor ->
                        FileInputStream(descriptor.fileDescriptor).use { fis ->
                            val ch = fis.channel
                            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeStream(fis, null, boundsOpts)
                            if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                                var sampleSize = 1
                                while ((boundsOpts.outWidth / sampleSize) > maxEdgePx * 2 || (boundsOpts.outHeight / sampleSize) > maxEdgePx * 2) {
                                    sampleSize *= 2
                                }
                                ch.position(0L)
                                rotation = try {
                                    when (ExifInterface(descriptor.fileDescriptor).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                                        else -> 0f
                                    }
                                } catch (_: Throwable) {
                                    0f
                                }
                                ch.position(0L)
                                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                                decoded = BitmapFactory.decodeStream(fis, null, decodeOpts)
                            }
                        }
                    }
                } catch (_: Throwable) {
                    decoded = null
                }
            }

            if (decoded == null) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

                var sampleSize = 1
                while ((boundsOpts.outWidth / sampleSize) > maxEdgePx * 2 || (boundsOpts.outHeight / sampleSize) > maxEdgePx * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                    ?: return@withContext null

                rotation = try {
                    resolver.openInputStream(uri)?.use { input ->
                        when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Throwable) {
                    0f
                }
            }

            val baseDecoded = decoded ?: return@withContext null
            val oriented = if (rotation != 0f) {
                val m = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(baseDecoded, 0, 0, baseDecoded.width, baseDecoded.height, m, true)
                if (rotated != baseDecoded) baseDecoded.recycle()
                rotated
            } else {
                baseDecoded
            }

            val scale = minOf(
                1f,
                maxEdgePx.toFloat() / maxOf(oriented.width, oriented.height).coerceAtLeast(1)
            )
            val finalBmp = if (scale < 0.99f) {
                val scaled = Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * scale).toInt().coerceAtLeast(1),
                    (oriented.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled != oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }

            val safePrefix = prefix.replace(REGEX_SAFE_PREFIX, "_").ifBlank { "img" }
            val fileName = "${safePrefix}_${UUID.randomUUID().toString().take(8)}.jpg"
            val outFile = File(mediaDir, fileName)
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            imageCache.put("file:$fileName", finalBmp)
            luminanceCache[fileName] = computeBitmapLuminance(finalBmp)
            fileName
        } catch (_: Throwable) {
            null
        }
    }

    fun peekImage(fileOrUri: String?): Bitmap? {
        if (fileOrUri.isNullOrBlank()) return null
        return imageCache.get("file:$fileOrUri") ?: imageCache.get("uri:$fileOrUri")
    }

    suspend fun loadLocalImage(fileName: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (fileName.isNullOrBlank()) return@withContext null
        val key = "file:$fileName"
        imageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        try {
            val safeName = File(fileName).name
            val file = File(mediaDir, safeName)
            val canonicalRoot = mediaDir.canonicalPath + File.separator
            if (!file.canonicalPath.startsWith(canonicalRoot) || !file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
            imageCache.put(key, bmp)
            if (!luminanceCache.containsKey(fileName)) {
                luminanceCache[fileName] = computeBitmapLuminance(bmp)
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadContentUriImage(uriString: String?, maxEdgePx: Int = 256): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString.isNullOrBlank()) return@withContext null
        val key = "uri:$uriString"
        imageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        try {
            val uri = Uri.parse(uriString)
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim > 0) {
                while (maxDim / sampleSize > maxEdgePx * 2) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return@withContext null
            imageCache.put(key, bmp)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun computeBitmapLuminance(bitmap: Bitmap): Float {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return 0.35f
        return try {
            val stepX = (bitmap.width / 12).coerceAtLeast(1)
            val stepY = (bitmap.height / 12).coerceAtLeast(1)
            var sum = 0.0
            var count = 0
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    val p = bitmap.getPixel(x, y)
                    val r = ((p shr 16) and 0xFF) / 255.0
                    val g = ((p shr 8) and 0xFF) / 255.0
                    val b = (p and 0xFF) / 255.0
                    sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                    count++
                    x += stepX
                }
                y += stepY
            }
            if (count > 0) (sum / count).toFloat().coerceIn(0f, 1f) else 0.35f
        } catch (_: Throwable) {
            0.35f
        }
    }

    /**
     * Pure O(1) memory lookup — never decodes or samples pixels on the Main thread.
     */
    fun peekImageLuminance(fileName: String?): Float? {
        if (fileName.isNullOrBlank()) return null
        return luminanceCache[fileName]
    }

    suspend fun getLocalImageLuminance(fileName: String?): Float? = withContext(Dispatchers.IO) {
        if (fileName.isNullOrBlank()) return@withContext null
        luminanceCache[fileName]?.let { return@withContext it }
        val bmp = loadLocalImage(fileName) ?: return@withContext null
        luminanceCache[fileName] ?: computeBitmapLuminance(bmp).also { luminanceCache[fileName] = it }
    }

    // --- Suite Designs State Persistence ---

    suspend fun loadSuiteState(): CommunicationSuiteState = withContext(Dispatchers.IO) {
        val raw = prefs.getString(KEY_SUITE_JSON, null) ?: return@withContext CommunicationSuiteState()
        parseSuiteState(raw)
    }

    suspend fun saveSuiteState(state: CommunicationSuiteState) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_SUITE_JSON, serializeSuiteState(state)).apply()
    }

    fun exportThemesBackupJson(state: CommunicationSuiteState): JSONObject {
        val suiteObj = JSONObject(serializeSuiteState(state))
        val overridesObj = JSONObject()
        loadContactOverrides().forEach { (key, ov) ->
            if (ov.customCallDesignId != null || ov.customMessageDesignId != null || ov.customContactDisplayDesignId != null) {
                overridesObj.put(
                    key,
                    JSONObject().apply {
                        if (ov.customCallDesignId != null) put("customCallDesignId", ov.customCallDesignId)
                        if (ov.customMessageDesignId != null) put("customMessageDesignId", ov.customMessageDesignId)
                        if (ov.customContactDisplayDesignId != null) put("customContactDisplayDesignId", ov.customContactDisplayDesignId)
                    }
                )
            }
        }
        return JSONObject().apply {
            put("suiteState", suiteObj)
            put("contactThemeOverrides", overridesObj)
        }
    }

    suspend fun importThemesBackupJson(obj: JSONObject): CommunicationSuiteState? = withContext(Dispatchers.IO) {
        try {
            val suiteObj = obj.optJSONObject("suiteState") ?: return@withContext null
            val parsed = parseSuiteState(suiteObj.toString())
            // Sanitize device-local image filenames that don't exist on the target device
            val sanitizedPhone = parsed.phoneDesigns.map { d ->
                val bgExists = d.backgroundImageFile != null && File(mediaDir, d.backgroundImageFile).exists()
                val avExists = d.defaultCallerAvatarFile != null && File(mediaDir, d.defaultCallerAvatarFile).exists()
                d.copy(
                    backgroundMode = if (d.backgroundMode == DesignBackgroundMode.CUSTOM_PHOTO && !bgExists) {
                        DesignBackgroundMode.GRADIENT
                    } else d.backgroundMode,
                    backgroundImageFile = if (bgExists) d.backgroundImageFile else null,
                    defaultCallerAvatarFile = if (avExists) d.defaultCallerAvatarFile else null
                )
            }
            val sanitizedMsg = parsed.messagingDesigns.map { d ->
                val bgExists = d.backgroundImageFile != null && File(mediaDir, d.backgroundImageFile).exists()
                d.copy(
                    backgroundMode = if (d.backgroundMode == DesignBackgroundMode.CUSTOM_PHOTO && !bgExists) {
                        DesignBackgroundMode.SOLID
                    } else d.backgroundMode,
                    backgroundImageFile = if (bgExists) d.backgroundImageFile else null
                )
            }
            val restored = parsed.copy(
                phoneDesigns = sanitizedPhone,
                messagingDesigns = sanitizedMsg
            )
            saveSuiteState(restored)

            obj.optJSONObject("contactThemeOverrides")?.let { ovObj ->
                val existing = loadContactOverrides().toMutableMap()
                ovObj.keys().forEach { key ->
                    val entry = ovObj.optJSONObject(key) ?: return@forEach
                    val cur = existing[key] ?: ContactCustomOverride(key = key)
                    existing[key] = cur.copy(
                        customCallDesignId = entry.optString("customCallDesignId").takeIf { it.isNotBlank() && it != "null" } ?: cur.customCallDesignId,
                        customMessageDesignId = entry.optString("customMessageDesignId").takeIf { it.isNotBlank() && it != "null" } ?: cur.customMessageDesignId,
                        customContactDisplayDesignId = entry.optString("customContactDisplayDesignId").takeIf { it.isNotBlank() && it != "null" } ?: cur.customContactDisplayDesignId
                    )
                }
                saveContactOverrides(existing)
            }
            restored
        } catch (_: Throwable) {
            null
        }
    }

    fun serializeSuiteState(state: CommunicationSuiteState): String {
        val root = JSONObject().apply {
            put("activePhoneDesignId", state.activePhoneDesignId)
            put("activeMessagingDesignId", state.activeMessagingDesignId)
            put("contactsDesignStyle", state.contactsDesignStyle.name)
            put("activeContactDesignId", state.activeContactDesignId)
            put("interceptSystemPhoneIcons", state.interceptSystemPhoneIcons)
            put("blockedNumbers", JSONArray(state.blockedNumbers.toList()))
            put("silenceUnknownCallers", state.silenceUnknownCallers)
            put("quickDeclineMessages", JSONArray(state.quickDeclineMessages))
            put("speedDialMap", JSONObject().apply {
                state.speedDialMap.forEach { (digit, num) -> put(digit.toString(), num) }
            })
            if (state.selectedSimSlot != null) put("selectedSimSlot", state.selectedSimSlot)
            put("pinnedThreadAddresses", JSONArray(state.pinnedThreadAddresses.toList()))
            put("scheduledMessages", JSONArray().apply {
                state.scheduledMessages.forEach { sm ->
                    put(JSONObject().apply {
                        put("id", sm.id)
                        put("address", sm.address)
                        put("displayName", sm.displayName)
                        put("body", sm.body)
                        put("scheduledAtMillis", sm.scheduledAtMillis)
                        if (sm.simSlot != null) put("simSlot", sm.simSlot)
                    })
                }
            })
            put("phoneDesigns", JSONArray().apply {
                state.phoneDesigns.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("isBuiltIn", d.isBuiltIn)
                        put("keypadStyle", d.keypadStyle.name)
                        put("callLayout", d.callLayout.name)
                        put("answerControlStyle", d.answerControlStyle.name)
                        put("backgroundMode", d.backgroundMode.name)
                        put("backgroundColorHex", d.backgroundColorHex)
                        put("backgroundSecondaryHex", d.backgroundSecondaryHex)
                        if (d.backgroundImageFile != null) put("backgroundImageFile", d.backgroundImageFile)
                        put("backgroundDimAlpha", d.backgroundDimAlpha.toDouble())
                        put("surfaceColorHex", d.surfaceColorHex)
                        put("onSurfaceColorHex", d.onSurfaceColorHex)
                        put("primaryAccentHex", d.primaryAccentHex)
                        put("declineAccentHex", d.declineAccentHex)
                        put("avatarShape", d.avatarShape.name)
                        put("showAvatarRing", d.showAvatarRing)
                        if (d.defaultCallerAvatarFile != null) put("defaultCallerAvatarFile", d.defaultCallerAvatarFile)
                        put("fontChoice", d.fontChoice.name)
                    })
                }
            })
            put("messagingDesigns", JSONArray().apply {
                state.messagingDesigns.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("isBuiltIn", d.isBuiltIn)
                        put("headerStyle", d.headerStyle.name)
                        put("bubbleStyle", d.bubbleStyle.name)
                        put("bubbleCornerDp", d.bubbleCornerDp)
                        put("backgroundMode", d.backgroundMode.name)
                        put("headerColorHex", d.headerColorHex)
                        put("headerTextHex", d.headerTextHex)
                        put("canvasColorHex", d.canvasColorHex)
                        put("canvasSecondaryHex", d.canvasSecondaryHex)
                        if (d.backgroundImageFile != null) put("backgroundImageFile", d.backgroundImageFile)
                        put("backgroundDimAlpha", d.backgroundDimAlpha.toDouble())
                        put("incomingBubbleHex", d.incomingBubbleHex)
                        put("incomingTextHex", d.incomingTextHex)
                        put("outgoingBubbleHex", d.outgoingBubbleHex)
                        put("outgoingTextHex", d.outgoingTextHex)
                        put("accentColorHex", d.accentColorHex)
                        put("fontChoice", d.fontChoice.name)
                        put("showAvatarsInChat", d.showAvatarsInChat)
                        put("showTimestamps", d.showTimestamps)
                        put("showCurvedAttachmentDock", d.showCurvedAttachmentDock)
                    })
                }
            })
            put("contactDisplayDesigns", JSONArray().apply {
                state.contactDisplayDesigns.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("isBuiltIn", d.isBuiltIn)
                        put("layoutStyle", d.layoutStyle.name)
                        put("headerColorHex", d.headerColorHex)
                        put("headerTextHex", d.headerTextHex)
                        put("backgroundColorHex", d.backgroundColorHex)
                        put("cardColorHex", d.cardColorHex)
                        put("primaryTextHex", d.primaryTextHex)
                        put("secondaryTextHex", d.secondaryTextHex)
                        put("accentColorHex", d.accentColorHex)
                        put("actionPillColorHex", d.actionPillColorHex)
                        put("avatarShape", d.avatarShape.name)
                        put("showFavoriteCarousel", d.showFavoriteCarousel)
                        put("showAlphabetRail", d.showAlphabetRail)
                        put("showStatusSubtitle", d.showStatusSubtitle)
                        put("fontChoice", d.fontChoice.name)
                    })
                }
            })
        }
        return root.toString()
    }

    fun parseSuiteState(raw: String): CommunicationSuiteState {
        return try {
            val o = JSONObject(raw)
            val phoneDesigns = mutableListOf<PhoneCallDesign>()
            o.optJSONArray("phoneDesigns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    phoneDesigns.add(
                        PhoneCallDesign(
                            id = id,
                            name = item.optString("name", "Custom Design").ifBlank { "Custom Design" },
                            isBuiltIn = item.optBoolean("isBuiltIn", false),
                            keypadStyle = enumOrDefault(item.optString("keypadStyle"), KeypadStyle.CIRCULAR_FLAT),
                            callLayout = enumOrDefault(item.optString("callLayout"), IncomingCallLayout.CLASSIC_GRID),
                            answerControlStyle = enumOrDefault(item.optString("answerControlStyle"), AnswerControlStyle.DUAL_BUTTONS),
                            backgroundMode = enumOrDefault(item.optString("backgroundMode"), DesignBackgroundMode.SOLID),
                            backgroundColorHex = item.optLong("backgroundColorHex", 0xFF141517),
                            backgroundSecondaryHex = item.optLong("backgroundSecondaryHex", 0xFF23262E),
                            backgroundImageFile = item.optString("backgroundImageFile").takeIf { it.isNotBlank() && it != "null" },
                            backgroundDimAlpha = item.optDouble("backgroundDimAlpha", 0.38).toFloat().coerceIn(0f, 0.85f),
                            surfaceColorHex = item.optLong("surfaceColorHex", 0xFF525458),
                            onSurfaceColorHex = item.optLong("onSurfaceColorHex", 0xFFF8FAFC),
                            primaryAccentHex = item.optLong("primaryAccentHex", 0xFF22C55E),
                            declineAccentHex = item.optLong("declineAccentHex", 0xFFEF4444),
                            avatarShape = enumOrDefault(item.optString("avatarShape"), CallerAvatarShape.CIRCLE),
                            showAvatarRing = item.optBoolean("showAvatarRing", true),
                            defaultCallerAvatarFile = item.optString("defaultCallerAvatarFile").takeIf { it.isNotBlank() && it != "null" },
                            fontChoice = enumOrDefault(item.optString("fontChoice"), FontChoice.PLUS_JAKARTA_SANS)
                        )
                    )
                }
            }
            val finalPhoneDesigns = phoneDesigns.ifEmpty { DefaultPhoneDesigns.presets() }

            val msgDesigns = mutableListOf<MessagingDesign>()
            o.optJSONArray("messagingDesigns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    msgDesigns.add(
                        MessagingDesign(
                            id = id,
                            name = item.optString("name", "Custom Chat").ifBlank { "Custom Chat" },
                            isBuiltIn = item.optBoolean("isBuiltIn", false),
                            headerStyle = enumOrDefault(item.optString("headerStyle"), MessageHeaderStyle.CURVED_WAVE),
                            bubbleStyle = enumOrDefault(item.optString("bubbleStyle"), MessageBubbleStyle.ROUNDED_TAIL),
                            bubbleCornerDp = item.optInt("bubbleCornerDp", 18).coerceIn(6, 26),
                            backgroundMode = enumOrDefault(item.optString("backgroundMode"), DesignBackgroundMode.SOLID),
                            headerColorHex = item.optLong("headerColorHex", 0xFF191E3A),
                            headerTextHex = item.optLong("headerTextHex", 0xFFFFFFFF),
                            canvasColorHex = item.optLong("canvasColorHex", 0xFFF4F6FB),
                            canvasSecondaryHex = item.optLong("canvasSecondaryHex", 0xFFE5EBF7),
                            backgroundImageFile = item.optString("backgroundImageFile").takeIf { it.isNotBlank() && it != "null" },
                            backgroundDimAlpha = item.optDouble("backgroundDimAlpha", 0.28).toFloat().coerceIn(0f, 0.85f),
                            incomingBubbleHex = item.optLong("incomingBubbleHex", 0xFFE8EEF9),
                            incomingTextHex = item.optLong("incomingTextHex", 0xFF1D243B),
                            outgoingBubbleHex = item.optLong("outgoingBubbleHex", 0xFFF44D5A),
                            outgoingTextHex = item.optLong("outgoingTextHex", 0xFFFFFFFF),
                            accentColorHex = item.optLong("accentColorHex", 0xFFF44D5A),
                            fontChoice = enumOrDefault(item.optString("fontChoice"), FontChoice.PLUS_JAKARTA_SANS),
                            showAvatarsInChat = item.optBoolean("showAvatarsInChat", true),
                            showTimestamps = item.optBoolean("showTimestamps", true),
                            showCurvedAttachmentDock = item.optBoolean("showCurvedAttachmentDock", true)
                        )
                    )
                }
            }
            val finalMsgDesigns = msgDesigns.ifEmpty { DefaultMessagingDesigns.presets() }

            val contactDesigns = mutableListOf<ContactDisplayDesign>()
            o.optJSONArray("contactDisplayDesigns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    contactDesigns.add(
                        ContactDisplayDesign(
                            id = id,
                            name = item.optString("name", "Custom Contacts").ifBlank { "Custom Contacts" },
                            isBuiltIn = item.optBoolean("isBuiltIn", false),
                            layoutStyle = enumOrDefault(item.optString("layoutStyle"), ContactsDesignStyle.AIRY_CAROUSEL),
                            headerColorHex = item.optLong("headerColorHex", 0xFFF5F6F8),
                            headerTextHex = item.optLong("headerTextHex", 0xFF1E2433),
                            backgroundColorHex = item.optLong("backgroundColorHex", 0xFFF5F6F8),
                            cardColorHex = item.optLong("cardColorHex", 0xFFFFFFFF),
                            primaryTextHex = item.optLong("primaryTextHex", 0xFF1E2433),
                            secondaryTextHex = item.optLong("secondaryTextHex", 0xFF64748B),
                            accentColorHex = item.optLong("accentColorHex", 0xFF53E38B),
                            actionPillColorHex = item.optLong("actionPillColorHex", 0xFF55BEFA),
                            avatarShape = enumOrDefault(item.optString("avatarShape"), CallerAvatarShape.CIRCLE),
                            showFavoriteCarousel = item.optBoolean("showFavoriteCarousel", true),
                            showAlphabetRail = item.optBoolean("showAlphabetRail", true),
                            showStatusSubtitle = item.optBoolean("showStatusSubtitle", true),
                            fontChoice = enumOrDefault(item.optString("fontChoice"), FontChoice.PLUS_JAKARTA_SANS)
                        )
                    )
                }
            }
            val finalContactDesigns = contactDesigns.ifEmpty { DefaultContactDisplayDesigns.presets() }

            val activePhoneId = o.optString("activePhoneDesignId", finalPhoneDesigns.first().id)
                .takeIf { id -> finalPhoneDesigns.any { it.id == id } }
                ?: finalPhoneDesigns.first().id
            val activeMsgId = o.optString("activeMessagingDesignId", finalMsgDesigns.first().id)
                .takeIf { id -> finalMsgDesigns.any { it.id == id } }
                ?: finalMsgDesigns.first().id
            val parsedStyle = enumOrDefault(o.optString("contactsDesignStyle"), ContactsDesignStyle.AIRY_CAROUSEL)
            val activeContactId = o.optString("activeContactDesignId", "")
                .takeIf { id -> finalContactDesigns.any { it.id == id } }
                ?: finalContactDesigns.firstOrNull { it.layoutStyle == parsedStyle }?.id
                ?: finalContactDesigns.first().id
            val activeContactDesign = finalContactDesigns.first { it.id == activeContactId }

            val blockedSet = buildSet {
                o.optJSONArray("blockedNumbers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotBlank()) add(v)
                    }
                }
            }
            val quickDeclines = buildList {
                o.optJSONArray("quickDeclineMessages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotBlank()) add(v)
                    }
                }
            }.ifEmpty { CommunicationSuiteState().quickDeclineMessages }
            val speedDials = buildMap {
                o.optJSONObject("speedDialMap")?.let { obj ->
                    obj.keys().forEach { k ->
                        val d = k.toIntOrNull()
                        val num = obj.optString(k).trim()
                        if (d != null && d in 2..9 && num.isNotBlank()) put(d, num)
                    }
                }
            }
            val pinnedThreads = buildSet {
                o.optJSONArray("pinnedThreadAddresses")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotBlank()) add(v)
                    }
                }
            }
            val scheduled = buildList {
                o.optJSONArray("scheduledMessages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val addr = item.optString("address").takeIf { it.isNotBlank() } ?: continue
                        val body = item.optString("body").takeIf { it.isNotBlank() } ?: continue
                        add(
                            ScheduledSmsMessage(
                                id = id,
                                address = addr,
                                displayName = item.optString("displayName").ifBlank { addr },
                                body = body,
                                scheduledAtMillis = item.optLong("scheduledAtMillis", 0L),
                                simSlot = if (item.has("simSlot") && !item.isNull("simSlot")) item.optInt("simSlot") else null
                            )
                        )
                    }
                }
            }

            CommunicationSuiteState(
                activePhoneDesignId = activePhoneId,
                phoneDesigns = finalPhoneDesigns,
                activeMessagingDesignId = activeMsgId,
                messagingDesigns = finalMsgDesigns,
                contactsDesignStyle = activeContactDesign.layoutStyle,
                activeContactDesignId = activeContactId,
                contactDisplayDesigns = finalContactDesigns,
                interceptSystemPhoneIcons = o.optBoolean("interceptSystemPhoneIcons", true),
                blockedNumbers = blockedSet,
                silenceUnknownCallers = o.optBoolean("silenceUnknownCallers", false),
                quickDeclineMessages = quickDeclines,
                speedDialMap = speedDials,
                selectedSimSlot = if (o.has("selectedSimSlot") && !o.isNull("selectedSimSlot")) o.optInt("selectedSimSlot") else null,
                pinnedThreadAddresses = pinnedThreads,
                scheduledMessages = scheduled
            )
        } catch (_: Throwable) {
            CommunicationSuiteState()
        }
    }

    // --- Contacts (Real Device Contacts + Local Contacts + Per-Contact Call Visual Overrides) ---

    suspend fun loadMergedContacts(): List<ContactRecord> = withContext(Dispatchers.IO) {
        val overrides = loadContactOverrides()
        val localContacts = loadLocalContacts()
        val deviceContacts = if (hasPermission(Manifest.permission.READ_CONTACTS)) {
            queryDeviceContacts()
        } else {
            emptyList()
        }
        val merged = linkedMapOf<String, ContactRecord>()
        deviceContacts.forEach { contact ->
            val key = normalizePhoneKey(contact.phoneNumber).ifBlank { contact.id }
            val ov = overrides[contact.id] ?: overrides[key]
            merged[key] = contact.copy(
                statusNote = ov?.statusNote ?: contact.statusNote,
                isFavorite = ov?.isFavorite ?: contact.isFavorite,
                customAvatarFile = ov?.customAvatarFile ?: contact.customAvatarFile,
                customCallBackgroundFile = ov?.customCallBackgroundFile ?: contact.customCallBackgroundFile,
                customCallDesignId = ov?.customCallDesignId ?: contact.customCallDesignId,
                customMessageDesignId = ov?.customMessageDesignId ?: contact.customMessageDesignId,
                customContactDisplayDesignId = ov?.customContactDisplayDesignId ?: contact.customContactDisplayDesignId
            )
        }
        localContacts.forEach { local ->
            val key = normalizePhoneKey(local.phoneNumber).ifBlank { local.id }
            val existing = merged[key]
            val ov = overrides[local.id] ?: overrides[key]
            if (existing == null) {
                merged[key] = local.copy(
                    statusNote = ov?.statusNote ?: local.statusNote,
                    isFavorite = ov?.isFavorite ?: local.isFavorite,
                    customAvatarFile = ov?.customAvatarFile ?: local.customAvatarFile,
                    customCallBackgroundFile = ov?.customCallBackgroundFile ?: local.customCallBackgroundFile,
                    customCallDesignId = ov?.customCallDesignId ?: local.customCallDesignId,
                    customMessageDesignId = ov?.customMessageDesignId ?: local.customMessageDesignId,
                    customContactDisplayDesignId = ov?.customContactDisplayDesignId ?: local.customContactDisplayDesignId
                )
            } else {
                merged[key] = existing.copy(
                    statusNote = ov?.statusNote ?: local.statusNote.ifBlank { existing.statusNote },
                    isFavorite = ov?.isFavorite ?: (existing.isFavorite || local.isFavorite),
                    customAvatarFile = ov?.customAvatarFile ?: local.customAvatarFile ?: existing.customAvatarFile,
                    customCallBackgroundFile = ov?.customCallBackgroundFile ?: local.customCallBackgroundFile ?: existing.customCallBackgroundFile,
                    customCallDesignId = ov?.customCallDesignId ?: local.customCallDesignId ?: existing.customCallDesignId,
                    customMessageDesignId = ov?.customMessageDesignId ?: local.customMessageDesignId ?: existing.customMessageDesignId,
                    customContactDisplayDesignId = ov?.customContactDisplayDesignId ?: local.customContactDisplayDesignId ?: existing.customContactDisplayDesignId
                )
            }
        }
        merged.values.sortedBy { it.name.lowercase() }
    }

    private fun queryDeviceContacts(): List<ContactRecord> {
        val results = linkedMapOf<String, ContactRecord>()
        try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED
            )
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val args = Bundle().apply {
                    putStringArray(
                        ContentResolver.QUERY_ARG_SORT_COLUMNS,
                        arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                    )
                    putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_ASCENDING)
                    putInt(ContentResolver.QUERY_ARG_LIMIT, 450)
                }
                try {
                    context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        projection,
                        args,
                        null
                    )
                } catch (_: Throwable) {
                    context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        projection,
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
                    )
                }
            } else {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
                )
            }
            cursor?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                while (c.moveToNext() && results.size < 400) {
                    val cid = if (idIdx >= 0) c.getString(idIdx) else continue
                    val number = if (numIdx >= 0) c.getString(numIdx)?.trim().orEmpty() else ""
                    if (number.isBlank()) continue
                    val name = (if (nameIdx >= 0) c.getString(nameIdx) else null)?.takeIf { it.isNotBlank() } ?: number
                    val photoUri = if (photoIdx >= 0) c.getString(photoIdx) else null
                    val starred = if (starIdx >= 0) c.getInt(starIdx) == 1 else false
                    val key = normalizePhoneKey(number).ifBlank { cid }
                    if (!results.containsKey(key)) {
                        results[key] = ContactRecord(
                            id = "dev_$cid",
                            name = name,
                            phoneNumber = number,
                            statusNote = "Mobile",
                            isFavorite = starred,
                            isFromDevice = true,
                            devicePhotoUri = photoUri
                        )
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return results.values.toList()
    }

    suspend fun saveContactRecord(contact: ContactRecord, alsoWriteToDevice: Boolean = true) = withContext(Dispatchers.IO) {
        val localList = loadLocalContacts().toMutableList()
        val idx = localList.indexOfFirst { it.id == contact.id }
        if (idx >= 0) {
            localList[idx] = contact
        } else {
            localList.add(contact)
        }
        saveLocalContacts(localList)

        val key = normalizePhoneKey(contact.phoneNumber).ifBlank { contact.id }
        val overrides = loadContactOverrides().toMutableMap()
        overrides[key] = ContactCustomOverride(
            key = key,
            statusNote = contact.statusNote,
            isFavorite = contact.isFavorite,
            customAvatarFile = contact.customAvatarFile,
            customCallBackgroundFile = contact.customCallBackgroundFile,
            customCallDesignId = contact.customCallDesignId,
            customMessageDesignId = contact.customMessageDesignId,
            customContactDisplayDesignId = contact.customContactDisplayDesignId
        )
        saveContactOverrides(overrides)

        if (alsoWriteToDevice && !contact.isFromDevice && hasPermission(Manifest.permission.WRITE_CONTACTS)) {
            insertContactToDevice(contact)
        }
    }

    private fun insertContactToDevice(contact: ContactRecord) {
        try {
            val ops = arrayListOf<ContentProviderOperation>()
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contact.name)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, contact.phoneNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
            )
            if (contact.email.isNotBlank()) {
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.DATA, contact.email)
                        .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_MOBILE)
                        .build()
                )
            }
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        } catch (_: Throwable) {
        }
    }

    suspend fun updateContactOverride(
        contact: ContactRecord,
        transform: (ContactCustomOverride) -> ContactCustomOverride
    ) = withContext(Dispatchers.IO) {
        val key = normalizePhoneKey(contact.phoneNumber).ifBlank { contact.id }
        val overrides = loadContactOverrides().toMutableMap()
        val current = overrides[key] ?: ContactCustomOverride(
            key = key,
            statusNote = contact.statusNote,
            isFavorite = contact.isFavorite,
            customAvatarFile = contact.customAvatarFile,
            customCallBackgroundFile = contact.customCallBackgroundFile,
            customCallDesignId = contact.customCallDesignId,
            customMessageDesignId = contact.customMessageDesignId,
            customContactDisplayDesignId = contact.customContactDisplayDesignId
        )
        val updated = transform(current)
        overrides[key] = updated
        saveContactOverrides(overrides)

        val localList = loadLocalContacts().toMutableList()
        val localIdx = localList.indexOfFirst { it.id == contact.id || normalizePhoneKey(it.phoneNumber) == key }
        if (localIdx >= 0) {
            localList[localIdx] = localList[localIdx].copy(
                statusNote = updated.statusNote ?: localList[localIdx].statusNote,
                isFavorite = updated.isFavorite ?: localList[localIdx].isFavorite,
                customAvatarFile = updated.customAvatarFile,
                customCallBackgroundFile = updated.customCallBackgroundFile,
                customCallDesignId = updated.customCallDesignId,
                customMessageDesignId = updated.customMessageDesignId,
                customContactDisplayDesignId = updated.customContactDisplayDesignId
            )
            saveLocalContacts(localList)
        }
    }

    suspend fun deleteLocalContact(contactId: String, phoneNumber: String) = withContext(Dispatchers.IO) {
        val key = normalizePhoneKey(phoneNumber)
        val localList = loadLocalContacts().filterNot { it.id == contactId || (key.isNotBlank() && normalizePhoneKey(it.phoneNumber) == key) }
        saveLocalContacts(localList)
        val overrides = loadContactOverrides().toMutableMap()
        overrides.remove(contactId)
        if (key.isNotBlank()) overrides.remove(key)
        saveContactOverrides(overrides)
    }

    private fun loadLocalContacts(): List<ContactRecord> {
        synchronized(cacheLock) {
            cachedLocalContacts?.let { return it }
        }
        val raw = prefs.getString(KEY_LOCAL_CONTACTS, null)
        val parsed = if (raw == null) {
            emptyList()
        } else {
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<ContactRecord>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name")
                    val phone = o.optString("phoneNumber")
                    if (id.isNotBlank() && phone.isNotBlank()) {
                        list.add(
                            ContactRecord(
                                id = id,
                                name = name.ifBlank { phone },
                                phoneNumber = phone,
                                email = o.optString("email", ""),
                                statusNote = o.optString("statusNote", "Available"),
                                isFavorite = o.optBoolean("isFavorite", false),
                                isFromDevice = false,
                                customAvatarFile = o.optString("customAvatarFile").takeIf { it.isNotBlank() && it != "null" },
                                customCallBackgroundFile = o.optString("customCallBackgroundFile").takeIf { it.isNotBlank() && it != "null" },
                                customCallDesignId = o.optString("customCallDesignId").takeIf { it.isNotBlank() && it != "null" },
                                customMessageDesignId = o.optString("customMessageDesignId").takeIf { it.isNotBlank() && it != "null" },
                                customContactDisplayDesignId = o.optString("customContactDisplayDesignId").takeIf { it.isNotBlank() && it != "null" },
                                lastInteractionTime = o.optLong("lastInteractionTime", 0L)
                            )
                        )
                    }
                }
                list
            } catch (_: Throwable) {
                emptyList()
            }
        }
        synchronized(cacheLock) { cachedLocalContacts = parsed }
        return parsed
    }

    private fun saveLocalContacts(list: List<ContactRecord>) {
        synchronized(cacheLock) { cachedLocalContacts = list.toList() }
        val arr = JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phoneNumber", c.phoneNumber)
                    put("email", c.email)
                    put("statusNote", c.statusNote)
                    put("isFavorite", c.isFavorite)
                    if (c.customAvatarFile != null) put("customAvatarFile", c.customAvatarFile)
                    if (c.customCallBackgroundFile != null) put("customCallBackgroundFile", c.customCallBackgroundFile)
                    if (c.customCallDesignId != null) put("customCallDesignId", c.customCallDesignId)
                    if (c.customMessageDesignId != null) put("customMessageDesignId", c.customMessageDesignId)
                    if (c.customContactDisplayDesignId != null) put("customContactDisplayDesignId", c.customContactDisplayDesignId)
                    put("lastInteractionTime", c.lastInteractionTime)
                })
            }
        }
        prefs.edit().putString(KEY_LOCAL_CONTACTS, arr.toString()).apply()
    }

    private fun loadContactOverrides(): Map<String, ContactCustomOverride> {
        synchronized(cacheLock) {
            cachedContactOverrides?.let { return it }
        }
        val raw = prefs.getString(KEY_CONTACT_OVERRIDES, null)
        val parsed = if (raw == null) {
            emptyMap()
        } else {
            try {
                val root = JSONObject(raw)
                val map = mutableMapOf<String, ContactCustomOverride>()
                root.keys().forEach { key ->
                    val o = root.optJSONObject(key) ?: return@forEach
                    map[key] = ContactCustomOverride(
                        key = key,
                        statusNote = o.optString("statusNote").takeIf { it.isNotBlank() && it != "null" },
                        isFavorite = if (o.has("isFavorite") && !o.isNull("isFavorite")) o.optBoolean("isFavorite") else null,
                        customAvatarFile = o.optString("customAvatarFile").takeIf { it.isNotBlank() && it != "null" },
                        customCallBackgroundFile = o.optString("customCallBackgroundFile").takeIf { it.isNotBlank() && it != "null" },
                        customCallDesignId = o.optString("customCallDesignId").takeIf { it.isNotBlank() && it != "null" },
                        customMessageDesignId = o.optString("customMessageDesignId").takeIf { it.isNotBlank() && it != "null" },
                        customContactDisplayDesignId = o.optString("customContactDisplayDesignId").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
                map
            } catch (_: Throwable) {
                emptyMap()
            }
        }
        synchronized(cacheLock) { cachedContactOverrides = parsed }
        return parsed
    }

    private fun saveContactOverrides(map: Map<String, ContactCustomOverride>) {
        synchronized(cacheLock) { cachedContactOverrides = map.toMap() }
        val root = JSONObject().apply {
            map.forEach { (k, v) ->
                put(k, JSONObject().apply {
                    if (v.statusNote != null) put("statusNote", v.statusNote)
                    if (v.isFavorite != null) put("isFavorite", v.isFavorite)
                    if (v.customAvatarFile != null) put("customAvatarFile", v.customAvatarFile)
                    if (v.customCallBackgroundFile != null) put("customCallBackgroundFile", v.customCallBackgroundFile)
                    if (v.customCallDesignId != null) put("customCallDesignId", v.customCallDesignId)
                    if (v.customMessageDesignId != null) put("customMessageDesignId", v.customMessageDesignId)
                    if (v.customContactDisplayDesignId != null) put("customContactDisplayDesignId", v.customContactDisplayDesignId)
                })
            }
        }
        prefs.edit().putString(KEY_CONTACT_OVERRIDES, root.toString()).apply()
    }

    // --- Call Logs (Room Private Local Database + Optional Device CallLog) ---

    suspend fun ensureLegacyLogsMigratedOnce() = withContext(Dispatchers.IO) {
        if (legacyLogsMigrated) return@withContext
        migrateLegacyLogsToRoomIfNeeded()
        legacyLogsMigrated = true
    }

    suspend fun loadMergedCallLogs(contacts: List<ContactRecord>): List<CallLogEntry> = withContext(Dispatchers.IO) {
        ensureLegacyLogsMigratedOnce()
        val local = interactionDao.getAllCallLogsOnce().map { it.toModel() }
        val device = if (hasPermission(Manifest.permission.READ_CALL_LOG)) queryDeviceCallLogs(contacts) else emptyList()
        (local + device)
            .sortedByDescending { it.timestamp }
            .take(150)
    }

    suspend fun loadDeviceCallLogs(contacts: List<ContactRecord>): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (hasPermission(Manifest.permission.READ_CALL_LOG)) queryDeviceCallLogs(contacts) else emptyList()
    }

    @SuppressLint("MissingPermission")
    private fun queryDeviceCallLogs(contacts: List<ContactRecord>): List<CallLogEntry> {
        val list = mutableListOf<CallLogEntry>()
        val byPhone = contacts.associateBy { normalizePhoneKey(it.phoneNumber) }
        try {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val args = Bundle().apply {
                    putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(CallLog.Calls.DATE))
                    putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                    putInt(ContentResolver.QUERY_ARG_LIMIT, 80)
                }
                try {
                    context.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, args, null)
                } catch (_: Throwable) {
                    context.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} DESC")
                }
            } else {
                context.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} DESC LIMIT 80")
            }
            cursor?.use { c ->
                val idIdx = c.getColumnIndex(CallLog.Calls._ID)
                val numIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeIdx = c.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = c.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = c.getColumnIndex(CallLog.Calls.DURATION)
                while (c.moveToNext() && list.size < 80) {
                    val number = if (numIdx >= 0) c.getString(numIdx)?.trim().orEmpty() else ""
                    if (number.isBlank()) continue
                    val matched = byPhone[normalizePhoneKey(number)]
                    val cachedName = if (nameIdx >= 0) c.getString(nameIdx)?.takeIf { it.isNotBlank() } else null
                    val rawType = if (typeIdx >= 0) c.getInt(typeIdx) else CallLog.Calls.OUTGOING_TYPE
                    val type = when (rawType) {
                        CallLog.Calls.INCOMING_TYPE -> CallLogType.INCOMING
                        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> CallLogType.MISSED
                        else -> CallLogType.OUTGOING
                    }
                    list.add(
                        CallLogEntry(
                            id = "devcall_${if (idIdx >= 0) c.getString(idIdx) else list.size}",
                            contactId = matched?.id,
                            name = matched?.name ?: cachedName ?: number,
                            phoneNumber = number,
                            type = type,
                            timestamp = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis(),
                            durationSeconds = if (durIdx >= 0) c.getInt(durIdx) else 0,
                            isFromDevice = true
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        }
        return list
    }

    suspend fun appendLocalCallLog(entry: CallLogEntry, isSimulatedPreview: Boolean = false) = withContext(Dispatchers.IO) {
        interactionDao.insertCallLog(CallInteractionLogEntity.fromModel(entry, isSimulatedPreview))
    }

    suspend fun deleteLocalCallLog(id: String) = withContext(Dispatchers.IO) {
        interactionDao.deleteCallLogById(id)
    }

    suspend fun clearAllLocalCallLogs() = withContext(Dispatchers.IO) {
        interactionDao.clearAllCallLogs()
        prefs.edit().remove(KEY_LOCAL_CALL_LOGS).apply()
    }

    suspend fun clearAllLocalInteractionLogs() = withContext(Dispatchers.IO) {
        interactionDao.clearAllCallLogs()
        interactionDao.clearAllMessageLogs()
        prefs.edit().remove(KEY_LOCAL_CALL_LOGS).remove(KEY_LOCAL_MESSAGES).apply()
    }

    private suspend fun migrateLegacyLogsToRoomIfNeeded() {
        val legacyCallsRaw = prefs.getString(KEY_LOCAL_CALL_LOGS, null)
        if (!legacyCallsRaw.isNullOrBlank()) {
            val legacy = parseLegacyLocalCallLogs(legacyCallsRaw)
            if (legacy.isNotEmpty()) {
                interactionDao.insertCallLogs(legacy.map { CallInteractionLogEntity.fromModel(it) })
            }
            prefs.edit().remove(KEY_LOCAL_CALL_LOGS).apply()
        }
        val legacyMsgsRaw = prefs.getString(KEY_LOCAL_MESSAGES, null)
        if (!legacyMsgsRaw.isNullOrBlank()) {
            val legacyMsgs = parseLegacyLocalMessages(legacyMsgsRaw)
            if (legacyMsgs.isNotEmpty()) {
                interactionDao.insertMessageLogs(legacyMsgs.map { MessageInteractionLogEntity.fromModel(it) })
            }
            prefs.edit().remove(KEY_LOCAL_MESSAGES).apply()
        }
    }

    private fun parseLegacyLocalCallLogs(raw: String): List<CallLogEntry> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<CallLogEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val number = o.optString("phoneNumber")
                if (number.isBlank()) continue
                list.add(
                    CallLogEntry(
                        id = o.optString("id", "lc_$i"),
                        contactId = o.optString("contactId").takeIf { it.isNotBlank() && it != "null" },
                        name = o.optString("name", number),
                        phoneNumber = number,
                        type = enumOrDefault(o.optString("type"), CallLogType.OUTGOING),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        durationSeconds = o.optInt("durationSeconds", 0),
                        isFromDevice = false
                    )
                )
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    // --- Messages / SMS (Room Private Local Database + Optional Device SMS Inbox) ---

    suspend fun loadMergedMessages(contacts: List<ContactRecord>): Pair<List<MessageThread>, Map<String, List<ChatMessage>>> =
        withContext(Dispatchers.IO) {
            migrateLegacyLogsToRoomIfNeeded()
            val localMsgs = interactionDao.getAllMessageLogsOnce().map { it.toModel() }
            val deviceMsgs = if (hasPermission(Manifest.permission.READ_SMS)) queryDeviceSms() else emptyList()
            buildThreadsAndGroupedMessages(localMsgs, deviceMsgs, contacts)
        }

    suspend fun loadDeviceSms(): List<ChatMessage> = withContext(Dispatchers.IO) {
        if (hasPermission(Manifest.permission.READ_SMS)) queryDeviceSms() else emptyList()
    }

    fun buildThreadsAndGroupedMessages(
        localMsgs: List<ChatMessage>,
        deviceMsgs: List<ChatMessage>,
        contacts: List<ContactRecord>
    ): Pair<List<MessageThread>, Map<String, List<ChatMessage>>> {
        val normCache = HashMap<String, String>(contacts.size + 32)
        fun fastNorm(raw: String): String = normCache.getOrPut(raw) { normalizePhoneKey(raw) }

        val byPhone = HashMap<String, ContactRecord>(contacts.size * 2)
        for (c in contacts) {
            val k = fastNorm(c.phoneNumber)
            if (k.isNotEmpty()) byPhone[k] = c
        }
        val allMsgs = (localMsgs + deviceMsgs).sortedBy { it.timestamp }

        val grouped = allMsgs.groupBy { msg ->
            val norm = fastNorm(msg.address)
            if (norm.isNotEmpty()) "thr_$norm" else msg.threadId
        }

        val threads = grouped.map { (tid, msgs) ->
            val last = msgs.last()
            val matched = byPhone[fastNorm(last.address)]
            MessageThread(
                id = tid,
                address = last.address,
                displayName = matched?.name ?: last.address,
                contactId = matched?.id,
                lastMessage = last.body,
                lastTimestamp = last.timestamp,
                unreadCount = 0,
                isPinned = false,
                isFromDeviceSms = msgs.any { it.isFromDeviceSms }
            )
        }.sortedByDescending { it.lastTimestamp }

        return threads to grouped
    }

    private fun queryDeviceSms(): List<ChatMessage> {
        val list = mutableListOf<ChatMessage>()
        try {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE
            )
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val args = Bundle().apply {
                    putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(Telephony.Sms.DATE))
                    putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                    putInt(ContentResolver.QUERY_ARG_LIMIT, 250)
                }
                try {
                    context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, args, null)
                } catch (_: Throwable) {
                    context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} DESC")
                }
            } else {
                context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} DESC LIMIT 250")
            }
            cursor?.use { c ->
                val idIdx = c.getColumnIndex(Telephony.Sms._ID)
                val addrIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
                val typeIdx = c.getColumnIndex(Telephony.Sms.TYPE)
                while (c.moveToNext() && list.size < 250) {
                    val addr = if (addrIdx >= 0) c.getString(addrIdx)?.trim().orEmpty() else ""
                    val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty() else ""
                    if (addr.isBlank() || body.isBlank()) continue
                    val type = if (typeIdx >= 0) c.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val norm = normalizePhoneKey(addr)
                    list.add(
                        ChatMessage(
                            id = "sms_${if (idIdx >= 0) c.getString(idIdx) else list.size}",
                            threadId = if (norm.isNotBlank()) "thr_$norm" else "thr_$addr",
                            address = addr,
                            body = body,
                            timestamp = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis(),
                            isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX,
                            isFromDeviceSms = true
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        }
        return list
    }

    suspend fun sendSmsAndStore(
        address: String,
        body: String,
        attachmentTag: String? = null,
        appliedDesignId: String? = null
    ): Pair<ChatMessage, Boolean> =
        withContext(Dispatchers.IO) {
            val norm = normalizePhoneKey(address)
            val threadId = if (norm.isNotBlank()) "thr_$norm" else "thr_${address.trim()}"
            var sentViaCarrier = false
            if (hasPermission(Manifest.permission.SEND_SMS)) {
                sentViaCarrier = try {
                    val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.getSystemService(SmsManager::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        SmsManager.getDefault()
                    }
                    if (smsManager != null) {
                        val parts = smsManager.divideMessage(body)
                        if (parts.size > 1) {
                            smsManager.sendMultipartTextMessage(address, null, parts, null, null)
                        } else {
                            smsManager.sendTextMessage(address, null, body, null, null)
                        }
                        true
                    } else {
                        false
                    }
                } catch (_: Throwable) {
                    false
                }
            }
            val msg = ChatMessage(
                id = "lmsg_${UUID.randomUUID().toString().take(8)}",
                threadId = threadId,
                address = address.trim(),
                body = body.trim(),
                timestamp = System.currentTimeMillis(),
                isIncoming = false,
                isFromDeviceSms = false,
                attachmentTag = attachmentTag
            )
            interactionDao.insertMessageLog(MessageInteractionLogEntity.fromModel(msg, appliedDesignId))
            msg to sentViaCarrier
        }

    suspend fun deleteLocalThread(threadId: String) = withContext(Dispatchers.IO) {
        interactionDao.deleteMessagesForThread(threadId)
    }

    private fun parseLegacyLocalMessages(raw: String): List<ChatMessage> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val addr = o.optString("address")
                val body = o.optString("body")
                if (addr.isBlank() || body.isBlank()) continue
                list.add(
                    ChatMessage(
                        id = o.optString("id", "lm_$i"),
                        threadId = o.optString("threadId", "thr_${normalizePhoneKey(addr)}"),
                        address = addr,
                        body = body,
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        isIncoming = o.optBoolean("isIncoming", false),
                        isFromDeviceSms = false,
                        attachmentTag = o.optString("attachmentTag").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun normalizePhoneKey(raw: String): String {
        val len = raw.length
        if (len == 0) return ""
        val sb = StringBuilder(len)
        for (i in 0 until len) {
            val ch = raw[i]
            if (ch in '0'..'9') sb.append(ch)
        }
        return if (sb.length > 10) sb.substring(sb.length - 10) else sb.toString()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return enumEntries<T>().firstOrNull { it.name == name } ?: fallback
    }

    companion object {
        private const val PREFS_NAME = "quhome_comm_suite_v1"
        private const val KEY_SUITE_JSON = "suite_designs_json"
        private const val KEY_LOCAL_CONTACTS = "local_contacts_json"
        private const val KEY_CONTACT_OVERRIDES = "contact_overrides_json"
        private const val KEY_LOCAL_CALL_LOGS = "local_call_logs_json"
        private const val KEY_LOCAL_MESSAGES = "local_messages_json"
        private val REGEX_SAFE_PREFIX = Regex("[^a-zA-Z0-9_-]")
    }
}
