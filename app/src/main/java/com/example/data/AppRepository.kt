package com.example.data

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.AlarmManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.util.LruCache
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.example.model.AppShortcutItem
import com.example.model.BuiltInSuiteApps
import com.example.model.ExternalIconPack
import com.example.model.ImportedIconPack
import com.example.model.InstalledApp
import com.example.system.QuietLockAccessibilityService
import com.example.system.QuietNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

class AppRepository(private val context: Context) {

    companion object {
        private const val ICON_SIZE_PX = 96
        private const val WALLPAPER_MAX_EDGE = 1440
        private const val MAX_IMPORTED_ICONS = 600
        private const val TAG = "AppRepository"
        private val REGEX_NON_ALNUM = Regex("[^a-z0-9]")
        private val REGEX_DRAWABLE_KEY = Regex("[^a-z0-9._-]")
        private val REGEX_PKG_SAFE = Regex("[^a-zA-Z0-9._-]")
    }

    private val pm: PackageManager = context.packageManager
    private val cachedLauncherApps: LauncherApps? by lazy {
        try {
            context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        } catch (_: Exception) {
            null
        }
    }
    private val cachedUserManager: UserManager? by lazy {
        try {
            context.getSystemService(Context.USER_SERVICE) as? UserManager
        } catch (_: Exception) {
            null
        }
    }

    private val iconCacheMaxBytes: Int = com.example.system.DevicePerformanceHelper.recommendedIconCacheBytes(context)
    private val monoCacheMaxBytes: Int = (iconCacheMaxBytes * 2 / 3)
        .coerceIn(3 * 1024 * 1024, 16 * 1024 * 1024)
    private val customIconCacheMaxBytes: Int = if (iconCacheMaxBytes <= 8 * 1024 * 1024) {
        2 * 1024 * 1024
    } else {
        4 * 1024 * 1024
    }

    private val iconCache = object : LruCache<String, Bitmap>(iconCacheMaxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1024)
    }
    private val monochromeCache = object : LruCache<String, Bitmap>(monoCacheMaxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1024)
    }
    private val customIconCache = object : LruCache<String, Bitmap>(customIconCacheMaxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1024)
    }
    private val wallpaperCache = LruCache<String, Bitmap>(2)
    private val shortcutIconCache = LruCache<String, Bitmap>(24)
    private val transparentBorderCache = LruCache<Int, Boolean>(512)
    private val packageCacheKeys = ConcurrentHashMap<String, MutableSet<String>>()

    private var activePackPackage: String? = null
    private var activePackResources: Resources? = null
    private var activePackComponentMap: Map<String, String> = emptyMap()
    private var activeImportedPackId: String? = null
    private var activeImportedPackMap: Map<String, File> = emptyMap()
    private var activeImportedNameFiles: Map<String, File> = emptyMap()

    private val _rawApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val rawApps: StateFlow<List<InstalledApp>> = _rawApps.asStateFlow()

    private val _externalPacks = MutableStateFlow<List<ExternalIconPack>>(emptyList())
    val externalPacks: StateFlow<List<ExternalIconPack>> = _externalPacks.asStateFlow()

    private val _iconPackGeneration = MutableStateFlow(0)
    val iconPackGeneration: StateFlow<Int> = _iconPackGeneration.asStateFlow()

    private val _isWorkProfilePaused = MutableStateFlow(false)
    val isWorkProfilePaused: StateFlow<Boolean> = _isWorkProfilePaused.asStateFlow()

    private var packageReceiver: BroadcastReceiver? = null
    private var profileReceiver: BroadcastReceiver? = null

    private fun trackCacheKey(packageName: String, cacheKey: String) {
        val set = packageCacheKeys.computeIfAbsent(packageName) {
            Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
        }
        set.add(cacheKey)
    }

    fun evictPackageFromCaches(packageName: String) {
        if (packageName.isBlank()) return
        val keys = packageCacheKeys.remove(packageName) ?: return
        keys.forEach { key ->
            iconCache.remove(key)
            monochromeCache.remove(key)
        }
    }

    fun registerPackageListener(onChanged: () -> Unit) {
        if (packageReceiver == null) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
                addDataScheme("package")
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val changedPkg = intent?.data?.schemeSpecificPart
                    if (!changedPkg.isNullOrBlank()) {
                        evictPackageFromCaches(changedPkg)
                    } else {
                        iconCache.evictAll()
                        monochromeCache.evictAll()
                    }
                    onChanged()
                }
            }
            try {
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
                packageReceiver = receiver
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register package listener", e)
            }
        }
        if (profileReceiver == null) {
            val profileFilter = IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
                addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
                }
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    refreshWorkProfileStatus()
                    onChanged()
                }
            }
            try {
                ContextCompat.registerReceiver(context, receiver, profileFilter, ContextCompat.RECEIVER_EXPORTED)
                profileReceiver = receiver
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register profile listener", e)
            }
        }
    }

    fun unregisterPackageListener() {
        packageReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister package listener", e)
            }
        }
        packageReceiver = null
        profileReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister profile listener", e)
            }
        }
        profileReceiver = null
    }

    fun trimMemory(level: Int) {
        when {
            level >= 60 -> {
                iconCache.evictAll()
                monochromeCache.evictAll()
                customIconCache.evictAll()
                wallpaperCache.evictAll()
                transparentBorderCache.evictAll()
                packageCacheKeys.clear()
                clearSoftwareBlurCache()
                CuratedWallpaperCache.trimMemory(level)
            }
            level >= 20 -> {
                iconCache.trimToSize(iconCacheMaxBytes / 3)
                monochromeCache.trimToSize(monoCacheMaxBytes / 3)
                customIconCache.trimToSize(customIconCacheMaxBytes / 2)
                wallpaperCache.trimToSize(1)
                clearSoftwareBlurCache()
                CuratedWallpaperCache.trimMemory(level)
            }
            level >= 10 -> {
                iconCache.trimToSize(iconCacheMaxBytes / 2)
                monochromeCache.trimToSize(monoCacheMaxBytes / 2)
                CuratedWallpaperCache.trimMemory(level)
            }
        }
    }

    fun getWorkProfileHandle(): UserHandle? {
        return try {
            val personal = Process.myUserHandle()
            val profiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                cachedLauncherApps?.profiles.orEmpty()
            } else {
                cachedUserManager?.userProfiles.orEmpty()
            }
            profiles.firstOrNull { it != personal }
        } catch (_: Exception) {
            null
        }
    }

    fun refreshWorkProfileStatus(): Boolean {
        val paused = try {
            val work = getWorkProfileHandle() ?: return false.also { _isWorkProfilePaused.value = false }
            val um = cachedUserManager ?: return false
            um.isQuietModeEnabled(work)
        } catch (_: Exception) {
            false
        }
        _isWorkProfilePaused.value = paused
        return paused
    }

    fun setWorkProfilePaused(paused: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return try {
            val work = getWorkProfileHandle() ?: return false
            val um = cachedUserManager ?: return false
            val changed = um.requestQuietModeEnabled(paused, work)
            refreshWorkProfileStatus()
            changed
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun refreshInstalledApps() = withContext(Dispatchers.IO) {
        val myPackage = context.packageName
        val discovered = linkedMapOf<String, InstalledApp>()
        val personalHandle = Process.myUserHandle()
        val userManager = cachedUserManager
        val launcherApps = cachedLauncherApps

        if (launcherApps != null && userManager != null) {
            try {
                val profiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    launcherApps.profiles.orEmpty()
                } else {
                    userManager.userProfiles.orEmpty()
                }.ifEmpty { listOf(personalHandle) }
                for (profile in profiles) {
                    val isWork = profile != personalHandle
                    val serial = if (!isWork) 0L else userManager.getSerialNumberForUser(profile)
                    val activities = try {
                        launcherApps.getActivityList(null, profile).orEmpty()
                    } catch (_: Exception) {
                        emptyList()
                    }
                    for (info in activities) {
                        val comp = info.componentName ?: continue
                        val pkg = comp.packageName
                        if (pkg == myPackage) continue
                        val appInfo = info.applicationInfo
                        val sysCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
                            appInfo.category
                        } else {
                            -1
                        }
                        @Suppress("DEPRECATION")
                        val isGame = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                        val appLabel = info.label?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
                        val item = InstalledApp(
                            packageName = pkg,
                            activityName = comp.className,
                            label = appLabel,
                            systemCategory = sysCat,
                            isGameFlag = isGame,
                            userSerial = serial.takeIf { it != 0L },
                            isWorkProfile = isWork,
                            firstInstallTime = info.firstInstallTime
                        )
                        discovered.putIfAbsent(item.componentKey, item)
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Fall back to PackageManager query only if LauncherApps returned nothing
        if (discovered.isEmpty()) {
            try {
                val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }
                for (info in resolved) {
                    val actInfo = info.activityInfo ?: continue
                    if (actInfo.packageName == myPackage) continue
                    val appInfo = actInfo.applicationInfo
                    val sysCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
                        appInfo.category
                    } else {
                        -1
                    }
                    @Suppress("DEPRECATION")
                    val isGame = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                    val appLabel = info.loadLabel(pm).toString().trim().ifEmpty { actInfo.packageName }
                    val item = InstalledApp(
                        packageName = actInfo.packageName,
                        activityName = actInfo.name,
                        label = appLabel,
                        systemCategory = sysCat,
                        isGameFlag = isGame,
                        firstInstallTime = 0L
                    )
                    discovered.putIfAbsent(item.componentKey, item)
                }
            } catch (_: Exception) {
            }
        }

        // Inject QuHome's built-in customizable Phone, Messages & Contacts suite apps
        BuiltInSuiteApps.builtInInstalledApps().forEach { suiteApp ->
            discovered.putIfAbsent(suiteApp.componentKey, suiteApp)
        }

        _rawApps.value = discovered.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    suspend fun refreshExternalIconPacks() = withContext(Dispatchers.IO) {
        _externalPacks.value = queryExternalIconPacks()
    }

    private fun queryExternalIconPacks(): List<ExternalIconPack> {
        val actions = listOf(
            "org.adw.ActivityStarter.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME"
        )
        val seen = linkedMapOf<String, ExternalIconPack>()
        actions.forEach { action ->
            val intent = Intent(action)
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            list.forEach { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@forEach
                if (!seen.containsKey(pkg)) {
                    seen[pkg] = ExternalIconPack(pkg, ri.loadLabel(pm).toString())
                }
            }
        }
        return seen.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    @SuppressLint("DiscouragedApi")
    suspend fun loadExternalIconPackMapping(packPackage: String?) = withContext(Dispatchers.IO) {
        if (packPackage == activePackPackage) return@withContext
        activePackPackage = packPackage
        activePackResources = null
        iconCache.evictAll()
        packageCacheKeys.clear()
        if (packPackage.isNullOrBlank()) {
            activePackComponentMap = emptyMap()
            return@withContext
        }
        val map = mutableMapOf<String, String>()
        try {
            val packResources = pm.getResourcesForApplication(packPackage)
            activePackResources = packResources
            val resId = packResources.getIdentifier("appfilter", "xml", packPackage)
            if (resId != 0) {
                val parser = packResources.getXml(resId)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val comp = parser.getAttributeValue(null, "component")
                        val drawableName = parser.getAttributeValue(null, "drawable")
                        if (!comp.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                            val cleaned = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                            map[cleaned] = drawableName
                            val pkgOnly = cleaned.substringBefore("/")
                            if (!map.containsKey(pkgOnly)) {
                                map[pkgOnly] = drawableName
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        } catch (_: Exception) {
        }
        activePackComponentMap = map
        _iconPackGeneration.value += 1
    }

    suspend fun importIconPackFromUri(uri: Uri): ImportedIconPack? = withContext(Dispatchers.IO) {
        val packId = "pack_${UUID.randomUUID().toString().take(8)}"
        val rootDir = File(context.filesDir, "imported_icon_packs/$packId").apply { mkdirs() }
        val iconsDir = File(rootDir, "icons").apply { mkdirs() }
        val drawableFiles = mutableMapOf<String, File>()
        val componentMap = mutableMapOf<String, String>()
        var appFilterXmlText: String? = null
        var importedCount = 0

        try {
            val rawLabel = resolveDisplayName(uri)
                .substringBeforeLast('.')
                .trim()
                .ifBlank { "Imported Icon Pack" }

            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream.buffered()).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null && importedCount < MAX_IMPORTED_ICONS) {
                        val entryName = entry.name.replace('\\', '/')
                        if (!entry.isDirectory && !entryName.contains("..")) {
                            val lower = entryName.lowercase(Locale.US)
                            val baseName = lower.substringAfterLast('/')
                            if (baseName == "appfilter.xml" && appFilterXmlText == null) {
                                val bytes = readBoundedBytes(zip, maxBytes = 1024 * 1024)
                                val text = bytes.toString(Charsets.UTF_8)
                                if (text.contains("<resources") || text.contains("<item")) {
                                    appFilterXmlText = text
                                }
                            } else if (
                                (lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) &&
                                (lower.contains("drawable") || lower.contains("mipmap") || lower.contains("icons/") || !lower.contains('/'))
                            ) {
                                val drawableKey = baseName.substringBeforeLast('.')
                                    .replace(REGEX_DRAWABLE_KEY, "_")
                                if (drawableKey.isNotBlank() && !drawableKey.startsWith("ic_launcher")) {
                                    val bytes = readBoundedBytes(zip, maxBytes = 2 * 1024 * 1024)
                                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                                    var sample = 1
                                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                                    while (maxDim > 0 && maxDim / sample > ICON_SIZE_PX * 2) {
                                        sample *= 2
                                    }
                                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                                    if (bmp != null) {
                                        val scaled = if (bmp.width != ICON_SIZE_PX || bmp.height != ICON_SIZE_PX) {
                                            Bitmap.createScaledBitmap(bmp, ICON_SIZE_PX, ICON_SIZE_PX, true).also {
                                                if (it != bmp) bmp.recycle()
                                            }
                                        } else {
                                            bmp
                                        }
                                        val outFile = File(iconsDir, "$drawableKey.png")
                                        val canonicalRoot = iconsDir.canonicalPath + File.separator
                                        if (outFile.canonicalPath.startsWith(canonicalRoot)) {
                                            FileOutputStream(outFile).use { fos ->
                                                scaled.compress(Bitmap.CompressFormat.PNG, 92, fos)
                                            }
                                            scaled.recycle()
                                            if (!drawableFiles.containsKey(drawableKey)) importedCount++
                                            drawableFiles[drawableKey] = outFile
                                        } else {
                                            scaled.recycle()
                                        }
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }

            if (importedCount == 0) {
                rootDir.deleteRecursively()
                return@withContext null
            }

            appFilterXmlText?.let { xml ->
                try {
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(StringReader(xml))
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        if (event == XmlPullParser.START_TAG && parser.name == "item") {
                            val comp = parser.getAttributeValue(null, "component")
                            val drawableName = parser.getAttributeValue(null, "drawable")
                            if (!comp.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                                val cleaned = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                                val safeDrawable = drawableName.lowercase(Locale.US)
                                    .replace(REGEX_DRAWABLE_KEY, "_")
                                componentMap[cleaned] = safeDrawable
                                val pkgOnly = cleaned.substringBefore("/")
                                if (!componentMap.containsKey(pkgOnly)) {
                                    componentMap[pkgOnly] = safeDrawable
                                }
                            }
                        }
                        event = parser.next()
                    }
                } catch (_: Exception) {
                }
            }

            val metaObj = JSONObject().apply {
                val mapObj = JSONObject()
                componentMap.forEach { (k, v) -> mapObj.put(k, v) }
                put("components", mapObj)
            }
            File(rootDir, "mapping.json").writeText(metaObj.toString())

            ImportedIconPack(id = packId, label = rawLabel, iconCount = importedCount)
        } catch (_: Exception) {
            rootDir.deleteRecursively()
            null
        }
    }

    suspend fun loadImportedIconPack(packId: String?) = withContext(Dispatchers.IO) {
        if (packId == activeImportedPackId) return@withContext
        activeImportedPackId = packId
        iconCache.evictAll()
        monochromeCache.evictAll()
        if (packId.isNullOrBlank()) {
            activeImportedPackMap = emptyMap()
            activeImportedNameFiles = emptyMap()
            return@withContext
        }
        val safeId = File(packId).name
        val rootDir = File(context.filesDir, "imported_icon_packs/$safeId")
        val iconsDir = File(rootDir, "icons")
        if (!iconsDir.exists()) {
            activeImportedPackMap = emptyMap()
            activeImportedNameFiles = emptyMap()
            return@withContext
        }
        val filesByName = mutableMapOf<String, File>()
        iconsDir.listFiles()?.forEach { f ->
            if (f.isFile && f.extension.equals("png", ignoreCase = true)) {
                filesByName[f.nameWithoutExtension.lowercase(Locale.US)] = f
            }
        }
        val compMap = mutableMapOf<String, File>()
        val mappingFile = File(rootDir, "mapping.json")
        if (mappingFile.exists()) {
            try {
                val root = JSONObject(mappingFile.readText())
                root.optJSONObject("components")?.let { obj ->
                    obj.keys().forEach { key ->
                        val drawableName = obj.optString(key).lowercase(Locale.US)
                        filesByName[drawableName]?.let { file -> compMap[key] = file }
                    }
                }
            } catch (_: Exception) {
            }
        }
        activeImportedPackMap = compMap
        activeImportedNameFiles = filesByName
        _iconPackGeneration.value += 1
    }

    fun deleteImportedIconPackFiles(packId: String) {
        val safeId = File(packId).name
        if (activeImportedPackId == safeId) {
            activeImportedPackId = null
            activeImportedPackMap = emptyMap()
            activeImportedNameFiles = emptyMap()
            iconCache.evictAll()
            monochromeCache.evictAll()
            _iconPackGeneration.value += 1
        }
        try {
            File(context.filesDir, "imported_icon_packs/$safeId").deleteRecursively()
        } catch (_: Exception) {
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Icon Pack"
    }

    private fun readBoundedBytes(zip: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (true) {
            val read = zip.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun findImportedBitmapForApp(app: InstalledApp): Bitmap? {
        if (activeImportedPackId == null) return null
        val directFile = activeImportedPackMap[app.rawComponentName]
            ?: activeImportedPackMap[app.packageName]
            ?: run {
                val pkgUnderscore = app.packageName.lowercase(Locale.US).replace(REGEX_NON_ALNUM, "_")
                val pkgShort = app.packageName.substringAfterLast('.').lowercase(Locale.US).replace(REGEX_NON_ALNUM, "_")
                val labelKey = app.label.lowercase(Locale.US).replace(REGEX_NON_ALNUM, "_")
                activeImportedNameFiles[pkgUnderscore]
                    ?: activeImportedNameFiles[labelKey]
                    ?: activeImportedNameFiles[pkgShort]
            }
        return directFile?.takeIf { it.exists() }?.let { file ->
            try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun resolveUserHandle(userSerial: Long?): UserHandle? {
        if (userSerial == null || userSerial == 0L) return null
        return try {
            cachedUserManager?.getUserForSerialNumber(userSerial)
        } catch (_: Exception) {
            null
        }
    }

    private fun buildIconCacheKey(
        app: InstalledApp,
        useExternalPack: Boolean,
        monochrome: Boolean,
        onDarkSurface: Boolean
    ): String {
        val packScope = when {
            !useExternalPack -> "none"
            activeImportedPackId != null -> "imp_$activeImportedPackId"
            activePackPackage != null -> "pkg_$activePackPackage"
            else -> "none"
        }
        val surfaceTone = if (monochrome) (if (onDarkSurface) "dark" else "light") else "color"
        return "${app.componentKey}_${packScope}_${monochrome}_$surfaceTone"
    }

    /**
     * Synchronous non-blocking memory cache lookup so Compose icons render on frame 0 without placeholder flash.
     */
    fun peekAppBitmap(
        app: InstalledApp,
        useExternalPack: Boolean,
        monochrome: Boolean,
        onDarkSurface: Boolean = false
    ): Bitmap? {
        val cacheKey = buildIconCacheKey(app, useExternalPack, monochrome, onDarkSurface)
        val targetCache = if (monochrome) monochromeCache else iconCache
        return targetCache.get(cacheKey)?.takeIf { !it.isRecycled }
    }

    /**
     * Non-blocking O(1) lookup of whether an icon bitmap has transparent outer corners,
     * precomputed off the UI thread during icon rendering.
     */
    fun peekHasTransparentBorder(bmp: Bitmap): Boolean {
        return transparentBorderCache.get(System.identityHashCode(bmp)) ?: false
    }

    private fun computeAndCacheTransparentBorder(bmp: Bitmap): Boolean {
        val id = System.identityHashCode(bmp)
        transparentBorderCache.get(id)?.let { return it }
        val result = try {
            if (bmp.isRecycled || bmp.width < 4 || bmp.height < 4) {
                false
            } else {
                val maxX = bmp.width - 1
                val maxY = bmp.height - 1
                val corners = intArrayOf(
                    bmp.getPixel(1, 1),
                    bmp.getPixel(maxX - 1, 1),
                    bmp.getPixel(1, maxY - 1),
                    bmp.getPixel(maxX - 1, maxY - 1)
                )
                corners.count { ((it ushr 24) and 0xFF) < 200 } >= 3
            }
        } catch (_: Throwable) {
            false
        }
        transparentBorderCache.put(id, result)
        return result
    }

    suspend fun prewarmAppIcons(
        apps: List<InstalledApp>,
        useExternalPack: Boolean,
        monochrome: Boolean,
        onDarkSurface: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(4)
        coroutineScope {
            apps.mapNotNull { app ->
                if (BuiltInSuiteApps.isBuiltInSuitePackage(app.packageName)) return@mapNotNull null
                if (peekAppBitmap(app, useExternalPack, monochrome, onDarkSurface) != null) return@mapNotNull null
                async {
                    semaphore.withPermit {
                        getAppBitmap(app, useExternalPack, monochrome, onDarkSurface)
                    }
                }
            }.awaitAll()
        }
    }

    fun getAppBitmap(
        app: InstalledApp,
        useExternalPack: Boolean,
        monochrome: Boolean,
        onDarkSurface: Boolean = false
    ): Bitmap? {
        if (BuiltInSuiteApps.isBuiltInSuitePackage(app.packageName)) return null
        val cacheKey = buildIconCacheKey(app, useExternalPack, monochrome, onDarkSurface)
        val targetCache = if (monochrome) monochromeCache else iconCache
        targetCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        if (useExternalPack && activeImportedPackId != null && !app.isWorkProfile) {
            val importedBmp = findImportedBitmapForApp(app)
            if (importedBmp != null) {
                val scaled = if (importedBmp.width != ICON_SIZE_PX || importedBmp.height != ICON_SIZE_PX) {
                    Bitmap.createScaledBitmap(importedBmp, ICON_SIZE_PX, ICON_SIZE_PX, true)
                } else {
                    importedBmp
                }
                val result = if (monochrome) toHighContrastGrayscale(scaled) else scaled
                computeAndCacheTransparentBorder(result)
                targetCache.put(cacheKey, result)
                trackCacheKey(app.packageName, cacheKey)
                return result
            }
        }

        val drawable: Drawable = try {
            var externalDrawable: Drawable? = null
            if (useExternalPack && activePackPackage != null) {
                val drawableName = activePackComponentMap[app.rawComponentName] ?: activePackComponentMap[app.packageName]
                if (drawableName != null) {
                    val packRes = activePackResources ?: pm.getResourcesForApplication(activePackPackage!!).also {
                        activePackResources = it
                    }
                    @SuppressLint("DiscouragedApi")
                    val resId = packRes.getIdentifier(drawableName, "drawable", activePackPackage)
                    if (resId != 0) {
                        externalDrawable = ResourcesCompatHelper.getDrawable(packRes, resId)
                    }
                }
            }
            if (externalDrawable != null) {
                val profileHandle = resolveUserHandle(app.userSerial)
                if (profileHandle != null) pm.getUserBadgedIcon(externalDrawable, profileHandle) else externalDrawable
            } else {
                val profileHandle = resolveUserHandle(app.userSerial)
                if (profileHandle != null) {
                    val la = cachedLauncherApps
                    val info = la?.getActivityList(app.packageName, profileHandle)
                        ?.firstOrNull { it.componentName?.className == app.activityName }
                        ?: la?.getActivityList(app.packageName, profileHandle)?.firstOrNull()
                    info?.getBadgedIcon(0) ?: pm.getUserBadgedIcon(pm.getApplicationIcon(app.packageName), profileHandle)
                } else {
                    pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
                }
            }
        } catch (_: Exception) {
            try {
                pm.getApplicationIcon(app.packageName)
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val rendered = drawableToSmallBitmap(
            drawable = drawable,
            preferMonochromeLayer = monochrome,
            onDarkSurface = onDarkSurface
        ) ?: return null
        val result = if (monochrome && !rendered.usedNativeMonochromeLayer) {
            toHighContrastGrayscale(rendered.bitmap)
        } else {
            rendered.bitmap
        }
        computeAndCacheTransparentBorder(result)
        targetCache.put(cacheKey, result)
        trackCacheKey(app.packageName, cacheKey)
        return result
    }

    private data class RenderedAppBitmap(
        val bitmap: Bitmap,
        val usedNativeMonochromeLayer: Boolean
    )

    private fun drawableToSmallBitmap(
        drawable: Drawable,
        preferMonochromeLayer: Boolean,
        onDarkSurface: Boolean
    ): RenderedAppBitmap? {
        return try {
            if (preferMonochromeLayer && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
                drawable.monochrome?.let { mono ->
                    val monoInk = if (onDarkSurface) 0xFFF1F3F6.toInt() else 0xFF1A1D22.toInt()
                    val monoCopy = (mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()).apply {
                        clearColorFilter()
                        DrawableCompat.setTintList(this, null)
                        colorFilter = PorterDuffColorFilter(monoInk, PorterDuff.Mode.SRC_IN)
                        setBounds(12, 12, ICON_SIZE_PX - 12, ICON_SIZE_PX - 12)
                    }
                    val rawBmp = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
                    monoCopy.draw(Canvas(rawBmp))
                    return RenderedAppBitmap(rawBmp, usedNativeMonochromeLayer = true)
                }
            }
            if (drawable is BitmapDrawable) {
                val src = drawable.bitmap
                val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src?.config == Bitmap.Config.HARDWARE
                if (src != null && !src.isRecycled && !isHardware) {
                    return RenderedAppBitmap(
                        Bitmap.createScaledBitmap(src, ICON_SIZE_PX, ICON_SIZE_PX, true),
                        usedNativeMonochromeLayer = false
                    )
                }
            }
            val bmp = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, ICON_SIZE_PX, ICON_SIZE_PX)
            drawable.draw(canvas)
            RenderedAppBitmap(bmp, usedNativeMonochromeLayer = false)
        } catch (_: Throwable) {
            null
        }
    }

    private fun toHighContrastGrayscale(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width.coerceAtLeast(1), src.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val satMatrix = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.12f
        val translate = 10f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(contrastMatrix)
        paint.colorFilter = ColorMatrixColorFilter(satMatrix)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun launchApp(app: InstalledApp, sourceBounds: AndroidRect? = null): Boolean {
        val profileHandle = resolveUserHandle(app.userSerial)
        val launchOptsBundle = try {
            val opts = ActivityOptions.makeBasic()
            if (sourceBounds != null) {
                opts.launchBounds = sourceBounds
            }
            opts.toBundle()
        } catch (_: Throwable) {
            null
        }
        if (app.activityName.isNotBlank()) {
            try {
                val la = cachedLauncherApps
                val targetUser = profileHandle ?: Process.myUserHandle()
                if (la != null) {
                    val comp = ComponentName(app.packageName, app.activityName)
                    if (la.isActivityEnabled(comp, targetUser)) {
                        la.startMainActivity(comp, targetUser, sourceBounds, launchOptsBundle)
                        return true
                    }
                }
            } catch (_: Exception) {
            }
        }
        return if (profileHandle != null) false else launchApp(app.packageName, sourceBounds)
    }

    fun launchApp(packageName: String, sourceBounds: AndroidRect? = null): Boolean {
        return try {
            val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (sourceBounds != null) {
                launchIntent.sourceBounds = sourceBounds
            }
            val opts = try {
                ActivityOptions.makeCustomAnimation(
                    context,
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
                ).toBundle()
            } catch (_: Throwable) {
                null
            }
            if (opts != null) {
                context.startActivity(launchIntent, opts)
            } else {
                context.startActivity(launchIntent)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "launchApp($packageName) failed", e)
            false
        }
    }

    fun openAppInfo(app: InstalledApp) {
        val profileHandle = resolveUserHandle(app.userSerial)
        if (profileHandle != null) {
            try {
                val la = cachedLauncherApps
                if (la != null) {
                    la.startAppDetailsActivity(ComponentName(app.packageName, app.activityName), profileHandle, null, null)
                    return
                }
            } catch (e: Exception) {
                Log.w(TAG, "startAppDetailsActivity failed for ${app.packageName}", e)
            }
        }
        openAppInfo(app.packageName)
    }

    fun openAppInfo(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "openAppInfo($packageName) failed", e)
        }
    }

    fun uninstallApp(packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "uninstallApp($packageName) failed", e)
        }
    }

    fun openSystemSetting(action: String) {
        try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "openSystemSetting($action) failed", e)
        }
    }

    fun isDefaultHomeLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return res?.activityInfo?.packageName == context.packageName
    }

    fun buildRequestDefaultHomeIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(): Boolean {
        if (QuietLockAccessibilityService.expandNotificationsNow()) return true
        return try {
            val sbService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(sbService)
            true
        } catch (e: Exception) {
            Log.w(TAG, "expandNotificationShade fallback unavailable", e)
            false
        }
    }

    fun getNextAlarmLabel(): String? {
        return try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
            val info = am.nextAlarmClock ?: return null
            SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(info.triggerTime))
        } catch (_: Exception) {
            null
        }
    }

    fun launchClockApp() {
        try {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = _rawApps.value.firstOrNull {
                it.label.contains("clock", ignoreCase = true) || it.packageName.contains("deskclock")
            }
            if (fallback != null) launchApp(fallback)
        }
    }

    fun launchCalendarApp() {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                val fallback = _rawApps.value.firstOrNull {
                    it.label.contains("calendar", ignoreCase = true) || it.packageName.contains("calendar")
                }
                if (fallback != null) launchApp(fallback)
            }
        }
    }

    fun isAccessibilityLockEnabled(): Boolean {
        if (QuietLockAccessibilityService.isConnected()) return true
        return try {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val target = ComponentName(context, QuietLockAccessibilityService::class.java).flattenToString()
            val shortTarget = ComponentName(context, QuietLockAccessibilityService::class.java).flattenToShortString()
            enabled.split(':').any { it.equals(target, ignoreCase = true) || it.equals(shortTarget, ignoreCase = true) }
        } catch (_: Exception) {
            false
        }
    }

    fun openAccessibilitySettings() {
        openSystemSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun isNotificationListenerEnabled(): Boolean {
        if (QuietNotificationListenerService.isConnected()) return true
        return try {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, QuietNotificationListenerService::class.java).flattenToString()
            val shortTarget = ComponentName(context, QuietNotificationListenerService::class.java).flattenToShortString()
            enabled.split(':').any { it.equals(target, ignoreCase = true) || it.equals(shortTarget, ignoreCase = true) }
        } catch (_: Exception) {
            false
        }
    }

    fun openNotificationListenerSettings() {
        openSystemSetting(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun exifOrientationToMatrix(orientation: Int): Matrix? {
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
            ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
            ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply {
                postRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply {
                postRotate(270f)
                postScale(-1f, 1f)
            }
            else -> null
        }
    }

    private fun readExifMatrix(uri: Uri): Matrix? {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: return null
            exifOrientationToMatrix(orientation)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeAndOrientBitmapFromUri(
        uri: Uri,
        maxEdge: Int,
        preferRgb565: Boolean = false
    ): Bitmap? {
        var decoded: Bitmap? = null
        var exifMatrix: Matrix? = null

        // Single-FD seekable fast path avoids opening 3 separate ContentResolver InputStreams
        val pfd = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: Exception) {
            null
        }
        if (pfd != null) {
            try {
                pfd.use { descriptor ->
                    FileInputStream(descriptor.fileDescriptor).use { fis ->
                        val ch = fis.channel
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeStream(fis, null, bounds)
                        var sampleSize = 1
                        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                        if (maxDim > 0) {
                            while (maxDim / sampleSize > maxEdge * 2) {
                                sampleSize *= 2
                            }
                        }
                        ch.position(0L)
                        exifMatrix = try {
                            exifOrientationToMatrix(
                                ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                                    ExifInterface.TAG_ORIENTATION,
                                    ExifInterface.ORIENTATION_NORMAL
                                )
                            )
                        } catch (_: Exception) {
                            null
                        }
                        ch.position(0L)
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            if (preferRgb565) inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        decoded = BitmapFactory.decodeStream(fis, null, opts)
                    }
                }
            } catch (_: Exception) {
                decoded = null
            }
        }

        if (decoded == null) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim > 0) {
                while (maxDim / sampleSize > maxEdge * 2) {
                    sampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                if (preferRgb565) inPreferredConfig = Bitmap.Config.RGB_565
            }
            decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            exifMatrix = readExifMatrix(uri)
        }

        val baseBitmap = decoded ?: return null
        val oriented = if (exifMatrix != null) {
            try {
                Bitmap.createBitmap(baseBitmap, 0, 0, baseBitmap.width, baseBitmap.height, exifMatrix, true).also {
                    if (it != baseBitmap) baseBitmap.recycle()
                }
            } catch (_: Exception) {
                baseBitmap
            }
        } else {
            baseBitmap
        }

        val ratio = maxOf(oriented.width, oriented.height).toFloat() / maxEdge.toFloat()
        return if (ratio > 1f) {
            Bitmap.createScaledBitmap(
                oriented,
                (oriented.width / ratio).toInt().coerceAtLeast(1),
                (oriented.height / ratio).toInt().coerceAtLeast(1),
                true
            ).also { if (it != oriented) oriented.recycle() }
        } else {
            oriented
        }
    }

    suspend fun saveWallpaperFromUri(uri: Uri): Pair<String, Bitmap>? = withContext(Dispatchers.IO) {
        try {
            val hwProfile = com.example.system.DevicePerformanceHelper.resolveProfile(
                context,
                com.example.model.PerformanceMode.AUTO
            )
            val finalBmp = decodeAndOrientBitmapFromUri(
                uri,
                maxEdge = hwProfile.maxWallpaperEdgePx.coerceAtMost(WALLPAPER_MAX_EDGE),
                preferRgb565 = true
            ) ?: return@withContext null
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val fileName = "wp_${UUID.randomUUID()}.jpg"
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            wallpaperCache.put(fileName, finalBmp)
            fileName to finalBmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadWallpaperBitmap(fileName: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (fileName.isNullOrBlank()) return@withContext null
        wallpaperCache.get(fileName)?.let { return@withContext it }
        try {
            val safeName = File(fileName).name
            val file = File(File(context.filesDir, "wallpapers"), safeName)
            if (!file.exists()) return@withContext null
            val hwProfile = com.example.system.DevicePerformanceHelper.resolveProfile(
                context,
                com.example.model.PerformanceMode.AUTO
            )
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val maxEdge = hwProfile.maxWallpaperEdgePx
            while ((bounds.outWidth / (sample * 2)) >= maxEdge || (bounds.outHeight / (sample * 2)) >= maxEdge) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
                inDither = true
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
            wallpaperCache.put(safeName, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun deleteWallpaperFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        try {
            val safeName = File(fileName).name
            wallpaperCache.remove(safeName)
            File(File(context.filesDir, "wallpapers"), safeName).delete()
        } catch (_: Exception) {
        }
    }

    suspend fun saveCustomAppIconBitmap(packageName: String, uri: Uri): Pair<String, Bitmap>? = withContext(Dispatchers.IO) {
        try {
            val finalBmp = decodeAndOrientBitmapFromUri(uri, maxEdge = 192) ?: return@withContext null
            val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
            val sanitizedPkg = packageName.replace(REGEX_PKG_SAFE, "_")
            val fileName = "ico_${sanitizedPkg}_${UUID.randomUUID()}.png"
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            customIconCache.put(fileName, finalBmp)
            fileName to finalBmp
        } catch (_: Exception) {
            null
        }
    }

    fun peekCustomAppIconBitmap(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank()) return null
        val safeName = File(fileName).name
        return customIconCache.get(safeName)?.takeIf { !it.isRecycled }
    }

    fun loadCustomAppIconBitmap(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank()) return null
        val safeName = File(fileName).name
        customIconCache.get(safeName)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val file = File(File(context.filesDir, "custom_icons"), safeName)
            if (!file.exists()) return null
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            customIconCache.put(safeName, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun deleteCustomIconFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        try {
            val safeName = File(fileName).name
            customIconCache.remove(safeName)
            File(File(context.filesDir, "custom_icons"), safeName).delete()
        } catch (_: Exception) {
        }
    }

    /**
     * Queries real Android dynamic, manifest, and pinned shortcuts for an app via LauncherApps,
     * plus built-in QuHome suite shortcuts for Phone, Messages, and Contacts.
     * Requires QuHome to be the default Home launcher for third-party apps (otherwise returns emptyList gracefully).
     */
    fun getAppShortcuts(app: InstalledApp): List<AppShortcutItem> {
        when (app.packageName) {
            BuiltInSuiteApps.PHONE_PACKAGE -> return listOf(
                AppShortcutItem("quhome_sc_dial", app.packageName, "Open Dialer"),
                AppShortcutItem("quhome_sc_recents", app.packageName, "Recent Calls"),
                AppShortcutItem("quhome_sc_contacts", app.packageName, "Contacts")
            )
            BuiltInSuiteApps.MESSAGES_PACKAGE -> return listOf(
                AppShortcutItem("quhome_sc_messages", app.packageName, "Open Messages"),
                AppShortcutItem("quhome_sc_contacts", app.packageName, "Contacts")
            )
            BuiltInSuiteApps.CONTACTS_PACKAGE -> return listOf(
                AppShortcutItem("quhome_sc_contacts", app.packageName, "Browse Contacts"),
                AppShortcutItem("quhome_sc_dial", app.packageName, "Open Dialer")
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return try {
            val launcherApps = cachedLauncherApps ?: return emptyList()
            if (!launcherApps.hasShortcutHostPermission()) return emptyList()
            val userHandle = resolveUserHandle(app.userSerial) ?: Process.myUserHandle()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, userHandle)
                .orEmpty()
                .filter { it.isEnabled }
                .sortedWith(compareBy<android.content.pm.ShortcutInfo> { !it.isDynamic }.thenBy { it.rank })
                .take(5)
                .map { info ->
                    AppShortcutItem(
                        id = info.id,
                        packageName = info.`package`,
                        shortLabel = info.shortLabel?.toString()?.ifBlank { null }
                            ?: info.longLabel?.toString()?.ifBlank { null }
                            ?: info.id,
                        longLabel = info.longLabel?.toString(),
                        userSerial = app.userSerial
                    )
                }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun loadShortcutIconBitmap(shortcut: AppShortcutItem): Bitmap? = withContext(Dispatchers.IO) {
        if (BuiltInSuiteApps.isBuiltInSuitePackage(shortcut.packageName)) return@withContext null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext null
        val cacheKey = "${shortcut.packageName}:${shortcut.id}:${shortcut.userSerial ?: 0L}"
        shortcutIconCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        try {
            val launcherApps = cachedLauncherApps ?: return@withContext null
            if (!launcherApps.hasShortcutHostPermission()) return@withContext null
            val userHandle = resolveUserHandle(shortcut.userSerial) ?: Process.myUserHandle()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(shortcut.packageName)
                setShortcutIds(listOf(shortcut.id))
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val info = launcherApps.getShortcuts(query, userHandle)?.firstOrNull() ?: return@withContext null
            val drawable = launcherApps.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
                ?: return@withContext null
            val bmp = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, 72, 72)
            drawable.draw(canvas)
            shortcutIconCache.put(cacheKey, bmp)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun launchAppShortcut(shortcut: AppShortcutItem): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            val launcherApps = cachedLauncherApps ?: return false
            val userHandle = resolveUserHandle(shortcut.userSerial) ?: Process.myUserHandle()
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, userHandle)
            true
        } catch (_: Throwable) {
            false
        }
    }

    data class AppCacheStats(
        val iconCacheBytes: Long,
        val wallpaperCacheBytes: Long,
        val diskBlurFileCount: Int,
        val totalCacheBytes: Long
    )

    fun computeCacheStats(): AppCacheStats {
        val iconBytes = iconCache.size().toLong() +
            monochromeCache.size().toLong() +
            customIconCache.size().toLong()
        val (curatedAndBlurBytes, blurFiles) = CuratedWallpaperCache.computeCacheStats(context)
        var wpMem = 0L
        wallpaperCache.snapshot().values.forEach { bmp ->
            if (!bmp.isRecycled) wpMem += bmp.allocationByteCount.toLong()
        }
        val wpTotal = curatedAndBlurBytes + wpMem
        return AppCacheStats(
            iconCacheBytes = iconBytes,
            wallpaperCacheBytes = wpTotal,
            diskBlurFileCount = blurFiles,
            totalCacheBytes = iconBytes + wpTotal
        )
    }

    fun clearAllCaches(): Long {
        val before = computeCacheStats().totalCacheBytes
        iconCache.evictAll()
        monochromeCache.evictAll()
        customIconCache.evictAll()
        wallpaperCache.evictAll()
        shortcutIconCache.evictAll()
        transparentBorderCache.evictAll()
        packageCacheKeys.clear()
        CuratedWallpaperCache.clearDiskAndMemoryCaches(context)
        _iconPackGeneration.value = _iconPackGeneration.value + 1
        return before
    }

    /**
     * Computes average perceived luminance (0f = pure black, 1f = pure white) of a wallpaper bitmap
     * so Home screen clock, icons, and dock adapt ink contrast automatically.
     */
    fun computeBitmapLuminance(bitmap: Bitmap?): Float? {
        if (bitmap == null || bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return null
        return try {
            val cols = 8
            val rows = 8
            var sum = 0.0
            var count = 0
            for (r in 0 until rows) {
                val y = ((r + 0.5f) / rows * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                for (c in 0 until cols) {
                    val x = ((c + 0.5f) / cols * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                    val px = bitmap.getPixel(x, y)
                    val red = android.graphics.Color.red(px) / 255.0
                    val green = android.graphics.Color.green(px) / 255.0
                    val blue = android.graphics.Color.blue(px) / 255.0
                    sum += 0.2126 * red + 0.7152 * green + 0.0722 * blue
                    count++
                }
            }
            if (count == 0) null else (sum / count).toFloat().coerceIn(0f, 1f)
        } catch (_: Throwable) {
            null
        }
    }
}

private object ResourcesCompatHelper {
    fun getDrawable(res: android.content.res.Resources, id: Int): Drawable? {
        return res.getDrawable(id, null)
    }
}

private val softwareBlurCache = LruCache<String, Bitmap>(4)

fun clearSoftwareBlurCache() {
    softwareBlurCache.evictAll()
}

fun softwareBlurBitmap(src: Bitmap, radiusDp: Float): Bitmap {
    if (radiusDp <= 0.5f || src.isRecycled || src.width <= 2 || src.height <= 2) return src
    val cacheKey = "${System.identityHashCode(src)}_${(radiusDp * 2f).toInt()}"
    softwareBlurCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }
    return try {
        val factor = (1f + radiusDp / 3.5f).coerceIn(1.8f, 8f)
        val w = (src.width / factor).toInt().coerceIn(24, 360)
        val h = (src.height / factor).toInt().coerceIn(24, 640)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        val argb = if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
            if (scaled != src) scaled.recycle()
            copy
        }
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        argb.getPixels(pixels, 0, w, 0, 0, w, h)
        val r = (radiusDp / 5f).toInt().coerceIn(1, 5)
        val div = r * 2 + 1
        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0; var gSum = 0; var bSum = 0
                for (dx in -r..r) {
                    val p = pixels[rowOff + dx.coerceIn(0, w - 1)]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outIdx = (x - r).coerceIn(0, w - 1)
                    val inIdx = (x + r + 1).coerceIn(0, w - 1)
                    val pOut = pixels[rowOff + outIdx]
                    val pIn = pixels[rowOff + inIdx]
                    rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                    gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0
                for (dy in -r..r) {
                    val p = temp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outIdx = (y - r).coerceIn(0, h - 1)
                    val inIdx = (y + r + 1).coerceIn(0, h - 1)
                    val pOut = temp[outIdx * w + x]
                    val pIn = temp[inIdx * w + x]
                    rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                    gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
        }
        argb.setPixels(pixels, 0, w, 0, 0, w, h)
        softwareBlurCache.put(cacheKey, argb)
        argb
    } catch (_: Throwable) {
        src
    }
}
