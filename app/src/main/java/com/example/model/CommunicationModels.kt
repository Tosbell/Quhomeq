package com.example.model

import androidx.compose.runtime.Immutable

object BuiltInSuiteApps {
    const val PHONE_PACKAGE = "com.quhome.suite.phone"
    const val MESSAGES_PACKAGE = "com.quhome.suite.messages"
    const val CONTACTS_PACKAGE = "com.quhome.suite.contacts"

    fun isBuiltInSuitePackage(packageName: String): Boolean {
        return packageName == PHONE_PACKAGE ||
            packageName == MESSAGES_PACKAGE ||
            packageName == CONTACTS_PACKAGE
    }

    fun destinationForPackage(packageName: String): LauncherDestination? = when (packageName) {
        PHONE_PACKAGE -> LauncherDestination.PHONE
        MESSAGES_PACKAGE -> LauncherDestination.MESSAGES
        CONTACTS_PACKAGE -> LauncherDestination.CONTACTS
        else -> null
    }

    fun matchSystemCommDestination(packageName: String, label: String): LauncherDestination? {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase().trim()
        return when {
            pkg == PHONE_PACKAGE ||
                pkg.contains("dialer") ||
                pkg.contains("incallui") ||
                pkg.endsWith(".phone") ||
                lbl == "phone" -> LauncherDestination.PHONE
            pkg == MESSAGES_PACKAGE ||
                pkg.contains("messaging") ||
                pkg.contains("apps.messaging") ||
                pkg.endsWith(".mms") ||
                pkg.endsWith(".sms") ||
                lbl == "messages" ||
                lbl == "messaging" -> LauncherDestination.MESSAGES
            pkg == CONTACTS_PACKAGE ||
                pkg.contains("contacts") ||
                lbl == "contacts" -> LauncherDestination.CONTACTS
            else -> null
        }
    }

    fun builtInInstalledApps(): List<InstalledApp> = listOf(
        InstalledApp(
            packageName = PHONE_PACKAGE,
            activityName = "com.quhome.suite.PhoneActivity",
            label = "Phone",
            category = AppCategory.SOCIAL
        ),
        InstalledApp(
            packageName = MESSAGES_PACKAGE,
            activityName = "com.quhome.suite.MessagesActivity",
            label = "Messages",
            category = AppCategory.SOCIAL
        ),
        InstalledApp(
            packageName = CONTACTS_PACKAGE,
            activityName = "com.quhome.suite.ContactsActivity",
            label = "Contacts",
            category = AppCategory.SOCIAL
        )
    )
}

enum class KeypadStyle(val label: String) {
    NEUMORPHIC_3D("3D Paper"),
    CIRCULAR_FLAT("Obsidian Round"),
    GLASS_SQUIRCLE("Glass Squircle"),
    OUTLINED_RING("Minimal Ring"),
    PILL_MATRIX("Soft Pill")
}

enum class IncomingCallLayout(val label: String) {
    CLASSIC_GRID("Classic 2×3 Grid"),
    POSTER_FULLBLEED("Full-Bleed Poster"),
    FLOATING_GLASS_CARD("Glass Card"),
    MINIMAL_SPLIT("Editorial Split")
}

enum class AnswerControlStyle(val label: String) {
    DUAL_BUTTONS("Accept / Decline"),
    SLIDE_TO_ANSWER("Slide to Answer")
}

enum class DesignBackgroundMode(val label: String) {
    SOLID("Solid"),
    GRADIENT("Gradient"),
    CUSTOM_PHOTO("Photo")
}

enum class CallerAvatarShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_CARD("Portrait Card")
}

@Immutable
data class PhoneCallDesign(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val keypadStyle: KeypadStyle = KeypadStyle.CIRCULAR_FLAT,
    val callLayout: IncomingCallLayout = IncomingCallLayout.CLASSIC_GRID,
    val answerControlStyle: AnswerControlStyle = AnswerControlStyle.DUAL_BUTTONS,
    val backgroundMode: DesignBackgroundMode = DesignBackgroundMode.SOLID,
    val backgroundColorHex: Long = 0xFF141517,
    val backgroundSecondaryHex: Long = 0xFF23262E,
    val backgroundImageFile: String? = null,
    val backgroundDimAlpha: Float = 0.38f,
    val surfaceColorHex: Long = 0xFF525458,
    val onSurfaceColorHex: Long = 0xFFF8FAFC,
    val primaryAccentHex: Long = 0xFF22C55E,
    val declineAccentHex: Long = 0xFFEF4444,
    val avatarShape: CallerAvatarShape = CallerAvatarShape.CIRCLE,
    val showAvatarRing: Boolean = true,
    val defaultCallerAvatarFile: String? = null,
    val fontChoice: FontChoice = FontChoice.PLUS_JAKARTA_SANS
)

enum class MessageHeaderStyle(val label: String) {
    CURVED_WAVE("Curved Wave"),
    CLEAN_FLAT("Clean Flat"),
    FLOATING_PILL("Floating Card"),
    MINIMAL_LINE("Minimal Editorial")
}

enum class MessageBubbleStyle(val label: String) {
    ROUNDED_TAIL("Rounded Tail"),
    SOFT_PILL("Soft Pill"),
    SHARP_CARD("Editorial Card"),
    GLASS_OUTLINE("Frosted Glass")
}

@Immutable
data class MessagingDesign(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val headerStyle: MessageHeaderStyle = MessageHeaderStyle.CURVED_WAVE,
    val bubbleStyle: MessageBubbleStyle = MessageBubbleStyle.ROUNDED_TAIL,
    val bubbleCornerDp: Int = 18,
    val backgroundMode: DesignBackgroundMode = DesignBackgroundMode.SOLID,
    val headerColorHex: Long = 0xFF191E3A,
    val headerTextHex: Long = 0xFFFFFFFF,
    val canvasColorHex: Long = 0xFFF4F6FB,
    val canvasSecondaryHex: Long = 0xFFE5EBF7,
    val backgroundImageFile: String? = null,
    val backgroundDimAlpha: Float = 0.28f,
    val incomingBubbleHex: Long = 0xFFE8EEF9,
    val incomingTextHex: Long = 0xFF1D243B,
    val outgoingBubbleHex: Long = 0xFFF44D5A,
    val outgoingTextHex: Long = 0xFFFFFFFF,
    val accentColorHex: Long = 0xFFF44D5A,
    val fontChoice: FontChoice = FontChoice.PLUS_JAKARTA_SANS,
    val showAvatarsInChat: Boolean = true,
    val showTimestamps: Boolean = true,
    val showCurvedAttachmentDock: Boolean = true
)

enum class ContactsDesignStyle(val label: String, val subtitle: String) {
    AIRY_CAROUSEL("Airy Carousel", "Featured avatar carousel, pastel actions & inline pill"),
    MODYCHAT_WAVE("Curved Navy", "Deep navy wave header with rounded white sheet"),
    OBSIDIAN_DARK("Obsidian Dark", "Matte charcoal cards matching the dark dialer"),
    EDITORIAL_INDEX("Editorial Ink", "Clean monochrome typographic A–Z directory")
}

@Immutable
data class ContactDisplayDesign(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val layoutStyle: ContactsDesignStyle = ContactsDesignStyle.AIRY_CAROUSEL,
    val headerColorHex: Long = 0xFFF5F6F8,
    val headerTextHex: Long = 0xFF1E2433,
    val backgroundColorHex: Long = 0xFFF5F6F8,
    val cardColorHex: Long = 0xFFFFFFFF,
    val primaryTextHex: Long = 0xFF1E2433,
    val secondaryTextHex: Long = 0xFF64748B,
    val accentColorHex: Long = 0xFF53E38B,
    val actionPillColorHex: Long = 0xFF55BEFA,
    val avatarShape: CallerAvatarShape = CallerAvatarShape.CIRCLE,
    val showFavoriteCarousel: Boolean = true,
    val showAlphabetRail: Boolean = true,
    val showStatusSubtitle: Boolean = true,
    val fontChoice: FontChoice = FontChoice.PLUS_JAKARTA_SANS
)

@Immutable
data class ContactRecord(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val email: String = "",
    val statusNote: String = "Available",
    val isFavorite: Boolean = false,
    val isFromDevice: Boolean = false,
    val devicePhotoUri: String? = null,
    val customAvatarFile: String? = null,
    val customCallBackgroundFile: String? = null,
    val customCallDesignId: String? = null,
    val customMessageDesignId: String? = null,
    val customContactDisplayDesignId: String? = null,
    val lastInteractionTime: Long = 0L
)

enum class CallLogType(val label: String) {
    INCOMING("Incoming"),
    OUTGOING("Outgoing"),
    MISSED("Missed")
}

@Immutable
data class CallLogEntry(
    val id: String,
    val contactId: String? = null,
    val name: String,
    val phoneNumber: String,
    val type: CallLogType,
    val timestamp: Long,
    val durationSeconds: Int = 0,
    val isFromDevice: Boolean = false,
    val appliedDesignId: String? = null,
    val simSlot: Int? = null
)

@Immutable
data class ChatMessage(
    val id: String,
    val threadId: String,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isFromDeviceSms: Boolean = false,
    val attachmentTag: String? = null
)

@Immutable
data class MessageThread(
    val id: String,
    val address: String,
    val displayName: String,
    val contactId: String? = null,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isFromDeviceSms: Boolean = false
)

enum class ActiveCallPhase(val label: String) {
    RINGING_INCOMING("Incoming call…"),
    DIALING("Calling…"),
    ACTIVE("Connected"),
    HOLDING("On hold"),
    ENDED("Call ended")
}

@Immutable
data class ActiveCallState(
    val callId: String,
    val displayName: String,
    val phoneNumber: String,
    val contactId: String? = null,
    val phase: ActiveCallPhase = ActiveCallPhase.DIALING,
    val connectedAtMillis: Long? = null,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val isRecording: Boolean = false,
    val isKeypadOpen: Boolean = false,
    val dtmfDigits: String = "",
    val isLiveTelecomCall: Boolean = false,
    val overrideBackgroundFile: String? = null,
    val overrideAvatarFile: String? = null,
    val overrideDesignId: String? = null
)

@Immutable
data class ScheduledSmsMessage(
    val id: String,
    val address: String,
    val displayName: String,
    val body: String,
    val scheduledAtMillis: Long,
    val simSlot: Int? = null
)

@Immutable
data class PostCallSummary(
    val displayName: String,
    val phoneNumber: String,
    val contactId: String?,
    val durationSeconds: Int,
    val endedAtMillis: Long,
    val isUnsavedContact: Boolean
)

@Immutable
data class CommunicationSuiteState(
    val activePhoneDesignId: String = DefaultPhoneDesigns.PAPER_3D_ID,
    val phoneDesigns: List<PhoneCallDesign> = DefaultPhoneDesigns.presets(),
    val activeMessagingDesignId: String = DefaultMessagingDesigns.MODYCHAT_ID,
    val messagingDesigns: List<MessagingDesign> = DefaultMessagingDesigns.presets(),
    val contactsDesignStyle: ContactsDesignStyle = ContactsDesignStyle.AIRY_CAROUSEL,
    val activeContactDesignId: String = DefaultContactDisplayDesigns.AIRY_CAROUSEL_ID,
    val contactDisplayDesigns: List<ContactDisplayDesign> = DefaultContactDisplayDesigns.presets(),
    val interceptSystemPhoneIcons: Boolean = true,
    val blockedNumbers: Set<String> = emptySet(),
    val silenceUnknownCallers: Boolean = false,
    val quickDeclineMessages: List<String> = listOf(
        "I'm in a meeting, I'll call you back.",
        "Can't talk right now — please text me.",
        "On my way! I'll call you in a few minutes."
    ),
    val speedDialMap: Map<Int, String> = emptyMap(),
    val selectedSimSlot: Int? = null,
    val pinnedThreadAddresses: Set<String> = emptySet(),
    val scheduledMessages: List<ScheduledSmsMessage> = emptyList()
)

object DefaultPhoneDesigns {
    const val PAPER_3D_ID = "phone_paper_3d"
    const val OBSIDIAN_ID = "phone_obsidian_dark"
    const val MIDNIGHT_CORAL_ID = "phone_midnight_coral"
    const val AURORA_GLASS_ID = "phone_aurora_glass"
    const val EDITORIAL_INK_ID = "phone_editorial_ink"

    fun presets(): List<PhoneCallDesign> = listOf(
        PhoneCallDesign(
            id = PAPER_3D_ID,
            name = "3D White Paper",
            isBuiltIn = true,
            keypadStyle = KeypadStyle.NEUMORPHIC_3D,
            callLayout = IncomingCallLayout.FLOATING_GLASS_CARD,
            answerControlStyle = AnswerControlStyle.DUAL_BUTTONS,
            backgroundMode = DesignBackgroundMode.GRADIENT,
            backgroundColorHex = 0xFFECEFF4,
            backgroundSecondaryHex = 0xFFDCE3EC,
            surfaceColorHex = 0xFFFDFEFF,
            onSurfaceColorHex = 0xFF475569,
            primaryAccentHex = 0xFF10B981,
            declineAccentHex = 0xFFEF4444,
            avatarShape = CallerAvatarShape.CIRCLE,
            showAvatarRing = true,
            fontChoice = FontChoice.PLUS_JAKARTA_SANS
        ),
        PhoneCallDesign(
            id = OBSIDIAN_ID,
            name = "Obsidian Studio",
            isBuiltIn = true,
            keypadStyle = KeypadStyle.CIRCULAR_FLAT,
            callLayout = IncomingCallLayout.CLASSIC_GRID,
            answerControlStyle = AnswerControlStyle.DUAL_BUTTONS,
            backgroundMode = DesignBackgroundMode.SOLID,
            backgroundColorHex = 0xFF141517,
            backgroundSecondaryHex = 0xFF1F2229,
            surfaceColorHex = 0xFF56595E,
            onSurfaceColorHex = 0xFFFFFFFF,
            primaryAccentHex = 0xFF22C55E,
            declineAccentHex = 0xFFEA4335,
            avatarShape = CallerAvatarShape.CIRCLE,
            showAvatarRing = true,
            fontChoice = FontChoice.INTER
        ),
        PhoneCallDesign(
            id = MIDNIGHT_CORAL_ID,
            name = "Midnight Coral",
            isBuiltIn = true,
            keypadStyle = KeypadStyle.GLASS_SQUIRCLE,
            callLayout = IncomingCallLayout.POSTER_FULLBLEED,
            answerControlStyle = AnswerControlStyle.SLIDE_TO_ANSWER,
            backgroundMode = DesignBackgroundMode.GRADIENT,
            backgroundColorHex = 0xFF171C36,
            backgroundSecondaryHex = 0xFF2B224B,
            surfaceColorHex = 0xFF282F54,
            onSurfaceColorHex = 0xFFF8FAFC,
            primaryAccentHex = 0xFFF44D5A,
            declineAccentHex = 0xFFE11D48,
            avatarShape = CallerAvatarShape.ROUNDED_CARD,
            showAvatarRing = true,
            fontChoice = FontChoice.SPACE_GROTESK
        ),
        PhoneCallDesign(
            id = AURORA_GLASS_ID,
            name = "Aurora Frost",
            isBuiltIn = true,
            keypadStyle = KeypadStyle.OUTLINED_RING,
            callLayout = IncomingCallLayout.FLOATING_GLASS_CARD,
            answerControlStyle = AnswerControlStyle.SLIDE_TO_ANSWER,
            backgroundMode = DesignBackgroundMode.GRADIENT,
            backgroundColorHex = 0xFF0E1D34,
            backgroundSecondaryHex = 0xFF124559,
            surfaceColorHex = 0xFF1E3A5F,
            onSurfaceColorHex = 0xFFE6F4FA,
            primaryAccentHex = 0xFF38BDF8,
            declineAccentHex = 0xFFFB7185,
            avatarShape = CallerAvatarShape.SQUIRCLE,
            showAvatarRing = true,
            fontChoice = FontChoice.SPACE_GROTESK
        ),
        PhoneCallDesign(
            id = EDITORIAL_INK_ID,
            name = "Editorial Ink",
            isBuiltIn = true,
            keypadStyle = KeypadStyle.PILL_MATRIX,
            callLayout = IncomingCallLayout.MINIMAL_SPLIT,
            answerControlStyle = AnswerControlStyle.DUAL_BUTTONS,
            backgroundMode = DesignBackgroundMode.SOLID,
            backgroundColorHex = 0xFFF7F4EE,
            backgroundSecondaryHex = 0xFFEBE4D8,
            surfaceColorHex = 0xFFEAE3D7,
            onSurfaceColorHex = 0xFF1F1B18,
            primaryAccentHex = 0xFF2E5A44,
            declineAccentHex = 0xFFB84A32,
            avatarShape = CallerAvatarShape.SQUIRCLE,
            showAvatarRing = false,
            fontChoice = FontChoice.PLAYFAIR_DISPLAY
        )
    )
}

object DefaultMessagingDesigns {
    const val MODYCHAT_ID = "msg_modychat_wave"
    const val OBSIDIAN_SLATE_ID = "msg_obsidian_slate"
    const val WARM_SAGE_ID = "msg_warm_sage"
    const val AURORA_FROST_ID = "msg_aurora_frost"
    const val MONO_TERMINAL_ID = "msg_mono_terminal"

    fun presets(): List<MessagingDesign> = listOf(
        MessagingDesign(
            id = MODYCHAT_ID,
            name = "Modychat Wave",
            isBuiltIn = true,
            headerStyle = MessageHeaderStyle.CURVED_WAVE,
            bubbleStyle = MessageBubbleStyle.ROUNDED_TAIL,
            bubbleCornerDp = 18,
            backgroundMode = DesignBackgroundMode.SOLID,
            headerColorHex = 0xFF191E3A,
            headerTextHex = 0xFFFFFFFF,
            canvasColorHex = 0xFFF4F6FB,
            canvasSecondaryHex = 0xFFE6ECF8,
            incomingBubbleHex = 0xFFE6ECF9,
            incomingTextHex = 0xFF1C233B,
            outgoingBubbleHex = 0xFFF44D5A,
            outgoingTextHex = 0xFFFFFFFF,
            accentColorHex = 0xFFF44D5A,
            fontChoice = FontChoice.PLUS_JAKARTA_SANS,
            showAvatarsInChat = true,
            showTimestamps = true,
            showCurvedAttachmentDock = true
        ),
        MessagingDesign(
            id = OBSIDIAN_SLATE_ID,
            name = "Obsidian Slate",
            isBuiltIn = true,
            headerStyle = MessageHeaderStyle.CLEAN_FLAT,
            bubbleStyle = MessageBubbleStyle.SOFT_PILL,
            bubbleCornerDp = 20,
            backgroundMode = DesignBackgroundMode.SOLID,
            headerColorHex = 0xFF13151B,
            headerTextHex = 0xFFF8FAFC,
            canvasColorHex = 0xFF0D0F14,
            canvasSecondaryHex = 0xFF171B24,
            incomingBubbleHex = 0xFF202531,
            incomingTextHex = 0xFFF1F5F9,
            outgoingBubbleHex = 0xFF2563EB,
            outgoingTextHex = 0xFFFFFFFF,
            accentColorHex = 0xFF3B82F6,
            fontChoice = FontChoice.INTER,
            showAvatarsInChat = true,
            showTimestamps = true,
            showCurvedAttachmentDock = false
        ),
        MessagingDesign(
            id = WARM_SAGE_ID,
            name = "Warm Paper & Sage",
            isBuiltIn = true,
            headerStyle = MessageHeaderStyle.MINIMAL_LINE,
            bubbleStyle = MessageBubbleStyle.SHARP_CARD,
            bubbleCornerDp = 12,
            backgroundMode = DesignBackgroundMode.SOLID,
            headerColorHex = 0xFFF7F4EE,
            headerTextHex = 0xFF1E221D,
            canvasColorHex = 0xFFF7F4EE,
            canvasSecondaryHex = 0xFFECE6DA,
            incomingBubbleHex = 0xFFFFFFFF,
            incomingTextHex = 0xFF1E221D,
            outgoingBubbleHex = 0xFF3E6B48,
            outgoingTextHex = 0xFFFFFFFF,
            accentColorHex = 0xFF3E6B48,
            fontChoice = FontChoice.PLAYFAIR_DISPLAY,
            showAvatarsInChat = false,
            showTimestamps = true,
            showCurvedAttachmentDock = false
        ),
        MessagingDesign(
            id = AURORA_FROST_ID,
            name = "Aurora Glass",
            isBuiltIn = true,
            headerStyle = MessageHeaderStyle.FLOATING_PILL,
            bubbleStyle = MessageBubbleStyle.GLASS_OUTLINE,
            bubbleCornerDp = 22,
            backgroundMode = DesignBackgroundMode.GRADIENT,
            headerColorHex = 0xFF142744,
            headerTextHex = 0xFFE6F4FA,
            canvasColorHex = 0xFF0E1D34,
            canvasSecondaryHex = 0xFF15485B,
            incomingBubbleHex = 0xFF1F3858,
            incomingTextHex = 0xFFEAF6FF,
            outgoingBubbleHex = 0xFF0EA5E9,
            outgoingTextHex = 0xFFFFFFFF,
            accentColorHex = 0xFF38BDF8,
            fontChoice = FontChoice.SPACE_GROTESK,
            showAvatarsInChat = true,
            showTimestamps = true,
            showCurvedAttachmentDock = true
        ),
        MessagingDesign(
            id = MONO_TERMINAL_ID,
            name = "Mono Terminal",
            isBuiltIn = true,
            headerStyle = MessageHeaderStyle.CLEAN_FLAT,
            bubbleStyle = MessageBubbleStyle.SHARP_CARD,
            bubbleCornerDp = 8,
            backgroundMode = DesignBackgroundMode.SOLID,
            headerColorHex = 0xFF08090B,
            headerTextHex = 0xFFE5E7EB,
            canvasColorHex = 0xFF08090B,
            canvasSecondaryHex = 0xFF14171D,
            incomingBubbleHex = 0xFF161920,
            incomingTextHex = 0xFFD1D5DB,
            outgoingBubbleHex = 0xFFE5E7EB,
            outgoingTextHex = 0xFF0A0C0F,
            accentColorHex = 0xFF10B981,
            fontChoice = FontChoice.JETBRAINS_MONO,
            showAvatarsInChat = false,
            showTimestamps = true,
            showCurvedAttachmentDock = false
        )
    )
}

object DefaultContactDisplayDesigns {
    const val AIRY_CAROUSEL_ID = "contact_airy_carousel"
    const val MODYCHAT_NAVY_ID = "contact_modychat_navy"
    const val OBSIDIAN_DARK_ID = "contact_obsidian_dark"
    const val EDITORIAL_INK_ID = "contact_editorial_ink"

    fun presets(): List<ContactDisplayDesign> = listOf(
        ContactDisplayDesign(
            id = AIRY_CAROUSEL_ID,
            name = "Airy Carousel",
            isBuiltIn = true,
            layoutStyle = ContactsDesignStyle.AIRY_CAROUSEL,
            headerColorHex = 0xFFF5F6F8,
            headerTextHex = 0xFF1E2433,
            backgroundColorHex = 0xFFF5F6F8,
            cardColorHex = 0xFFFFFFFF,
            primaryTextHex = 0xFF1E2433,
            secondaryTextHex = 0xFF64748B,
            accentColorHex = 0xFF53E38B,
            actionPillColorHex = 0xFF55BEFA,
            avatarShape = CallerAvatarShape.CIRCLE,
            showFavoriteCarousel = true,
            showAlphabetRail = true,
            showStatusSubtitle = true,
            fontChoice = FontChoice.PLUS_JAKARTA_SANS
        ),
        ContactDisplayDesign(
            id = MODYCHAT_NAVY_ID,
            name = "Curved Navy",
            isBuiltIn = true,
            layoutStyle = ContactsDesignStyle.MODYCHAT_WAVE,
            headerColorHex = 0xFF191E3A,
            headerTextHex = 0xFFFFFFFF,
            backgroundColorHex = 0xFFF4F6FB,
            cardColorHex = 0xFFFFFFFF,
            primaryTextHex = 0xFF1D243B,
            secondaryTextHex = 0xFF64748B,
            accentColorHex = 0xFFF44D5A,
            actionPillColorHex = 0xFF191E3A,
            avatarShape = CallerAvatarShape.SQUIRCLE,
            showFavoriteCarousel = false,
            showAlphabetRail = true,
            showStatusSubtitle = true,
            fontChoice = FontChoice.PLUS_JAKARTA_SANS
        ),
        ContactDisplayDesign(
            id = OBSIDIAN_DARK_ID,
            name = "Obsidian Dark",
            isBuiltIn = true,
            layoutStyle = ContactsDesignStyle.OBSIDIAN_DARK,
            headerColorHex = 0xFF141517,
            headerTextHex = 0xFFFFFFFF,
            backgroundColorHex = 0xFF141517,
            cardColorHex = 0xFF202227,
            primaryTextHex = 0xFFF8FAFC,
            secondaryTextHex = 0xFF94A3B8,
            accentColorHex = 0xFF22C55E,
            actionPillColorHex = 0xFF2563EB,
            avatarShape = CallerAvatarShape.CIRCLE,
            showFavoriteCarousel = true,
            showAlphabetRail = true,
            showStatusSubtitle = true,
            fontChoice = FontChoice.INTER
        ),
        ContactDisplayDesign(
            id = EDITORIAL_INK_ID,
            name = "Editorial Ink",
            isBuiltIn = true,
            layoutStyle = ContactsDesignStyle.EDITORIAL_INDEX,
            headerColorHex = 0xFFF7F4EE,
            headerTextHex = 0xFF1F1B18,
            backgroundColorHex = 0xFFF7F4EE,
            cardColorHex = 0xFFEFE9DE,
            primaryTextHex = 0xFF1F1B18,
            secondaryTextHex = 0xFF6B6258,
            accentColorHex = 0xFF3E6B48,
            actionPillColorHex = 0xFF3E6B48,
            avatarShape = CallerAvatarShape.SQUIRCLE,
            showFavoriteCarousel = false,
            showAlphabetRail = true,
            showStatusSubtitle = true,
            fontChoice = FontChoice.PLAYFAIR_DISPLAY
        )
    )
}

