package com.example.model

import android.content.pm.ApplicationInfo
import android.os.Build
import java.util.Locale

enum class AppCategory(val title: String) {
    PRODUCTIVITY("Productivity"),
    SOCIAL("Social"),
    MEDIA("Media"),
    UTILITIES("Utilities"),
    GAMES("Games"),
    OTHER("Other")
}

enum class DrawerViewMode(val label: String) {
    FOLDERS("Folders"),
    ALPHABETICAL("Menu List"),
    GRID("Grid")
}

object AppCategorizer {

    fun classify(
        packageName: String,
        label: String,
        systemCategory: Int,
        isGameFlag: Boolean,
        overrides: Map<String, AppCategory>
    ): AppCategory {
        overrides[packageName]?.let { return it }

        if (isGameFlag) return AppCategory.GAMES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (systemCategory) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_ACCESSIBILITY -> return AppCategory.UTILITIES
            }
        }

        val pkg = packageName.lowercase(Locale.US)
        val lbl = label.lowercase(Locale.US)

        if (matchesAny(pkg, lbl, gameHints)) return AppCategory.GAMES
        if (matchesAny(pkg, lbl, socialHints)) return AppCategory.SOCIAL
        if (matchesAny(pkg, lbl, mediaHints)) return AppCategory.MEDIA
        if (matchesAny(pkg, lbl, productivityHints)) return AppCategory.PRODUCTIVITY
        if (matchesAny(pkg, lbl, utilityHints)) return AppCategory.UTILITIES

        return AppCategory.OTHER
    }

    fun buildInitials(label: String): String {
        if (label.isBlank()) return ""
        val sb = StringBuilder()
        var newWord = true
        for (ch in label) {
            if (ch.isLetterOrDigit()) {
                if (newWord) {
                    sb.append(ch.lowercaseChar())
                    newWord = false
                }
            } else {
                newWord = true
            }
        }
        return sb.toString()
    }

    private fun matchesAny(pkg: String, lbl: String, keywords: List<String>): Boolean {
        for (k in keywords) {
            if (pkg.contains(k) || lbl.contains(k)) return true
        }
        return false
    }

    private val productivityHints = listOf(
        "calendar", "mail", "gmail", "outlook", "notes", "keep", "docs", "sheets",
        "slides", "drive", "onedrive", "dropbox", "office", "notion", "todo", "task",
        "slack", "teams", "zoom", "meet", "clock", "alarm", "calculator", "files",
        "myfiles", "recorder", "voice", "scanner", "pdf", "translate", "work", "trello",
        "asana", "evernote", "obsidian", "linear", "jira", "github"
    )

    private val socialHints = listOf(
        "whatsapp", "telegram", "signal", "discord", "messenger", "messages", "sms",
        "mms", "dialer", "phone", "contacts", "instagram", "facebook", "twitter",
        "x.com", "threads", "snapchat", "linkedin", "reddit", "pinterest", "tiktok",
        "wechat", "viber", "line", "mastodon", "bluesky", "social", "chat"
    )

    private val mediaHints = listOf(
        "youtube", "spotify", "music", "audio", "podcast", "audible", "netflix",
        "disney", "primevideo", "hulu", "twitch", "gallery", "photos", "camera",
        "video", "player", "vlc", "mxplayer", "soundcloud", "tidal", "applemusic",
        "pandora", "radio", "snapseed", "lightroom", "editor", "studio", "fm"
    )

    private val utilityHints = listOf(
        "settings", "browser", "chrome", "firefox", "edge", "brave", "sbrowser",
        "internet", "maps", "waze", "uber", "lyft", "weather", "wallet", "pay",
        "bank", "authenticator", "bitwarden", "1password", "keepass", "vpn",
        "compass", "health", "fit", "store", "play", "galaxy", "devicecare",
        "smartthings", "find", "search"
    )

    private val gameHints = listOf(
        "game", "playgames", "minecraft", "roblox", "pubg", "fortnite", "chess",
        "sudoku", "puzzle", "arcade", "genshin", "clash", "brawl", "ea.", "ubisoft",
        "supercell", "gameloft", "unity3d"
    )
}
