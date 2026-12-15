package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.example.data.CommunicationRepository
import com.example.model.CallerAvatarShape
import com.example.model.ChatMessage
import com.example.model.ContactRecord
import com.example.model.MessageBubbleStyle
import com.example.model.MessageHeaderStyle
import com.example.model.MessageThread
import com.example.model.MessagingDesign
import com.example.model.OtpExtractor
import com.example.model.ScheduledSmsMessage
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.CurvedWaveBackdrop
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.components.MessagingThemeCreatorDialog
import com.example.ui.components.ScheduleSmsDialog
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.ensureReadableAccent
import com.example.ui.theme.toFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessagesScreen(
    design: MessagingDesign,
    allDesigns: List<MessagingDesign>,
    threads: List<MessageThread>,
    messagesByThread: Map<String, List<ChatMessage>>,
    contacts: List<ContactRecord>,
    repository: CommunicationRepository,
    hasSmsPermission: Boolean,
    initialThreadAddress: String?,
    onConsumeInitialThreadAddress: () -> Unit,
    onBack: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenContacts: () -> Unit,
    onCallContact: (number: String, name: String?, contactId: String?) -> Unit,
    onSendMessage: (address: String, body: String, attachmentTag: String?) -> Unit,
    onDeleteThread: (String) -> Unit,
    onRequestSmsPermission: () -> Unit,
    onSelectDesign: (String) -> Unit,
    onSaveDesign: (MessagingDesign) -> Unit,
    onCreateDesign: (MessagingDesign?) -> MessagingDesign,
    onDeleteDesign: (String) -> Unit,
    onRestoreDefaultDesigns: () -> Unit,
    onPickDesignBackground: (String) -> Unit,
    scheduledMessages: List<ScheduledSmsMessage> = emptyList(),
    onTogglePinThread: (String) -> Unit = {},
    onScheduleMessage: (address: String, displayName: String, body: String, scheduledAtMillis: Long) -> Unit = { _, _, _, _ -> },
    onCancelScheduledMessage: (String) -> Unit = {},
    onSendScheduledNow: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showDesignStudio by remember { mutableStateOf(false) }
    var showQuickThemeCreator by remember { mutableStateOf(false) }
    var activeThreadAddress by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewMessageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialThreadAddress) {
        if (!initialThreadAddress.isNullOrBlank()) {
            activeThreadAddress = initialThreadAddress
            onConsumeInitialThreadAddress()
        }
    }

    BackHandler {
        when {
            showDesignStudio -> showDesignStudio = false
            activeThreadAddress != null -> activeThreadAddress = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    if (showDesignStudio) {
        MessagingDesignStudioScreen(
            designs = allDesigns,
            activeDesignId = design.id,
            repository = repository,
            onSelectDesign = onSelectDesign,
            onSaveDesign = onSaveDesign,
            onCreateDesign = onCreateDesign,
            onDeleteDesign = onDeleteDesign,
            onRestoreDefaults = onRestoreDefaultDesigns,
            onPickBackgroundPhoto = onPickDesignBackground,
            onBack = { showDesignStudio = false }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("messages_screen")
    ) {
        val isTwoPane = maxWidth >= 680.dp
        val openAddress = activeThreadAddress ?: if (isTwoPane) threads.firstOrNull()?.address else null

        if (!isTwoPane && openAddress != null) {
            val normKey = repository.normalizePhoneKey(openAddress)
            val matchedContact = contacts.firstOrNull {
                repository.normalizePhoneKey(it.phoneNumber) == normKey && normKey.isNotBlank()
            }
            val threadDesign = matchedContact?.customMessageDesignId?.let { customId ->
                allDesigns.firstOrNull { it.id == customId }
            } ?: design
            val threadId = if (normKey.isNotBlank()) "thr_$normKey" else "thr_${openAddress.trim()}"
            val threadMsgs = messagesByThread[threadId].orEmpty()
            val threadItem = threads.firstOrNull { it.id == threadId || repository.normalizePhoneKey(it.address) == normKey }
            val threadScheduled = scheduledMessages.filter {
                repository.normalizePhoneKey(it.address) == normKey || it.address == openAddress
            }
            ChatThreadView(
                address = openAddress,
                displayName = matchedContact?.name ?: openAddress,
                contact = matchedContact,
                messages = threadMsgs,
                scheduledForThread = threadScheduled,
                isPinned = threadItem?.isPinned == true,
                design = threadDesign,
                repository = repository,
                onBack = { activeThreadAddress = null },
                onCall = { onCallContact(openAddress, matchedContact?.name, matchedContact?.id) },
                onTogglePin = { onTogglePinThread(openAddress) },
                onOpenDesigns = { showDesignStudio = true },
                onSend = { body, tag -> onSendMessage(openAddress, body, tag) },
                onSchedule = { body, ts -> onScheduleMessage(openAddress, matchedContact?.name ?: openAddress, body, ts) },
                onCancelScheduled = onCancelScheduledMessage,
                onSendScheduledNow = onSendScheduledNow
            )
            return@BoxWithConstraints
        }

        val fontFamily = design.fontChoice.toFontFamily()
        val headerBg = Color(design.headerColorHex)
        val headerInk = Color(design.headerTextHex)
        val canvasBg = Color(design.canvasColorHex)
        val accent = Color(design.accentColorHex)
        val isCanvasLight = rememberDesignIsLight(
            repository = repository,
            mode = design.backgroundMode,
            primaryColorHex = design.canvasColorHex,
            imageFile = design.backgroundImageFile,
            dimAlpha = design.backgroundDimAlpha
        )
        val listInk = if (isCanvasLight) Color(0xFF1A2035) else Color.White
        val listMuted = listInk.copy(alpha = 0.62f)
        val readableAccent = ensureReadableAccent(accent, if (isCanvasLight) Color(0xFFF6F8FC) else Color(0xFF121620))
        val islandTop = LocalDynamicIslandTopClearance.current

        val filteredThreads = remember(threads, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) threads
            else threads.filter {
                it.displayName.lowercase().contains(q) ||
                    it.address.lowercase().contains(q) ||
                    it.lastMessage.lowercase().contains(q)
            }
        }

        DesignBackgroundLayer(
            repository = repository,
            mode = design.backgroundMode,
            primaryColorHex = design.canvasColorHex,
            secondaryColorHex = design.canvasSecondaryHex,
            imageFile = design.backgroundImageFile,
            dimAlpha = design.backgroundDimAlpha
        )

        Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(if (isTwoPane) 0.42f else 1f).fillMaxHeight()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Adaptive Header (Curved Wave Modychat style vs Flat vs Floating vs Editorial)
            Box(modifier = Modifier.fillMaxWidth()) {
                if (design.headerStyle == MessageHeaderStyle.CURVED_WAVE) {
                    CurvedWaveBackdrop(
                        headerColor = headerBg,
                        sheetColor = if (design.backgroundImageFile != null) Color.Transparent else canvasBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp + islandTop)
                    )
                } else if (design.headerStyle == MessageHeaderStyle.CLEAN_FLAT) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp + islandTop)
                            .background(headerBg)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = islandTop)
                        .padding(
                            horizontal = if (design.headerStyle == MessageHeaderStyle.FLOATING_PILL) 14.dp else 12.dp,
                            vertical = 8.dp
                        )
                        .then(
                            if (design.headerStyle == MessageHeaderStyle.FLOATING_PILL) {
                                Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(headerBg.copy(alpha = 0.92f))
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            } else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("messages_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home", tint = headerInk)
                        }
                        Text(
                            text = "Messages",
                            fontFamily = fontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = headerInk,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { showQuickThemeCreator = true },
                            shape = RoundedCornerShape(50),
                            color = headerInk.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("messages_quick_theme_creator_btn")
                        ) {
                            Text(
                                text = "+ Theme",
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = headerInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = { showDesignStudio = true },
                            shape = RoundedCornerShape(50),
                            color = headerInk.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("messages_open_designs_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CommGlyphIcon(CommGlyph.PALETTE, headerInk, Modifier.size(15.dp))
                                Text(
                                    text = "Designs",
                                    fontFamily = fontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = headerInk
                                )
                            }
                        }
                        IconButton(onClick = { searchOpen = !searchOpen }) {
                            Icon(
                                imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search messages",
                                tint = headerInk
                            )
                        }
                    }

                    // Modychat segmented switcher pill (Chats | Calls | Contacts — Image 4!)
                    if (design.headerStyle == MessageHeaderStyle.CURVED_WAVE || design.headerStyle == MessageHeaderStyle.FLOATING_PILL) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(headerInk.copy(alpha = 0.14f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeaderSegmentTab("Chats", selected = true, headerInk = headerInk, accent = headerInk.copy(alpha = 0.22f), onClick = {})
                            HeaderSegmentTab("Contacts", selected = false, headerInk = headerInk, accent = headerInk.copy(alpha = 0.22f), onClick = onOpenContacts)
                            HeaderSegmentTab("Calls", selected = false, headerInk = headerInk, accent = headerInk.copy(alpha = 0.22f), onClick = onOpenPhone)
                        }
                    }
                    if (design.headerStyle == MessageHeaderStyle.MINIMAL_LINE) {
                        HorizontalDivider(color = headerInk.copy(alpha = 0.12f))
                    }
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chats or phone numbers…", color = listMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = listInk,
                        unfocusedTextColor = listInk,
                        focusedBorderColor = readableAccent,
                        unfocusedBorderColor = listInk.copy(alpha = 0.22f),
                        focusedContainerColor = if (isCanvasLight) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.10f),
                        unfocusedContainerColor = if (isCanvasLight) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.08f),
                        cursorColor = readableAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (!hasSmsPermission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sync Device SMS", fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = listInk)
                            Text("Allow SMS access to read & send real mobile texts.", fontFamily = fontFamily, fontSize = 11.sp, color = listMuted)
                        }
                        TextButton(onClick = onRequestSmsPermission, modifier = Modifier.testTag("messages_grant_sms_btn")) {
                            Text("Connect", color = readableAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All Chats",
                    fontFamily = fontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = listInk
                )
                Text(
                    text = design.name,
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = readableAccent,
                    modifier = Modifier.clickable { showDesignStudio = true }
                )
            }

            if (filteredThreads.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CommGlyphIcon(CommGlyph.MESSAGE_BUBBLE, accent, Modifier.size(54.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "No conversations yet",
                        fontFamily = fontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = listInk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap the button below to message a contact or connect your device SMS inbox.",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = listMuted,
                        lineHeight = 19.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredThreads, key = { it.id }) { thread ->
                        val matched = contacts.firstOrNull { it.id == thread.contactId }
                        Surface(
                            onClick = { activeThreadAddress = thread.address },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isCanvasLight) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_thread_${thread.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CallerAvatarView(
                                    repository = repository,
                                    displayName = thread.displayName,
                                    customAvatarFile = matched?.customAvatarFile,
                                    devicePhotoUri = matched?.devicePhotoUri,
                                    shape = CallerAvatarShape.SQUIRCLE,
                                    size = 48.dp,
                                    accentColor = accent,
                                    showRing = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (thread.isPinned) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "Pinned",
                                                tint = readableAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = thread.displayName,
                                            fontFamily = fontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = listInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = thread.lastMessage,
                                        fontFamily = fontFamily,
                                        fontSize = 13.sp,
                                        color = listMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val previewOtp = remember(thread.lastMessage) { OtpExtractor.extractOtp(thread.lastMessage) }
                                    if (previewOtp != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(previewOtp))
                                                Toast.makeText(context, "Copied OTP $previewOtp", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = accent.copy(alpha = 0.16f),
                                            modifier = Modifier.testTag("thread_otp_copy_${thread.id}")
                                        ) {
                                            Text(
                                                text = "Copy OTP $previewOtp",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = readableAccent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = formatMsgTime(thread.lastTimestamp),
                                        fontFamily = fontFamily,
                                        fontSize = 11.sp,
                                        color = listMuted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { onTogglePinThread(thread.address) },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("thread_pin_btn_${thread.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = if (thread.isPinned) "Unpin conversation" else "Pin conversation",
                                                tint = if (thread.isPinned) readableAccent else listMuted.copy(alpha = 0.55f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (!thread.isFromDeviceSms) {
                                            IconButton(
                                                onClick = { onDeleteThread(thread.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete chat", tint = listMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewMessageDialog = true },
            containerColor = accent,
            contentColor = bestContrastInk(accent),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .testTag("messages_new_chat_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "New message")
        }
        } // end inbox Box

        if (isTwoPane) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(listInk.copy(alpha = 0.12f))
            )
            Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                if (openAddress != null) {
                    val normKey = repository.normalizePhoneKey(openAddress)
                    val matchedContact = contacts.firstOrNull {
                        repository.normalizePhoneKey(it.phoneNumber) == normKey && normKey.isNotBlank()
                    }
                    val threadDesign = matchedContact?.customMessageDesignId?.let { customId ->
                        allDesigns.firstOrNull { it.id == customId }
                    } ?: design
                    val threadId = if (normKey.isNotBlank()) "thr_$normKey" else "thr_${openAddress.trim()}"
                    val threadMsgs = messagesByThread[threadId].orEmpty()
                    val threadItem = threads.firstOrNull { it.id == threadId || repository.normalizePhoneKey(it.address) == normKey }
                    val threadScheduled = scheduledMessages.filter {
                        repository.normalizePhoneKey(it.address) == normKey || it.address == openAddress
                    }
                    ChatThreadView(
                        address = openAddress,
                        displayName = matchedContact?.name ?: openAddress,
                        contact = matchedContact,
                        messages = threadMsgs,
                        scheduledForThread = threadScheduled,
                        isPinned = threadItem?.isPinned == true,
                        design = threadDesign,
                        repository = repository,
                        onBack = { activeThreadAddress = null },
                        onCall = { onCallContact(openAddress, matchedContact?.name, matchedContact?.id) },
                        onTogglePin = { onTogglePinThread(openAddress) },
                        onOpenDesigns = { showDesignStudio = true },
                        onSend = { body, tag -> onSendMessage(openAddress, body, tag) },
                        onSchedule = { body, ts -> onScheduleMessage(openAddress, matchedContact?.name ?: openAddress, body, ts) },
                        onCancelScheduled = onCancelScheduledMessage,
                        onSendScheduledNow = onSendScheduledNow,
                        showBackButton = false
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Select a conversation", color = listMuted, fontSize = 15.sp)
                    }
                }
            }
        }
        } // end Row
    }

    if (showNewMessageDialog) {
        NewMessageDialog(
            contacts = contacts,
            onDismiss = { showNewMessageDialog = false },
            onStartChat = { address, firstMessage ->
                showNewMessageDialog = false
                if (firstMessage.isNotBlank()) {
                    onSendMessage(address, firstMessage, null)
                }
                activeThreadAddress = address
            }
        )
    }

    if (showQuickThemeCreator) {
        MessagingThemeCreatorDialog(
            baseDesign = design,
            repository = repository,
            onDismiss = { showQuickThemeCreator = false },
            onSaveTheme = { created ->
                onSaveDesign(created)
                onSelectDesign(created.id)
            }
        )
    }
}

@Composable
private fun RowScopeHeaderTabHelper() = Unit

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderSegmentTab(
    label: String,
    selected: Boolean,
    headerInk: Color,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) headerInk else headerInk.copy(alpha = 0.72f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun ChatThreadView(
    address: String,
    displayName: String,
    contact: ContactRecord?,
    messages: List<ChatMessage>,
    scheduledForThread: List<ScheduledSmsMessage> = emptyList(),
    isPinned: Boolean = false,
    design: MessagingDesign,
    repository: CommunicationRepository,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onTogglePin: () -> Unit = {},
    onOpenDesigns: () -> Unit,
    onSend: (String, String?) -> Unit,
    onSchedule: (String, Long) -> Unit = { _, _ -> },
    onCancelScheduled: (String) -> Unit = {},
    onSendScheduledNow: (String) -> Unit = {},
    showBackButton: Boolean = true
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draftText by remember { mutableStateOf("") }
    var showAttachmentDock by remember { mutableStateOf(design.showCurvedAttachmentDock) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    val fontFamily = design.fontChoice.toFontFamily()
    val incomingBg = Color(design.incomingBubbleHex)
    val incomingInk = Color(design.incomingTextHex)
    val outgoingBg = Color(design.outgoingBubbleHex)
    val outgoingInk = Color(design.outgoingTextHex)
    val headerBg = Color(design.headerColorHex)
    val accent = Color(design.accentColorHex)
    val canvasLight = rememberDesignIsLight(
        repository = repository,
        mode = design.backgroundMode,
        primaryColorHex = design.canvasColorHex,
        imageFile = design.backgroundImageFile,
        dimAlpha = design.backgroundDimAlpha
    )
    val topBarInk = if (canvasLight) Color(0xFF1A2035) else Color.White
    val islandTop = LocalDynamicIslandTopClearance.current
    val semantic = LocalQuietSemanticColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("chat_thread_screen")
    ) {
        DesignBackgroundLayer(
            repository = repository,
            mode = design.backgroundMode,
            primaryColorHex = design.canvasColorHex,
            secondaryColorHex = design.canvasSecondaryHex,
            imageFile = design.backgroundImageFile,
            dimAlpha = design.backgroundDimAlpha
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTop)
                .navigationBarsPadding()
        ) {
            // Thread Top Bar (matches Image 4 right chat screen!)
            Surface(
                color = if (design.headerStyle == MessageHeaderStyle.CLEAN_FLAT) headerBg else Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                val barInk = if (design.headerStyle == MessageHeaderStyle.CLEAN_FLAT) Color(design.headerTextHex) else topBarInk
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_thread_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = barInk)
                        }
                    }
                    CallerAvatarView(
                        repository = repository,
                        displayName = displayName,
                        customAvatarFile = contact?.customAvatarFile,
                        devicePhotoUri = contact?.devicePhotoUri,
                        shape = CallerAvatarShape.SQUIRCLE,
                        size = 40.dp,
                        accentColor = accent,
                        showRing = false
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontFamily = fontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = barInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = contact?.statusNote ?: address,
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            color = barInk.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onTogglePin, modifier = Modifier.testTag("chat_thread_pin_btn")) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = if (isPinned) "Unpin conversation" else "Pin conversation",
                            tint = if (isPinned) accent else barInk.copy(alpha = 0.65f)
                        )
                    }
                    IconButton(onClick = onOpenDesigns) {
                        CommGlyphIcon(CommGlyph.PALETTE, barInk, Modifier.size(20.dp))
                    }
                    IconButton(onClick = onCall, modifier = Modifier.testTag("chat_thread_call_btn")) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call $displayName", tint = barInk)
                    }
                }
            }

            // Scheduled SMS Queue Banner for this conversation
            if (scheduledForThread.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scheduledForThread.forEach { sched ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scheduled_sms_item_${sched.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Scheduled · ${formatMsgTime(sched.scheduledAtMillis)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    Text(
                                        text = sched.body,
                                        fontSize = 12.sp,
                                        color = topBarInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(onClick = { onSendScheduledNow(sched.id) }) {
                                    Text("Send", fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = { onCancelScheduled(sched.id) }) {
                                    Text("Cancel", fontSize = 12.sp, color = topBarInk.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val corner = design.bubbleCornerDp.dp
                    val bubbleShape = when (design.bubbleStyle) {
                        MessageBubbleStyle.ROUNDED_TAIL -> if (msg.isIncoming) {
                            RoundedCornerShape(topStart = 4.dp, topEnd = corner, bottomStart = corner, bottomEnd = corner)
                        } else {
                            RoundedCornerShape(topStart = corner, topEnd = corner, bottomStart = corner, bottomEnd = 4.dp)
                        }
                        MessageBubbleStyle.SOFT_PILL -> RoundedCornerShape(corner.coerceAtLeast(18.dp))
                        MessageBubbleStyle.SHARP_CARD -> RoundedCornerShape(8.dp)
                        MessageBubbleStyle.GLASS_OUTLINE -> RoundedCornerShape(corner)
                    }
                    val bubbleBg = if (msg.isIncoming) incomingBg else outgoingBg
                    val bubbleInk = if (msg.isIncoming) incomingInk else outgoingInk

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isIncoming) Arrangement.Start else Arrangement.End,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (msg.isIncoming && design.showAvatarsInChat) {
                            CallerAvatarView(
                                repository = repository,
                                displayName = displayName,
                                customAvatarFile = contact?.customAvatarFile,
                                devicePhotoUri = contact?.devicePhotoUri,
                                shape = CallerAvatarShape.CIRCLE,
                                size = 28.dp,
                                accentColor = accent,
                                showRing = false
                            )
                            Spacer(Modifier.width(8.dp))
                        }

                        Column(
                            horizontalAlignment = if (msg.isIncoming) Alignment.Start else Alignment.End,
                            modifier = Modifier.widthIn(max = 285.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(bubbleShape)
                                    .background(
                                        if (design.bubbleStyle == MessageBubbleStyle.GLASS_OUTLINE) {
                                            bubbleBg.copy(alpha = 0.55f)
                                        } else bubbleBg
                                    )
                                    .then(
                                        if (design.bubbleStyle == MessageBubbleStyle.GLASS_OUTLINE) {
                                            Modifier.border(1.dp, topBarInk.copy(alpha = 0.24f), bubbleShape)
                                        } else Modifier
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    if (!msg.attachmentTag.isNullOrBlank()) {
                                        Text(
                                            text = msg.attachmentTag,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = bubbleInk.copy(alpha = 0.78f)
                                        )
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = msg.body,
                                        fontFamily = fontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = bubbleInk
                                    )
                                    val otpCode = if (msg.isIncoming) remember(msg.body) { OtpExtractor.extractOtp(msg.body) } else null
                                    if (otpCode != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(otpCode))
                                                Toast.makeText(context, "Copied OTP $otpCode", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = accent,
                                            modifier = Modifier.testTag("msg_otp_copy_${msg.id}")
                                        ) {
                                            Text(
                                                text = "Copy OTP $otpCode",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = bestContrastInk(accent),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (design.showTimestamps) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = formatMsgTime(msg.timestamp),
                                    fontFamily = fontFamily,
                                    fontSize = 10.sp,
                                    color = topBarInk.copy(alpha = 0.52f)
                                )
                            }
                        }
                    }
                }
            }

            // Composer Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(topBarInk.copy(alpha = 0.10f))
                        .clickable { showAttachmentDock = !showAttachmentDock },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (showAttachmentDock) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Quick actions",
                        tint = topBarInk,
                        modifier = Modifier.size(20.dp)
                    )
                }

                TextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Write a message…", fontFamily = fontFamily, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (canvasLight) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.14f),
                        unfocusedContainerColor = if (canvasLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
                        focusedTextColor = topBarInk,
                        unfocusedTextColor = topBarInk,
                        focusedPlaceholderColor = topBarInk.copy(alpha = 0.55f),
                        unfocusedPlaceholderColor = topBarInk.copy(alpha = 0.55f),
                        cursorColor = accent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_composer_input")
                )

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(enabled = draftText.isNotBlank()) {
                            onSend(draftText, null)
                            draftText = ""
                        }
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = bestContrastInk(accent),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Signature Modychat curved bottom quick-tile dock harmonized to theme header
            if (showAttachmentDock) {
                val dockInk = bestContrastInk(headerBg)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(headerBg)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        QuickDockTile(accent, "Hi!", dockInk) {
                            onSend("Hey! Free to talk?", "Quick Reply")
                        }
                        QuickDockTile(MaterialTheme.colorScheme.tertiary, "Schedule", dockInk) {
                            showScheduleDialog = true
                        }
                        QuickDockTile(semantic.info, "Contact", dockInk) {
                            onSend("Contact: $displayName ($address)", "Contact Card")
                        }
                        QuickDockTile(semantic.warning, "Call", dockInk) {
                            onCall()
                        }
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        ScheduleSmsDialog(
            recipientName = displayName,
            draftMessage = draftText,
            onSchedule = { body, ts ->
                onSchedule(body, ts)
                draftText = ""
                Toast.makeText(context, "SMS scheduled for ${formatMsgTime(ts)}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showScheduleDialog = false }
        )
    }
}

@Composable
private fun QuickDockTile(
    color: Color,
    label: String,
    labelColor: Color,
    onClick: () -> Unit
) {
    val iconInk = bestContrastInk(color)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            when (label) {
                "Call" -> Icon(Icons.Rounded.Call, contentDescription = label, tint = iconInk, modifier = Modifier.size(20.dp))
                "Contact" -> Icon(Icons.Rounded.Person, contentDescription = label, tint = iconInk, modifier = Modifier.size(20.dp))
                "On way" -> Icon(Icons.Rounded.Place, contentDescription = label, tint = iconInk, modifier = Modifier.size(20.dp))
                else -> CommGlyphIcon(CommGlyph.MESSAGE_BUBBLE, iconInk, Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = labelColor.copy(alpha = 0.88f), fontSize = 11.sp)
    }
}

@Composable
private fun NewMessageDialog(
    contacts: List<ContactRecord>,
    onDismiss: () -> Unit,
    onStartChat: (address: String, firstMessage: String) -> Unit
) {
    var recipient by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_msg_recipient_input")
                )
                if (contacts.isNotEmpty()) {
                    Text("Or pick a contact:", style = MaterialTheme.typography.labelMedium)
                    LazyColumn(modifier = Modifier.height(120.dp)) {
                        items(contacts.take(15), key = { it.id }) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { recipient = c.phoneNumber }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(c.name, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("new_msg_body_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (recipient.isNotBlank()) onStartChat(recipient.trim(), message.trim()) },
                enabled = recipient.isNotBlank(),
                modifier = Modifier.testTag("new_msg_start_button")
            ) {
                Text("Open Chat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatMsgTime(millis: Long): String {
    return try {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
    } catch (_: Throwable) {
        ""
    }
}
