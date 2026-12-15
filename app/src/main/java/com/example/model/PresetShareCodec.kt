package com.example.model

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlin.enums.enumEntries

/**
 * Compact, human-shareable & QR-friendly codec for QuHome Inspiration Wall setups.
 * Encodes a complete Home + Drawer + Dynamic Island + Phone/Messages/Contacts preset
 * into a tamper-safe `QUHOME1:<base64url>` code that friends can paste or scan.
 */
object PresetShareCodec {

    const val PREFIX = "QUHOME1:"

    fun encodeCustomPreset(preset: CustomUserPreset): String {
        val json = JSONObject().apply {
            put("v", 1)
            put("n", preset.name.take(40))
            put("ht", preset.homeDesignTheme.name)
            put("tm", preset.themeMode.name)
            put("ol", preset.usePureOledBlack)
            put("ap", preset.accentPalette.name)
            put("df", preset.displayFont.name)
            put("bf", preset.bodyFont.name)
            put("ip", preset.iconPackStyle.name)
            put("is", preset.iconShape.name)
            put("cw", preset.curatedWallpaperId ?: "")
            put("wd", (preset.wallpaperDimAlpha * 100f).toInt().coerceIn(0, 100))
            put("dv", preset.drawerViewMode.name)
            put("db", preset.drawerBackgroundMode.name)
            put("di", preset.dynamicIslandStyle.name)
            put("pd", preset.phoneDesignId)
            put("md", preset.messagingDesignId)
            put("cd", preset.contactDesignId)
            put("cs", preset.contactsDesignStyle.name)
        }
        val bytes = json.toString().toByteArray(StandardCharsets.UTF_8)
        val encoded = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$PREFIX$encoded"
    }

    fun encodeFullSuitePreset(preset: FullSuitePreset): String {
        val asCustom = CustomUserPreset(
            id = "share_${preset.id}",
            name = preset.title,
            createdAtMillis = System.currentTimeMillis(),
            homeDesignTheme = preset.homeDesignTheme,
            themeMode = preset.themeMode,
            usePureOledBlack = preset.usePureOledBlack,
            accentPalette = preset.accentPalette,
            displayFont = preset.displayFont,
            bodyFont = preset.bodyFont,
            iconPackStyle = preset.iconPackStyle,
            iconShape = preset.iconShape,
            curatedWallpaperId = preset.curatedWallpaperId,
            wallpaperDimAlpha = preset.wallpaperDimAlpha,
            drawerViewMode = preset.drawerViewMode,
            drawerBackgroundMode = preset.drawerBackgroundMode,
            dynamicIslandStyle = preset.dynamicIslandStyle,
            phoneDesignId = preset.phoneDesignId,
            messagingDesignId = preset.messagingDesignId,
            contactDesignId = preset.contactDesignId,
            contactsDesignStyle = preset.contactsDesignStyle
        )
        return encodeCustomPreset(asCustom)
    }

    /**
     * Decodes a pasted or QR-scanned `QUHOME1:...` code (even if surrounded by share text).
     * Returns null if malformed or incompatible.
     */
    fun decodePresetCode(rawInput: String): CustomUserPreset? {
        val token = extractShareToken(rawInput) ?: return null
        return try {
            val payload = token.removePrefix(PREFIX)
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP)
            val json = JSONObject(String(decodedBytes, StandardCharsets.UTF_8))
            val name = json.optString("n").trim().ifBlank { "Shared Setup" }.take(40)
            val cwRaw = json.optString("cw").trim().ifBlank { null }
            val safeWallId = cwRaw?.takeIf { CuratedWallpapers.findById(it) != null }
            val validPhoneIds = DefaultPhoneDesigns.presets().map { it.id }.toSet()
            val validMsgIds = DefaultMessagingDesigns.presets().map { it.id }.toSet()
            val validContactIds = DefaultContactDisplayDesigns.presets().map { it.id }.toSet()
            val pd = json.optString("pd").takeIf { it in validPhoneIds } ?: DefaultPhoneDesigns.PAPER_3D_ID
            val md = json.optString("md").takeIf { it in validMsgIds } ?: DefaultMessagingDesigns.MODYCHAT_ID
            val cd = json.optString("cd").takeIf { it in validContactIds } ?: DefaultContactDisplayDesigns.AIRY_CAROUSEL_ID

            CustomUserPreset(
                id = "imp_${UUID.randomUUID().toString().take(8)}",
                name = name,
                createdAtMillis = System.currentTimeMillis(),
                homeDesignTheme = enumOrDefault(json.optString("ht"), HomeDesignTheme.ONE_UI_CLEAN),
                themeMode = enumOrDefault(json.optString("tm"), ThemeMode.SYSTEM),
                usePureOledBlack = json.optBoolean("ol", false),
                accentPalette = enumOrDefault(json.optString("ap"), AccentPalette.ONE_UI_BLUE),
                displayFont = enumOrDefault(json.optString("df"), FontChoice.SPACE_GROTESK),
                bodyFont = enumOrDefault(json.optString("bf"), FontChoice.INTER),
                iconPackStyle = enumOrDefault(json.optString("ip"), IconPackStyle.SYSTEM),
                iconShape = enumOrDefault(json.optString("is"), IconShape.SQUIRCLE),
                curatedWallpaperId = safeWallId,
                wallpaperDimAlpha = (json.optInt("wd", 18) / 100f).coerceIn(0f, 0.85f),
                drawerViewMode = enumOrDefault(json.optString("dv"), DrawerViewMode.GRID),
                drawerBackgroundMode = enumOrDefault(json.optString("db"), DrawerBackgroundMode.MATCH_HOME),
                dynamicIslandStyle = enumOrDefault(json.optString("di"), DynamicIslandStyle.entries.first()),
                phoneDesignId = pd,
                messagingDesignId = md,
                contactDesignId = cd,
                contactsDesignStyle = enumOrDefault(json.optString("cs"), ContactsDesignStyle.AIRY_CAROUSEL)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun extractShareToken(rawInput: String): String? {
        val idx = rawInput.indexOf(PREFIX)
        if (idx < 0) return null
        val tail = rawInput.substring(idx)
        val end = tail.indexOfFirst { it.isWhitespace() }
        val token = if (end > 0) tail.substring(0, end) else tail
        return token.takeIf { it.length > PREFIX.length + 8 }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return enumEntries<T>().firstOrNull { it.name == name } ?: fallback
    }
}
