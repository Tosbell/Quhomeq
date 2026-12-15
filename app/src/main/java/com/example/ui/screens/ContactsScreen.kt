package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.Share
import androidx.compose.foundation.verticalScroll
import com.example.data.CommunicationRepository
import com.example.model.CallerAvatarShape
import com.example.model.ContactDisplayDesign
import com.example.model.ContactRecord
import com.example.model.ContactsDesignStyle
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.ContactQrShareDialog
import com.example.ui.components.CurvedWaveBackdrop
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.ensureReadableAccent
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    contacts: List<ContactRecord>,
    style: ContactsDesignStyle,
    phoneDesigns: List<PhoneCallDesign>,
    repository: CommunicationRepository,
    hasContactsPermission: Boolean,
    onBack: () -> Unit,
    onSelectStyle: (ContactsDesignStyle) -> Unit,
    onCallContact: (ContactRecord) -> Unit,
    onPreviewIncomingCall: (ContactRecord) -> Unit,
    onMessageContact: (ContactRecord) -> Unit,
    onSaveContact: (
        existingId: String?,
        name: String,
        phone: String,
        email: String,
        statusNote: String,
        isFavorite: Boolean
    ) -> Unit,
    onToggleFavorite: (ContactRecord) -> Unit,
    onPickContactAvatar: (ContactRecord) -> Unit,
    onPickContactCallBackground: (ContactRecord) -> Unit,
    onSetContactCallDesign: (ContactRecord, String?) -> Unit,
    onDeleteContact: (ContactRecord) -> Unit,
    onRequestContactsPermission: () -> Unit,
    activeContactDesign: ContactDisplayDesign = DefaultContactDisplayDesigns.presets().firstOrNull { it.layoutStyle == style }
        ?: DefaultContactDisplayDesigns.presets().first(),
    allContactDesigns: List<ContactDisplayDesign> = DefaultContactDisplayDesigns.presets(),
    messagingDesigns: List<MessagingDesign> = DefaultMessagingDesigns.presets(),
    onSelectContactDesign: (String) -> Unit = {},
    onSaveContactDesign: (ContactDisplayDesign) -> Unit = {},
    onCreateContactDesign: (ContactDisplayDesign?) -> ContactDisplayDesign = { activeContactDesign },
    onDeleteContactDesign: (String) -> Unit = {},
    onRestoreDefaultContactDesigns: () -> Unit = {},
    onSetContactMessageDesign: (ContactRecord, String?) -> Unit = { _, _ -> },
    onSetContactDisplayDesign: (ContactRecord, String?) -> Unit = { _, _ -> }
) {
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedPillContactId by remember { mutableStateOf<String?>(null) }
    var featuredContactId by remember(contacts) { mutableStateOf(contacts.firstOrNull { it.isFavorite }?.id ?: contacts.firstOrNull()?.id) }
    var detailContactId by remember { mutableStateOf<String?>(null) }
    var qrShareContact by remember { mutableStateOf<ContactRecord?>(null) }
    var showCreateContactDialog by remember { mutableStateOf(false) }
    var showStylePicker by remember { mutableStateOf(false) }
    var showContactDesignStudio by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val effectiveLayout = activeContactDesign.layoutStyle
    val semantic = LocalQuietSemanticColors.current
    val islandTop = LocalDynamicIslandTopClearance.current
    val bgColor = Color(activeContactDesign.backgroundColorHex)
    val cardColor = Color(activeContactDesign.cardColorHex)
    val inkColor = Color(activeContactDesign.primaryTextHex)
    val mutedInk = Color(activeContactDesign.secondaryTextHex)
    val accentCyan = semantic.info
    val accentMint = Color(activeContactDesign.accentColorHex)
    val accentSky = Color(activeContactDesign.actionPillColorHex)
    val readableSyncAccent = ensureReadableAccent(accentSky, bgColor)
    val fontFamily = activeContactDesign.fontChoice.toFontFamily()

    val filtered = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter {
            it.name.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q) ||
                it.statusNote.lowercase().contains(q)
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { c ->
            val first = c.name.trim().firstOrNull()?.uppercaseChar() ?: '#'
            if (first in 'A'..'Z') first.toString() else "#"
        }.toSortedMap()
    }

    val featuredContacts = remember(contacts) {
        val favs = contacts.filter { it.isFavorite }
        if (favs.isNotEmpty()) favs else contacts.take(8)
    }
    val activeFeatured = remember(featuredContactId, featuredContacts) {
        featuredContacts.firstOrNull { it.id == featuredContactId } ?: featuredContacts.firstOrNull()
    }

    val detailContact = remember(detailContactId, contacts) {
        detailContactId?.let { id -> contacts.firstOrNull { it.id == id } }
    }

    BackHandler {
        when {
            showContactDesignStudio -> showContactDesignStudio = false
            detailContact != null -> detailContactId = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    if (showContactDesignStudio) {
        ContactDesignStudioScreen(
            designs = allContactDesigns,
            activeDesignId = activeContactDesign.id,
            onSelectDesign = { id ->
                onSelectContactDesign(id)
                allContactDesigns.firstOrNull { it.id == id }?.let { onSelectStyle(it.layoutStyle) }
            },
            onSaveDesign = onSaveContactDesign,
            onCreateDesign = onCreateContactDesign,
            onDeleteDesign = onDeleteContactDesign,
            onRestoreDefaults = onRestoreDefaultContactDesigns,
            onBack = { showContactDesignStudio = false }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("contacts_screen")
    ) {
        val isTwoPane = maxWidth >= 680.dp
        val sideSelectedContact = detailContact ?: if (isTwoPane) filtered.firstOrNull() else null

        Row(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(if (isTwoPane) 0.50f else 1f).fillMaxHeight()) {
            // Header
            Box(modifier = Modifier.fillMaxWidth()) {
                if (effectiveLayout == ContactsDesignStyle.MODYCHAT_WAVE) {
                    CurvedWaveBackdrop(
                        headerColor = Color(activeContactDesign.headerColorHex),
                        sheetColor = bgColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp + islandTop)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(activeContactDesign.headerColorHex))
                    )
                }
                val topInk = Color(activeContactDesign.headerTextHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = islandTop)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("contacts_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home", tint = topInk)
                    }
                    IconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Search contacts", tint = topInk)
                    }
                    Text(
                        text = "C O N T A C T S",
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = topInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showStylePicker = !showStylePicker }, modifier = Modifier.testTag("contacts_style_button")) {
                        CommGlyphIcon(CommGlyph.PALETTE, topInk, Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showCreateContactDialog = true }, modifier = Modifier.testTag("contacts_add_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Contact", tint = topInk)
                    }
                }
            }

            AnimatedVisibility(visible = showStylePicker) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = cardColor,
                    labelColor = inkColor,
                    selectedContainerColor = accentSky,
                    selectedLabelColor = bestContrastInk(accentSky)
                )
                val chipBorder = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = inkColor.copy(alpha = 0.22f),
                    selectedBorderColor = accentSky
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { showContactDesignStudio = true },
                        label = { Text("Manage Designs ✎") },
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier.testTag("contacts_open_design_studio_btn")
                    )
                    allContactDesigns.forEach { designOption ->
                        val isSel = activeContactDesign.id == designOption.id
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                onSelectContactDesign(designOption.id)
                                onSelectStyle(designOption.layoutStyle)
                            },
                            label = { Text(designOption.name) },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = inkColor.copy(alpha = 0.22f),
                                selectedBorderColor = accentSky
                            )
                        )
                    }
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name or number…", color = mutedInk) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = inkColor,
                        unfocusedTextColor = inkColor,
                        focusedBorderColor = readableSyncAccent,
                        unfocusedBorderColor = inkColor.copy(alpha = 0.22f),
                        focusedContainerColor = cardColor,
                        unfocusedContainerColor = cardColor,
                        cursorColor = readableSyncAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (!hasContactsPermission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentSky.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sync Device Contacts", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = inkColor)
                            Text("Import your phonebook or add custom contacts below.", fontSize = 11.sp, color = mutedInk)
                        }
                        TextButton(onClick = onRequestContactsPermission, modifier = Modifier.testTag("contacts_grant_perm_btn")) {
                            Text("Sync", color = readableSyncAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Signature Featured Contact Spotlight Carousel (controlled by activeContactDesign)
            if (activeContactDesign.showFavoriteCarousel && activeFeatured != null && !searchOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activeFeatured.name,
                        fontFamily = fontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor
                    )
                    if (activeContactDesign.showStatusSubtitle) {
                        Text(
                            text = activeFeatured.statusNote,
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            color = mutedInk
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(featuredContacts, key = { "feat_${it.id}" }) { item ->
                            val selected = item.id == activeFeatured.id
                            CallerAvatarView(
                                repository = repository,
                                displayName = item.name,
                                customAvatarFile = item.customAvatarFile,
                                devicePhotoUri = item.devicePhotoUri,
                                shape = activeContactDesign.avatarShape,
                                size = if (selected) 96.dp else 56.dp,
                                accentColor = if (selected) accentSky else Color(0xFFCBD5E1),
                                showRing = selected,
                                modifier = Modifier.clickable {
                                    if (selected) detailContactId = item.id
                                    else featuredContactId = item.id
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    // 3 Pastel Quick-Action Circles (Video cyan, Call mint green, Message sky blue — Image 3!)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PastelActionCircle(accentCyan, "Details") { detailContactId = activeFeatured.id }
                        PastelActionCircle(accentMint, "Call") { onCallContact(activeFeatured) }
                        PastelActionCircle(accentSky, "Message") { onMessageContact(activeFeatured) }
                    }
                }
            }

            // Main Alphabetical Contact Directory + Right-side A-Z Jump Rail (Image 3 right screen!)
            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("No contacts yet", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = inkColor)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap + to add a contact with custom caller photo & incoming call background, or sync your device contacts.",
                        fontSize = 13.sp,
                        color = mutedInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { showCreateContactDialog = true }) {
                        Text("Add First Contact")
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val flatHeaderIndices = remember(grouped) {
                        val map = mutableMapOf<String, Int>()
                        var idx = 0
                        grouped.forEach { (letter, list) ->
                            map[letter] = idx
                            idx += 1 + list.size
                        }
                        map
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 24.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        grouped.forEach { (letter, itemsInGroup) ->
                            item(key = "hdr_$letter") {
                                Text(
                                    text = letter,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor.copy(alpha = 0.72f),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 6.dp)
                                )
                            }
                            items(itemsInGroup, key = { it.id }) { contact ->
                                val contactCustomDisplay = contact.customContactDisplayDesignId?.let { id ->
                                    allContactDesigns.firstOrNull { it.id == id }
                                }
                                val rowCardBg = Color(contactCustomDisplay?.cardColorHex ?: activeContactDesign.cardColorHex)
                                val rowInk = Color(contactCustomDisplay?.primaryTextHex ?: activeContactDesign.primaryTextHex)
                                val rowMuted = Color(contactCustomDisplay?.secondaryTextHex ?: activeContactDesign.secondaryTextHex)
                                val rowPillColor = Color(contactCustomDisplay?.actionPillColorHex ?: activeContactDesign.actionPillColorHex)
                                val rowAvatarShape = contactCustomDisplay?.avatarShape ?: activeContactDesign.avatarShape
                                val isPillOpen = expandedPillContactId == contact.id
                                if (isPillOpen && effectiveLayout == ContactsDesignStyle.AIRY_CAROUSEL) {
                                    // Signature Inline Quick-Action Pill styled by ContactDisplayDesign
                                    val pillInk = bestContrastInk(rowPillColor)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(rowPillColor)
                                            .clickable { detailContactId = contact.id }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("contact_action_pill_${contact.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CallerAvatarView(
                                            repository = repository,
                                            displayName = contact.name,
                                            customAvatarFile = contact.customAvatarFile,
                                            devicePhotoUri = contact.devicePhotoUri,
                                            shape = rowAvatarShape,
                                            size = 46.dp,
                                            accentColor = pillInk,
                                            showRing = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(pillInk.copy(alpha = 0.22f))
                                                .clickable { onPreviewIncomingCall(contact) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CommGlyphIcon(CommGlyph.VIDEO, pillInk, Modifier.size(20.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(pillInk.copy(alpha = 0.22f))
                                                .clickable { onCallContact(contact) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = pillInk, modifier = Modifier.size(20.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(pillInk.copy(alpha = 0.22f))
                                                .clickable { onMessageContact(contact) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CommGlyphIcon(CommGlyph.MESSAGE_BUBBLE, pillInk, Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { detailContactId = contact.id }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Customize contact", tint = pillInk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = {
                                            if (effectiveLayout == ContactsDesignStyle.AIRY_CAROUSEL) {
                                                expandedPillContactId = if (isPillOpen) null else contact.id
                                            } else {
                                                detailContactId = contact.id
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = rowCardBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("contact_row_${contact.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box {
                                                CallerAvatarView(
                                                    repository = repository,
                                                    displayName = contact.name,
                                                    customAvatarFile = contact.customAvatarFile,
                                                    devicePhotoUri = contact.devicePhotoUri,
                                                    shape = rowAvatarShape,
                                                    size = 46.dp,
                                                    accentColor = rowPillColor,
                                                    showRing = false
                                                )
                                                if (contact.isFavorite) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(11.dp)
                                                            .align(Alignment.TopStart)
                                                            .clip(CircleShape)
                                                            .background(accentMint)
                                                            .border(1.5.dp, bgColor, CircleShape)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = contact.name,
                                                    fontFamily = fontFamily,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = rowInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (activeContactDesign.showStatusSubtitle) {
                                                    Text(
                                                        text = contact.statusNote.ifBlank { contact.phoneNumber },
                                                        fontFamily = fontFamily,
                                                        fontSize = 12.sp,
                                                        color = rowMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { detailContactId = contact.id },
                                                modifier = Modifier.testTag("contact_edit_btn_${contact.id}")
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Profile & Themes", tint = rowMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right-side A-Z Alphabet Rail (controlled by activeContactDesign)
                    if (activeContactDesign.showAlphabetRail) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .navigationBarsPadding()
                                .padding(end = 6.dp, top = 8.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            grouped.keys.forEach { letter ->
                                Text(
                                    text = letter,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedInk,
                                    modifier = Modifier
                                        .clickable {
                                            val target = flatHeaderIndices[letter] ?: return@clickable
                                            scope.launch { listState.animateScrollToItem(target) }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        } // end left Column

        if (isTwoPane) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(inkColor.copy(alpha = 0.12f))
            )
            Box(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .padding(top = islandTop, start = 20.dp, end = 20.dp, bottom = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (sideSelectedContact != null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contacts_tablet_detail_pane")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CallerAvatarView(
                                repository = repository,
                                displayName = sideSelectedContact.name,
                                customAvatarFile = sideSelectedContact.customAvatarFile,
                                devicePhotoUri = sideSelectedContact.devicePhotoUri,
                                shape = activeContactDesign.avatarShape,
                                size = 96.dp,
                                accentColor = accentSky,
                                showRing = true
                            )
                            Text(
                                text = sideSelectedContact.name,
                                fontFamily = fontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkColor
                            )
                            Text(
                                text = sideSelectedContact.phoneNumber,
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = mutedInk
                            )
                            if (sideSelectedContact.email.isNotBlank()) {
                                Text(
                                    text = sideSelectedContact.email,
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    color = mutedInk
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onCallContact(sideSelectedContact) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Call") }
                                OutlinedButton(
                                    onClick = { onMessageContact(sideSelectedContact) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Message") }
                            }
                            OutlinedButton(
                                onClick = { qrShareContact = sideSelectedContact },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contact_tablet_qr_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share QR & vCard")
                            }
                            TextButton(onClick = { detailContactId = sideSelectedContact.id }) {
                                Text("Customize Contact Theme & Photo")
                            }
                        }
                    }
                } else {
                    Text("Select a contact", color = mutedInk, fontSize = 15.sp)
                }
            }
        }
        } // end Row
    }

    if (showCreateContactDialog) {
        ContactEditDialog(
            initial = null,
            onDismiss = { showCreateContactDialog = false },
            onSave = { name, phone, email, status, fav ->
                showCreateContactDialog = false
                onSaveContact(null, name, phone, email, status, fav)
            }
        )
    }

    detailContact?.let { selected ->
        ContactDetailCustomizerDialog(
            contact = selected,
            phoneDesigns = phoneDesigns,
            messagingDesigns = messagingDesigns,
            contactDisplayDesigns = allContactDesigns,
            repository = repository,
            onDismiss = { detailContactId = null },
            onCall = {
                detailContactId = null
                onCallContact(selected)
            },
            onMessage = {
                detailContactId = null
                onMessageContact(selected)
            },
            onPreviewIncoming = {
                detailContactId = null
                onPreviewIncomingCall(selected)
            },
            onToggleFavorite = { onToggleFavorite(selected) },
            onPickAvatar = { onPickContactAvatar(selected) },
            onPickCallBackground = { onPickContactCallBackground(selected) },
            onSelectCallDesign = { designId -> onSetContactCallDesign(selected, designId) },
            onSelectMessageDesign = { designId -> onSetContactMessageDesign(selected, designId) },
            onSelectContactDisplayDesign = { designId -> onSetContactDisplayDesign(selected, designId) },
            onSaveBasicInfo = { name, phone, email, status, fav ->
                onSaveContact(selected.id, name, phone, email, status, fav)
            },
            onDelete = {
                detailContactId = null
                onDeleteContact(selected)
            },
            onShareQr = {
                detailContactId = null
                qrShareContact = selected
            }
        )
    }

    qrShareContact?.let { target ->
        ContactQrShareDialog(
            contact = target,
            accentColor = accentSky,
            onDismiss = { qrShareContact = null }
        )
    }
}

@Composable
private fun PastelActionCircle(
    bgColor: Color,
    kind: String,
    onClick: () -> Unit
) {
    val iconInk = bestContrastInk(bgColor)
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            "Call" -> Icon(Icons.Rounded.Call, contentDescription = kind, tint = iconInk, modifier = Modifier.size(24.dp))
            "Message" -> CommGlyphIcon(CommGlyph.MESSAGE_BUBBLE, iconInk, Modifier.size(24.dp))
            else -> CommGlyphIcon(CommGlyph.VIDEO, iconInk, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ContactEditDialog(
    initial: ContactRecord?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String, status: String, isFav: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phoneNumber.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var status by remember { mutableStateOf(initial?.statusNote ?: "Available") }
    var isFav by remember { mutableStateOf(initial?.isFavorite ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Contact" else "Edit Contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = { Text("Status Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Favorite Contact")
                    Switch(checked = isFav, onCheckedChange = { isFav = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, phone, email, status, isFav) },
                enabled = phone.isNotBlank(),
                modifier = Modifier.testTag("contact_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ContactDetailCustomizerDialog(
    contact: ContactRecord,
    phoneDesigns: List<PhoneCallDesign>,
    messagingDesigns: List<MessagingDesign>,
    contactDisplayDesigns: List<ContactDisplayDesign>,
    repository: CommunicationRepository,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onPreviewIncoming: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPickAvatar: () -> Unit,
    onPickCallBackground: () -> Unit,
    onSelectCallDesign: (String?) -> Unit,
    onSelectMessageDesign: (String?) -> Unit,
    onSelectContactDisplayDesign: (String?) -> Unit,
    onSaveBasicInfo: (name: String, phone: String, email: String, status: String, isFav: Boolean) -> Unit,
    onDelete: () -> Unit,
    onShareQr: () -> Unit = {}
) {
    var showEditFields by remember { mutableStateOf(false) }

    if (showEditFields) {
        ContactEditDialog(
            initial = contact,
            onDismiss = { showEditFields = false },
            onSave = { n, p, e, s, f ->
                showEditFields = false
                onSaveBasicInfo(n, p, e, s, f)
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CallerAvatarView(
                    repository = repository,
                    displayName = contact.name,
                    customAvatarFile = contact.customAvatarFile,
                    devicePhotoUri = contact.devicePhotoUri,
                    shape = CallerAvatarShape.CIRCLE,
                    size = 52.dp,
                    accentColor = MaterialTheme.colorScheme.primary,
                    showRing = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(contact.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Favorite",
                        tint = if (contact.isFavorite) LocalQuietSemanticColors.current.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onCall, modifier = Modifier.weight(1f)) { Text("Call") }
                    OutlinedButton(onClick = onMessage, modifier = Modifier.weight(1f)) { Text("Message") }
                }

                OutlinedButton(
                    onClick = onShareQr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_share_qr_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share QR Card & vCard")
                }

                Text("Incoming Call Media", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onPickAvatar,
                        modifier = Modifier.weight(1f).testTag("contact_pick_avatar_btn")
                    ) {
                        Text("Profile Pic", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onPickCallBackground,
                        modifier = Modifier.weight(1f).testTag("contact_pick_bg_btn")
                    ) {
                        Text("Call Backdrop", fontSize = 12.sp)
                    }
                }

                Text("Call Screen Theme", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = contact.customCallDesignId == null,
                        onClick = { onSelectCallDesign(null) },
                        label = { Text("Default") }
                    )
                    phoneDesigns.forEach { d ->
                        FilterChip(
                            selected = contact.customCallDesignId == d.id,
                            onClick = { onSelectCallDesign(d.id) },
                            label = { Text(d.name) },
                            modifier = Modifier.testTag("contact_call_theme_${d.id}")
                        )
                    }
                }

                Text("Messaging Theme", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = contact.customMessageDesignId == null,
                        onClick = { onSelectMessageDesign(null) },
                        label = { Text("Default") }
                    )
                    messagingDesigns.forEach { d ->
                        FilterChip(
                            selected = contact.customMessageDesignId == d.id,
                            onClick = { onSelectMessageDesign(d.id) },
                            label = { Text(d.name) },
                            modifier = Modifier.testTag("contact_msg_theme_${d.id}")
                        )
                    }
                }

                Text("Contact Card Design", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = contact.customContactDisplayDesignId == null,
                        onClick = { onSelectContactDisplayDesign(null) },
                        label = { Text("Default") }
                    )
                    contactDisplayDesigns.forEach { d ->
                        FilterChip(
                            selected = contact.customContactDisplayDesignId == d.id,
                            onClick = { onSelectContactDisplayDesign(d.id) },
                            label = { Text(d.name) },
                            modifier = Modifier.testTag("contact_display_theme_${d.id}")
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPreviewIncoming,
                    modifier = Modifier.fillMaxWidth().testTag("contact_preview_incoming_btn")
                ) {
                    Text("Preview Incoming Call from ${contact.name}")
                }

                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showEditFields = true }) { Text("Edit Info") }
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
