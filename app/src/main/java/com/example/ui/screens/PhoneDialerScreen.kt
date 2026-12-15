package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.model.KeypadStyle
import com.example.model.PhoneCallDesign
import com.example.model.T9DialerEngine
import com.example.system.SimSubscriptionHelper
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.components.SpeedDialAssignDialog
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.toFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DialerTab(val label: String) {
    FAVORITES("Favorites"),
    RECENTS("Recents"),
    KEYPAD("Keypad"),
    CONTACTS("Contacts"),
    VOICEMAIL("Voicemail")
}

private data class DialKeySpec(val digit: String, val letters: String)

private val DIAL_ROWS = listOf(
    listOf(DialKeySpec("1", ""), DialKeySpec("2", "ABC"), DialKeySpec("3", "DEF")),
    listOf(DialKeySpec("4", "GHI"), DialKeySpec("5", "JKL"), DialKeySpec("6", "MNO")),
    listOf(DialKeySpec("7", "PQRS"), DialKeySpec("8", "TUV"), DialKeySpec("9", "WXYZ")),
    listOf(DialKeySpec("*", ""), DialKeySpec("0", "+"), DialKeySpec("#", ""))
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhoneDialerScreen(
    design: PhoneCallDesign,
    allDesigns: List<PhoneCallDesign>,
    contacts: List<ContactRecord>,
    callLogs: List<CallLogEntry>,
    repository: CommunicationRepository,
    isDefaultDialer: Boolean,
    hasCallLogPermission: Boolean,
    initialNumber: String?,
    onConsumeInitialNumber: () -> Unit,
    onBack: () -> Unit,
    onPlaceCall: (number: String, displayName: String?, contactId: String?) -> Unit,
    onPreviewIncomingCall: (ContactRecord?) -> Unit,
    onOpenContacts: () -> Unit,
    onOpenMessagesForNumber: (String) -> Unit,
    onSaveQuickContact: (String) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPhonePermissions: () -> Unit,
    onSelectDesign: (String) -> Unit,
    onSaveDesign: (PhoneCallDesign) -> Unit,
    onCreateDesign: (PhoneCallDesign?) -> PhoneCallDesign,
    onDeleteDesign: (String) -> Unit,
    onRestoreDefaultDesigns: () -> Unit,
    onPickDesignBackground: (String) -> Unit,
    onPickDesignAvatar: (String) -> Unit,
    onOpenRecentCallsScreen: () -> Unit = {},
    onOpenMiniThemeEditor: () -> Unit = {},
    speedDialMap: Map<Int, String> = emptyMap(),
    selectedSimSlot: Int? = null,
    onSetSpeedDial: (Int, String?) -> Unit = { _, _ -> },
    onSelectSimSlot: (Int?) -> Unit = {}
) {
    val context = LocalContext.current
    val activeSims = remember(context) { SimSubscriptionHelper.getActiveSims(context) }
    var showDesignStudio by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(DialerTab.KEYPAD) }
    var dialedNumber by remember { mutableStateOf("") }
    var dismissDefaultBanner by remember { mutableStateOf(false) }
    var speedDialEditDigit by remember { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(initialNumber) {
        if (!initialNumber.isNullOrBlank()) {
            dialedNumber = initialNumber
            activeTab = DialerTab.KEYPAD
            onConsumeInitialNumber()
        }
    }

    BackHandler {
        if (showDesignStudio) {
            showDesignStudio = false
        } else {
            onBack()
        }
    }

    if (showDesignStudio) {
        PhoneDesignStudioScreen(
            designs = allDesigns,
            activeDesignId = design.id,
            repository = repository,
            onSelectDesign = onSelectDesign,
            onSaveDesign = onSaveDesign,
            onCreateDesign = onCreateDesign,
            onDeleteDesign = onDeleteDesign,
            onRestoreDefaults = onRestoreDefaultDesigns,
            onPickBackgroundPhoto = onPickDesignBackground,
            onPickCallerAvatarPhoto = onPickDesignAvatar,
            onPreviewIncoming = { selectedDesignId ->
                onSelectDesign(selectedDesignId)
                onPreviewIncomingCall(contacts.firstOrNull())
            },
            onBack = { showDesignStudio = false }
        )
        return
    }

    val fontFamily = design.fontChoice.toFontFamily()
    val primaryColor = Color(design.primaryAccentHex)
    val onPrimaryAccent = bestContrastInk(primaryColor)
    val islandTopClearance = LocalDynamicIslandTopClearance.current
    val isLightBg = rememberDesignIsLight(
        repository = repository,
        mode = design.backgroundMode,
        primaryColorHex = design.backgroundColorHex,
        imageFile = design.backgroundImageFile,
        dimAlpha = design.backgroundDimAlpha
    )
    val inkColor = if (design.backgroundImageFile != null) {
        if (isLightBg) Color(0xFF0F172A) else Color.White
    } else {
        Color(design.onSurfaceColorHex)
    }
    val mutedInk = inkColor.copy(alpha = 0.62f)
    val t9Matches = remember(dialedNumber, contacts) {
        if (dialedNumber.isBlank()) emptyList()
        else T9DialerEngine.matchContacts(dialedNumber, contacts, limit = 5)
    }
    val matchedContact = t9Matches.firstOrNull()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phone_dialer_screen")
    ) {
        val isCompactHeight = maxHeight < 640.dp
        val keySizeDp = if (isCompactHeight) 56.dp else 74.dp
        val keyRowGapDp = if (isCompactHeight) 8.dp else 14.dp
        val callBtnSizeDp = if (isCompactHeight) 58.dp else 70.dp

        DesignBackgroundLayer(
            repository = repository,
            mode = design.backgroundMode,
            primaryColorHex = design.backgroundColorHex,
            secondaryColorHex = design.backgroundSecondaryHex,
            imageFile = design.backgroundImageFile,
            dimAlpha = design.backgroundDimAlpha
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Toolbar: Home back & Phone Design Studio pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("phone_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = inkColor
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Surface(
                        onClick = { showDesignStudio = true },
                        shape = RoundedCornerShape(50),
                        color = inkColor.copy(alpha = if (isLightBg) 0.08f else 0.14f),
                        modifier = Modifier.testTag("phone_open_designs_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CommGlyphIcon(
                                glyph = CommGlyph.PALETTE,
                                tint = inkColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = design.name,
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 92.dp)
                            )
                        }
                    }
                }
            }

            if (!isDefaultDialer && !dismissDefaultBanner) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = inkColor.copy(alpha = if (isLightBg) 0.06f else 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use QuHome for incoming calls",
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor
                            )
                            Text(
                                text = "Set as Default Phone to replace system call UI",
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                color = mutedInk
                            )
                        }
                        TextButton(
                            onClick = onRequestDefaultDialer,
                            modifier = Modifier.testTag("phone_set_default_dialer_btn")
                        ) {
                            Text("Enable", color = primaryColor, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { dismissDefaultBanner = true }) {
                            Text("Later", color = mutedInk, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (activeTab == DialerTab.KEYPAD) {
                if (!isCompactHeight) Spacer(Modifier.weight(0.55f))
                // Number display area (matching Image 2 clean top display)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = dialedNumber.ifEmpty { "Enter number" },
                        fontFamily = fontFamily,
                        fontSize = when {
                            isCompactHeight -> 24.sp
                            dialedNumber.length > 13 -> 26.sp
                            else -> 34.sp
                        },
                        fontWeight = if (dialedNumber.isEmpty()) FontWeight.Light else FontWeight.Medium,
                        letterSpacing = 1.5.sp,
                        color = if (dialedNumber.isEmpty()) mutedInk.copy(alpha = 0.45f) else inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialer_number_display")
                    )
                    if (t9Matches.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("dialer_t9_matches_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            t9Matches.forEach { contact ->
                                Surface(
                                    onClick = { onPlaceCall(contact.phoneNumber, contact.name, contact.id) },
                                    shape = RoundedCornerShape(50),
                                    color = primaryColor.copy(alpha = 0.16f),
                                    modifier = Modifier.testTag("t9_match_${contact.id}")
                                ) {
                                    Text(
                                        text = "${contact.name} · ${contact.phoneNumber}",
                                        fontFamily = fontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isLightBg) primaryColor else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    } else if (!isCompactHeight) {
                        Spacer(Modifier.height(18.dp))
                    }
                }
                Spacer(Modifier.height(if (isCompactHeight) 4.dp else 10.dp))
            }

            // Signature 5-Tab Top Icon Strip (Favorites | Recents | Keypad | Contacts | Voicemail — Image 2!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DialerTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) primaryColor else mutedInk,
                        label = "dialer_tab_tint"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (tab == DialerTab.CONTACTS) {
                                    onOpenContacts()
                                } else {
                                    activeTab = tab
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("dialer_tab_${tab.name}")
                    ) {
                        when (tab) {
                            DialerTab.FAVORITES -> Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            DialerTab.RECENTS -> CommGlyphIcon(
                                glyph = CommGlyph.RECENTS_CLOCK,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            DialerTab.KEYPAD -> CommGlyphIcon(
                                glyph = CommGlyph.KEYPAD,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            DialerTab.CONTACTS -> Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            DialerTab.VOICEMAIL -> CommGlyphIcon(
                                glyph = CommGlyph.VOICEMAIL,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontFamily = fontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }

            when (activeTab) {
                DialerTab.KEYPAD -> {
                    Spacer(Modifier.height(if (isCompactHeight) 2.dp else 6.dp))
                    // 3x4 Keypad Grid styled by active design (3D Paper / Obsidian Round / Glass / Ring / Pill)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(keyRowGapDp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DIAL_ROWS.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                row.forEach { keySpec ->
                                    val digitInt = keySpec.digit.toIntOrNull()
                                    val assignedNum = if (digitInt != null && digitInt in 2..9) speedDialMap[digitInt] else null
                                    val speedDialHint = remember(assignedNum, contacts) {
                                        if (assignedNum.isNullOrBlank()) null
                                        else {
                                            val matched = contacts.firstOrNull {
                                                repository.normalizePhoneKey(it.phoneNumber) == repository.normalizePhoneKey(assignedNum)
                                            }
                                            matched?.name?.split(' ')?.mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                                ?.take(2)?.joinToString("") ?: "SD"
                                        }
                                    }
                                    StyledDialpadKey(
                                        spec = keySpec,
                                        design = design,
                                        keySizeDp = keySizeDp,
                                        speedDialHint = speedDialHint,
                                        onTap = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (dialedNumber.length < 22) {
                                                dialedNumber += keySpec.digit
                                            }
                                        },
                                        onLongTap = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            when {
                                                keySpec.digit == "0" -> dialedNumber += "+"
                                                keySpec.digit == "1" -> onPlaceCall("*86", "Voicemail", null)
                                                digitInt != null && digitInt in 2..9 -> {
                                                    if (!assignedNum.isNullOrBlank()) {
                                                        val matched = contacts.firstOrNull {
                                                            repository.normalizePhoneKey(it.phoneNumber) == repository.normalizePhoneKey(assignedNum)
                                                        }
                                                        onPlaceCall(assignedNum, matched?.name, matched?.id)
                                                    } else {
                                                        speedDialEditDigit = digitInt
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Dual-SIM Selector Pill (shows detected SIMs or allows SIM 1 / SIM 2 toggle)
                    if (activeSims.size >= 2 || selectedSimSlot != null) {
                        Spacer(Modifier.height(8.dp))
                        val effectiveSlots = if (activeSims.size >= 2) {
                            activeSims.map { it.slotIndex to "SIM ${it.slotIndex + 1} · ${it.displayName}" }
                        } else {
                            listOf(0 to "SIM 1", 1 to "SIM 2")
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("dialer_dual_sim_bar")
                        ) {
                            effectiveSlots.forEach { (slotIdx, label) ->
                                val isSel = (selectedSimSlot ?: 0) == slotIdx
                                val simColor = Color(SimSubscriptionHelper.badgeColorForSlot(slotIdx, activeSims))
                                Surface(
                                    onClick = { onSelectSimSlot(slotIdx) },
                                    shape = RoundedCornerShape(50),
                                    color = if (isSel) simColor.copy(alpha = 0.24f) else inkColor.copy(alpha = 0.08f),
                                    modifier = Modifier.testTag("dialer_sim_slot_$slotIdx")
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = fontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSel) (if (isLightBg) simColor else Color.White) else mutedInk,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(if (isCompactHeight) 8.dp else 14.dp))

                    // Bottom Action Row: Add Contact | Call Button | Backspace (Image 2!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isCompactHeight) 8.dp else 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable(enabled = dialedNumber.isNotBlank()) {
                                    onSaveQuickContact(dialedNumber)
                                }
                                .testTag("dialer_add_contact_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            CommGlyphIcon(
                                glyph = CommGlyph.PERSON_ADD,
                                tint = if (dialedNumber.isNotBlank()) inkColor else mutedInk.copy(alpha = 0.35f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(callBtnSizeDp)
                                .shadow(
                                    elevation = if (design.keypadStyle == KeypadStyle.NEUMORPHIC_3D) 10.dp else 4.dp,
                                    shape = CircleShape,
                                    ambientColor = primaryColor.copy(alpha = 0.45f),
                                    spotColor = primaryColor.copy(alpha = 0.45f)
                                )
                                .clip(CircleShape)
                                .background(primaryColor)
                                .clickable {
                                    val target = dialedNumber.ifBlank { callLogs.firstOrNull()?.phoneNumber.orEmpty() }
                                    if (target.isNotBlank()) {
                                        onPlaceCall(target, matchedContact?.name, matchedContact?.id)
                                    } else {
                                        onPreviewIncomingCall(contacts.firstOrNull())
                                    }
                                }
                                .testTag("dialer_call_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Place Call",
                                tint = onPrimaryAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        if (dialedNumber.isNotEmpty()) {
                                            dialedNumber = dialedNumber.dropLast(1)
                                        }
                                    },
                                    onLongClick = { dialedNumber = "" }
                                )
                                .testTag("dialer_backspace_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            CommGlyphIcon(
                                glyph = CommGlyph.BACKSPACE,
                                tint = if (dialedNumber.isNotEmpty()) inkColor else mutedInk.copy(alpha = 0.35f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                DialerTab.RECENTS -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Calls (${callLogs.size})",
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkColor
                        )
                        Surface(
                            onClick = onOpenRecentCallsScreen,
                            shape = RoundedCornerShape(50),
                            color = primaryColor.copy(alpha = if (isLightBg) 0.14f else 0.22f),
                            modifier = Modifier.testTag("dialer_open_full_recents_btn")
                        ) {
                            Text(
                                text = "Full History →",
                                fontFamily = fontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLightBg) primaryColor else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (!hasCallLogPermission) {
                        PermissionHintCard(
                            title = "Sync Device Call History",
                            subtitle = "Grant Call Log permission to view recent mobile calls here.",
                            actionLabel = "Grant",
                            inkColor = inkColor,
                            accentColor = primaryColor,
                            onAction = onRequestPhonePermissions
                        )
                    }
                    if (callLogs.isEmpty()) {
                        EmptyDialerTabCard(
                            title = "No recent calls yet",
                            subtitle = "Your recent calls will appear here.",
                            inkColor = inkColor
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(callLogs, key = { it.id }) { entry ->
                                val matched = contacts.firstOrNull { it.id == entry.contactId }
                                Surface(
                                    onClick = { onPlaceCall(entry.phoneNumber, entry.name, entry.contactId) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = inkColor.copy(alpha = if (isLightBg) 0.06f else 0.08f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CallerAvatarView(
                                            repository = repository,
                                            displayName = entry.name,
                                            customAvatarFile = matched?.customAvatarFile,
                                            devicePhotoUri = matched?.devicePhotoUri,
                                            shape = CallerAvatarShape.CIRCLE,
                                            size = 44.dp,
                                            accentColor = if (entry.type == CallLogType.MISSED) Color(design.declineAccentHex) else primaryColor,
                                            showRing = false
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.name,
                                                fontFamily = fontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (entry.type == CallLogType.MISSED) Color(design.declineAccentHex) else inkColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entry.type.label} · ${formatCallTimestamp(entry.timestamp)}",
                                                fontFamily = fontFamily,
                                                fontSize = 12.sp,
                                                color = mutedInk
                                            )
                                        }
                                        IconButton(onClick = { onOpenMessagesForNumber(entry.phoneNumber) }) {
                                            CommGlyphIcon(
                                                glyph = CommGlyph.MESSAGE_BUBBLE,
                                                tint = mutedInk,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = { onPlaceCall(entry.phoneNumber, entry.name, entry.contactId) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Call,
                                                contentDescription = "Call ${entry.name}",
                                                tint = primaryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DialerTab.FAVORITES -> {
                    val favorites = remember(contacts) { contacts.filter { it.isFavorite } }
                    if (favorites.isEmpty()) {
                        EmptyDialerTabCard(
                            title = "No favorite contacts yet",
                            subtitle = "Star contacts in QuHome Contacts for one-tap speed dial.",
                            inkColor = inkColor
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(favorites, key = { it.id }) { contact ->
                                Surface(
                                    onClick = { onPlaceCall(contact.phoneNumber, contact.name, contact.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = inkColor.copy(alpha = if (isLightBg) 0.06f else 0.08f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CallerAvatarView(
                                            repository = repository,
                                            displayName = contact.name,
                                            customAvatarFile = contact.customAvatarFile,
                                            devicePhotoUri = contact.devicePhotoUri,
                                            shape = design.avatarShape,
                                            size = 46.dp,
                                            accentColor = primaryColor,
                                            showRing = true
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.name,
                                                fontFamily = fontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = inkColor
                                            )
                                            Text(
                                                text = contact.phoneNumber,
                                                fontFamily = fontFamily,
                                                fontSize = 12.sp,
                                                color = mutedInk
                                            )
                                        }
                                        IconButton(onClick = { onPlaceCall(contact.phoneNumber, contact.name, contact.id) }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = primaryColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DialerTab.VOICEMAIL -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CommGlyphIcon(
                            glyph = CommGlyph.VOICEMAIL,
                            tint = primaryColor,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Carrier Voicemail",
                            fontFamily = fontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap below to dial your voicemail inbox (*86 / 1)",
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            color = mutedInk,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            onClick = { onPlaceCall("*86", "Voicemail", null) },
                            shape = RoundedCornerShape(50),
                            color = primaryColor
                        ) {
                            Text(
                                text = "Call Voicemail",
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = onPrimaryAccent,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                DialerTab.CONTACTS -> Unit
            }
        }
    }

    speedDialEditDigit?.let { digit ->
        SpeedDialAssignDialog(
            digit = digit,
            currentNumber = speedDialMap[digit],
            contacts = contacts,
            onAssign = { number -> onSetSpeedDial(digit, number) },
            onDismiss = { speedDialEditDigit = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StyledDialpadKey(
    spec: DialKeySpec,
    design: PhoneCallDesign,
    keySizeDp: androidx.compose.ui.unit.Dp,
    speedDialHint: String? = null,
    onTap: () -> Unit,
    onLongTap: () -> Unit
) {
    val fontFamily = design.fontChoice.toFontFamily()
    val surface = Color(design.surfaceColorHex)
    val ink = Color(design.onSurfaceColorHex)
    val accent = Color(design.primaryAccentHex)
    val isCompact = keySizeDp < 64.dp

    val isLightSurface = surface.luminance() > 0.48f
    val keyModifier = when (design.keypadStyle) {
        KeypadStyle.NEUMORPHIC_3D -> {
            // Adaptive 3D raised paper dialpad for both light and dark surfaces
            val shadowGlow = if (isLightSurface) Color(0xFF94A3B8).copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.62f)
            val highlightGlow = if (isLightSurface) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.14f)
            val topBevel = if (isLightSurface) {
                Color.White.copy(alpha = 0.96f)
            } else {
                Color(
                    red = (surface.red + 0.08f).coerceAtMost(1f),
                    green = (surface.green + 0.08f).coerceAtMost(1f),
                    blue = (surface.blue + 0.10f).coerceAtMost(1f),
                    alpha = 1f
                )
            }
            val bottomBevel = Color(
                red = (surface.red * 0.88f).coerceIn(0f, 1f),
                green = (surface.green * 0.89f).coerceIn(0f, 1f),
                blue = (surface.blue * 0.92f).coerceIn(0f, 1f),
                alpha = 1f
            )
            val borderColors = if (isLightSurface) {
                listOf(Color.White, Color(0xFFCBD5E1).copy(alpha = 0.55f))
            } else {
                listOf(Color.White.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.50f))
            }
            Modifier
                .size(keySizeDp)
                .drawBehind {
                    val radius = size.minDimension / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(shadowGlow, Color.Transparent),
                            center = Offset(center.x + 8.dp.toPx(), center.y + 10.dp.toPx()),
                            radius = radius * 1.18f
                        ),
                        radius = radius * 1.18f,
                        center = Offset(center.x + 8.dp.toPx(), center.y + 10.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(highlightGlow, Color.Transparent),
                            center = Offset(center.x - 5.dp.toPx(), center.y - 5.dp.toPx()),
                            radius = radius * 1.05f
                        ),
                        radius = radius * 1.05f,
                        center = Offset(center.x - 5.dp.toPx(), center.y - 5.dp.toPx())
                    )
                }
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(topBevel, surface, bottomBevel),
                        start = Offset(0f, 0f),
                        end = Offset(180f, 180f)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(colors = borderColors),
                    shape = CircleShape
                )
        }

        KeypadStyle.CIRCULAR_FLAT -> {
            // Obsidian dark round keys (Image 2!)
            Modifier
                .size(keySizeDp)
                .clip(CircleShape)
                .background(surface.copy(alpha = 0.88f))
        }

        KeypadStyle.GLASS_SQUIRCLE -> {
            Modifier
                .size(keySizeDp)
                .clip(RoundedCornerShape(22.dp))
                .background(surface.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
        }

        KeypadStyle.OUTLINED_RING -> {
            Modifier
                .size(keySizeDp)
                .clip(CircleShape)
                .background(surface.copy(alpha = 0.16f))
                .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape)
        }

        KeypadStyle.PILL_MATRIX -> {
            Modifier
                .width(if (isCompact) 72.dp else 86.dp)
                .height(if (isCompact) 52.dp else 64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(surface.copy(alpha = 0.92f))
                .border(1.dp, ink.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
        }
    }

    Box(
        modifier = keyModifier
            .combinedClickable(onClick = onTap, onLongClick = onLongTap)
            .testTag("dial_key_${spec.digit}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = spec.digit,
                fontFamily = fontFamily,
                fontSize = when {
                    isCompact -> 21.sp
                    spec.digit == "*" -> 32.sp
                    else -> 27.sp
                },
                fontWeight = if (design.keypadStyle == KeypadStyle.NEUMORPHIC_3D) FontWeight.Normal else FontWeight.Medium,
                color = ink
            )
            if (!speedDialHint.isNullOrBlank()) {
                Text(
                    text = "★ $speedDialHint",
                    fontFamily = fontFamily,
                    fontSize = if (isCompact) 8.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            } else if (spec.letters.isNotEmpty()) {
                Text(
                    text = spec.letters,
                    fontFamily = fontFamily,
                    fontSize = if (isCompact) 9.sp else 10.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.Medium,
                    color = ink.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun PermissionHintCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    inkColor: Color,
    accentColor: Color,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = inkColor.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = inkColor)
                Text(subtitle, fontSize = 11.sp, color = inkColor.copy(alpha = 0.65f))
            }
            TextButton(onClick = onAction) {
                Text(actionLabel, color = accentColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EmptyDialerTabCard(
    title: String,
    subtitle: String,
    inkColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = inkColor
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = inkColor.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )
    }
}

private fun formatCallTimestamp(millis: Long): String {
    return try {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
    } catch (_: Throwable) {
        ""
    }
}
