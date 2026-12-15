package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunicationRepository
import com.example.model.CallLogEntry
import com.example.model.CallLogType
import com.example.model.CallerAvatarShape
import com.example.model.ContactRecord
import com.example.model.PhoneCallDesign
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.toFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class RecentCallFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    INCOMING("Incoming"),
    OUTGOING("Outgoing")
}

@Composable
fun RecentCallsScreen(
    callLogs: List<CallLogEntry>,
    contacts: List<ContactRecord>,
    activePhoneDesign: PhoneCallDesign,
    allPhoneDesigns: List<PhoneCallDesign>,
    repository: CommunicationRepository,
    hasCallLogPermission: Boolean,
    onBack: () -> Unit,
    onTriggerCall: (number: String, displayName: String?, contactId: String?) -> Unit,
    onPreviewIncomingCall: (ContactRecord?, designIdOverride: String?) -> Unit,
    onOpenMessage: (phoneNumber: String) -> Unit,
    onOpenDialer: () -> Unit,
    onOpenMiniThemeEditor: () -> Unit,
    onDeleteLocalLog: (String) -> Unit,
    onClearLocalLogs: () -> Unit,
    onRequestCallLogPermission: () -> Unit,
    blockedNumbers: Set<String> = emptySet(),
    silenceUnknownCallers: Boolean = false,
    onToggleBlockNumber: (String) -> Unit = {},
    onSetSilenceUnknownCallers: (Boolean) -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf(RecentCallFilter.ALL) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    BackHandler {
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else {
            onBack()
        }
    }

    val fontFamily = activePhoneDesign.fontChoice.toFontFamily()
    val accentColor = Color(activePhoneDesign.primaryAccentHex)
    val onAccentColor = bestContrastInk(accentColor)
    val missedColor = Color(activePhoneDesign.declineAccentHex)
    val semanticColors = LocalQuietSemanticColors.current
    val islandTopClearance = LocalDynamicIslandTopClearance.current
    val isLightBg = rememberDesignIsLight(
        repository = repository,
        mode = activePhoneDesign.backgroundMode,
        primaryColorHex = activePhoneDesign.backgroundColorHex,
        imageFile = activePhoneDesign.backgroundImageFile,
        dimAlpha = activePhoneDesign.backgroundDimAlpha
    )
    val inkColor = if (activePhoneDesign.backgroundImageFile != null) {
        if (isLightBg) Color(0xFF0F172A) else Color.White
    } else {
        Color(activePhoneDesign.onSurfaceColorHex)
    }
    val mutedInk = inkColor.copy(alpha = 0.62f)
    val cardColor = if (isLightBg) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.08f)

    val designNamesById = remember(allPhoneDesigns) {
        allPhoneDesigns.associate { it.id to it.name }
    }

    val filteredLogs = remember(callLogs, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        callLogs.filter { entry ->
            val typeMatch = when (selectedFilter) {
                RecentCallFilter.ALL -> true
                RecentCallFilter.MISSED -> entry.type == CallLogType.MISSED
                RecentCallFilter.INCOMING -> entry.type == CallLogType.INCOMING
                RecentCallFilter.OUTGOING -> entry.type == CallLogType.OUTGOING
            }
            val queryMatch = q.isEmpty() ||
                entry.name.lowercase().contains(q) ||
                entry.phoneNumber.lowercase().contains(q)
            typeMatch && queryMatch
        }
    }

    val localLogCount = remember(callLogs) { callLogs.count { !it.isFromDevice } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recent_calls_screen")
    ) {
        DesignBackgroundLayer(
            repository = repository,
            mode = activePhoneDesign.backgroundMode,
            primaryColorHex = activePhoneDesign.backgroundColorHex,
            secondaryColorHex = activePhoneDesign.backgroundSecondaryHex,
            imageFile = activePhoneDesign.backgroundImageFile,
            dimAlpha = activePhoneDesign.backgroundDimAlpha
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("recent_calls_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = inkColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recent Calls",
                        fontFamily = fontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor
                    )
                    Text(
                        text = "Tap any call to launch custom call UI",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = mutedInk
                    )
                }
                IconButton(
                    onClick = onOpenMiniThemeEditor,
                    modifier = Modifier.testTag("recent_calls_theme_editor_btn")
                ) {
                    CommGlyphIcon(CommGlyph.PALETTE, inkColor, Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("recent_calls_search_btn")
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search recent calls",
                        tint = inkColor
                    )
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search caller or number…", color = mutedInk) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = inkColor,
                        unfocusedTextColor = inkColor,
                        focusedContainerColor = cardColor,
                        unfocusedContainerColor = cardColor,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = inkColor.copy(alpha = 0.22f),
                        cursorColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("recent_calls_search_input")
                )
            }

            // Filter Chips + Clear Local Logs
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = cardColor,
                labelColor = inkColor,
                selectedContainerColor = accentColor.copy(alpha = 0.24f),
                selectedLabelColor = if (isLightBg) Color(0xFF0F172A) else Color.White
            )
            val chipBorder = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = inkColor.copy(alpha = 0.20f),
                selectedBorderColor = accentColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecentCallFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        colors = chipColors,
                        border = chipBorder,
                        label = { Text(filter.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("recent_calls_filter_${filter.name}")
                    )
                }
                FilterChip(
                    selected = silenceUnknownCallers,
                    onClick = { onSetSilenceUnknownCallers(!silenceUnknownCallers) },
                    colors = chipColors,
                    border = chipBorder,
                    label = { Text(if (silenceUnknownCallers) "Silence Unknown: On" else "Silence Unknown", fontSize = 12.sp) },
                    modifier = Modifier.testTag("recent_calls_silence_unknown_chip")
                )
                if (localLogCount > 0) {
                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.testTag("recent_calls_clear_local_btn")
                    ) {
                        Text("Clear Local ($localLogCount)", color = missedColor, fontSize = 12.sp)
                    }
                }
            }

            // Local Privacy & Permission Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = inkColor.copy(alpha = if (isLightBg) 0.06f else 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private On-Device Log",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkColor
                        )
                        Text(
                            text = if (hasCallLogPermission) {
                                "Stored locally in Room DB + synced with device history."
                            } else {
                                "Stored locally in Room DB. Grant Call Log permission to also sync system calls."
                            },
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            color = mutedInk
                        )
                    }
                    if (!hasCallLogPermission) {
                        TextButton(onClick = onRequestCallLogPermission) {
                            Text("Sync", color = accentColor, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CommGlyphIcon(
                        glyph = CommGlyph.RECENTS_CLOCK,
                        tint = accentColor,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (callLogs.isEmpty()) "No recent calls logged" else "No matching calls",
                        fontFamily = fontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Place a call from the keypad to view your private on-device call history here.",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = mutedInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        onClick = onOpenDialer,
                        shape = RoundedCornerShape(50),
                        color = accentColor,
                        modifier = Modifier.testTag("recent_calls_open_dialer_btn")
                    ) {
                        Text(
                            text = "Open Keypad",
                            color = onAccentColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("recent_calls_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { entry ->
                        val normNum = repository.normalizePhoneKey(entry.phoneNumber)
                        val matchedContact = contacts.firstOrNull {
                            (entry.contactId != null && it.id == entry.contactId) ||
                                (normNum.isNotBlank() && repository.normalizePhoneKey(it.phoneNumber) == normNum)
                        }
                        val themeId = matchedContact?.customCallDesignId ?: entry.appliedDesignId
                        val themeName = themeId?.let { designNamesById[it] }
                        val typeColor = when (entry.type) {
                            CallLogType.MISSED -> missedColor
                            CallLogType.INCOMING -> semanticColors.info
                            CallLogType.OUTGOING -> accentColor
                        }

                        Surface(
                            onClick = {
                                onTriggerCall(entry.phoneNumber, matchedContact?.name ?: entry.name, matchedContact?.id ?: entry.contactId)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = cardColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recent_call_item_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CallerAvatarView(
                                    repository = repository,
                                    displayName = matchedContact?.name ?: entry.name,
                                    customAvatarFile = matchedContact?.customAvatarFile,
                                    devicePhotoUri = matchedContact?.devicePhotoUri,
                                    shape = activePhoneDesign.avatarShape,
                                    size = 46.dp,
                                    accentColor = typeColor,
                                    showRing = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = matchedContact?.name ?: entry.name,
                                            fontFamily = fontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (entry.type == CallLogType.MISSED) missedColor else inkColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (entry.simSlot != null) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(com.example.system.SimSubscriptionHelper.badgeColorForSlot(entry.simSlot)).copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = com.example.system.SimSubscriptionHelper.formatSlotLabel(entry.simSlot) ?: "SIM",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(com.example.system.SimSubscriptionHelper.badgeColorForSlot(entry.simSlot)),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        val isBlocked = normNum.isNotBlank() && blockedNumbers.contains(normNum)
                                        if (isBlocked) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = missedColor.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = "Blocked",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = missedColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(entry.type.label)
                                            append(" · ")
                                            append(formatRecentCallDate(entry.timestamp))
                                            if (entry.durationSeconds > 0) {
                                                append(" · ")
                                                append(formatCallDuration(entry.durationSeconds))
                                            }
                                        },
                                        fontFamily = fontFamily,
                                        fontSize = 12.sp,
                                        color = mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!themeName.isNullOrBlank()) {
                                            Surface(
                                                onClick = {
                                                    val previewTarget = matchedContact ?: ContactRecord(
                                                        id = entry.contactId ?: "log_${entry.id}",
                                                        name = entry.name,
                                                        phoneNumber = entry.phoneNumber,
                                                        customCallDesignId = entry.appliedDesignId
                                                    )
                                                    onPreviewIncomingCall(previewTarget, themeId)
                                                },
                                                shape = RoundedCornerShape(50),
                                                color = accentColor.copy(alpha = 0.14f),
                                                modifier = Modifier
                                                    .padding(top = 3.dp)
                                                    .testTag("recent_call_preview_${entry.id}")
                                            ) {
                                                Text(
                                                    text = "Theme: $themeName",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isLightBg) accentColor else Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        val isBlocked = normNum.isNotBlank() && blockedNumbers.contains(normNum)
                                        Text(
                                            text = if (isBlocked) "Unblock" else "Block",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isBlocked) accentColor else missedColor.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .clickable { onToggleBlockNumber(entry.phoneNumber) }
                                                .testTag("recent_call_block_${entry.id}")
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { onOpenMessage(entry.phoneNumber) }
                                            .testTag("recent_call_msg_${entry.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CommGlyphIcon(
                                            glyph = CommGlyph.MESSAGE_BUBBLE,
                                            tint = mutedInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (!entry.isFromDevice) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteLocalLog(entry.id) }
                                                .testTag("recent_call_delete_${entry.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete log entry",
                                                tint = mutedInk,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                            .clickable {
                                                onTriggerCall(
                                                    entry.phoneNumber,
                                                    matchedContact?.name ?: entry.name,
                                                    matchedContact?.id ?: entry.contactId
                                                )
                                            }
                                            .testTag("recent_call_dial_${entry.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Call ${entry.name}",
                                            tint = onAccentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Local Call History?") },
            text = {
                Text("This permanently removes all QuHome local call logs from this device's private Room database. System carrier logs are unaffected.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearLocalLogs()
                    },
                    modifier = Modifier.testTag("recent_calls_confirm_clear_btn")
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatRecentCallDate(millis: Long): String {
    return try {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
    } catch (_: Throwable) {
        ""
    }
}

private fun formatCallDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}
