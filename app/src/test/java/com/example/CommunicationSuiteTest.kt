package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CommunicationRepository
import com.example.data.local.CallInteractionLogEntity
import com.example.data.local.CommInteractionDatabase
import com.example.data.local.MessageInteractionLogEntity
import com.example.model.ActiveCallPhase
import com.example.model.ActiveCallState
import com.example.model.CallLogEntry
import com.example.model.CallLogType
import com.example.model.CallManager
import com.example.model.CallerAvatarShape
import com.example.model.CommunicationSuiteState
import com.example.model.ContactDisplayDesign
import com.example.model.ContactRecord
import com.example.model.ContactsDesignStyle
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.DefaultPhoneDesigns
import com.example.model.DesignBackgroundMode
import com.example.model.KeypadStyle
import com.example.model.LauncherPreferences
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import com.example.ui.components.MessagingThemeCreatorDialog
import com.example.ui.components.MiniThemeEditorTab
import com.example.ui.components.ThemeMiniEditorDialog
import com.example.ui.screens.ContactDesignStudioScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.InCallOverlayScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PhoneDialerScreen
import com.example.ui.screens.RecentCallsScreen
import com.example.ui.theme.QuietHomeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CommunicationSuiteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `communication repository serializes and parses custom phone messaging and contact designs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val customPhone = PhoneCallDesign(
            id = "custom_p1",
            name = "My Ceramic Dialer",
            isBuiltIn = false,
            keypadStyle = KeypadStyle.NEUMORPHIC_3D,
            backgroundMode = DesignBackgroundMode.CUSTOM_PHOTO,
            backgroundImageFile = "call_bg_demo.jpg",
            defaultCallerAvatarFile = "avatar_demo.jpg"
        )
        val customMsg = MessagingDesign(
            id = "custom_m1",
            name = "My Sunset Chat",
            isBuiltIn = false,
            bubbleCornerDp = 22,
            backgroundImageFile = "chat_bg_demo.jpg"
        )
        val customContact = ContactDisplayDesign(
            id = "custom_c1",
            name = "Emerald Directory",
            isBuiltIn = false,
            layoutStyle = ContactsDesignStyle.MODYCHAT_WAVE,
            avatarShape = CallerAvatarShape.SQUIRCLE,
            accentColorHex = 0xFF10B981,
            showFavoriteCarousel = false
        )
        val state = CommunicationSuiteState(
            activePhoneDesignId = customPhone.id,
            phoneDesigns = DefaultPhoneDesigns.presets() + customPhone,
            activeMessagingDesignId = customMsg.id,
            messagingDesigns = DefaultMessagingDesigns.presets() + customMsg,
            contactsDesignStyle = ContactsDesignStyle.MODYCHAT_WAVE,
            activeContactDesignId = customContact.id,
            contactDisplayDesigns = DefaultContactDisplayDesigns.presets() + customContact,
            interceptSystemPhoneIcons = true
        )

        val json = repo.serializeSuiteState(state)
        val parsed = repo.parseSuiteState(json)

        assertEquals(customPhone.id, parsed.activePhoneDesignId)
        assertEquals(customMsg.id, parsed.activeMessagingDesignId)
        assertEquals(customContact.id, parsed.activeContactDesignId)
        assertEquals(ContactsDesignStyle.MODYCHAT_WAVE, parsed.contactsDesignStyle)
        val parsedPhone = parsed.phoneDesigns.first { it.id == customPhone.id }
        assertEquals("call_bg_demo.jpg", parsedPhone.backgroundImageFile)
        assertEquals("avatar_demo.jpg", parsedPhone.defaultCallerAvatarFile)
        val parsedMsg = parsed.messagingDesigns.first { it.id == customMsg.id }
        assertEquals(22, parsedMsg.bubbleCornerDp)
        assertEquals("chat_bg_demo.jpg", parsedMsg.backgroundImageFile)
        val parsedContact = parsed.contactDisplayDesigns.first { it.id == customContact.id }
        assertEquals("Emerald Directory", parsedContact.name)
        assertEquals(CallerAvatarShape.SQUIRCLE, parsedContact.avatarShape)
        assertEquals(false, parsedContact.showFavoriteCarousel)
    }

    @Test
    fun `room database persists call and message interaction logs locally`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, CommInteractionDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.commInteractionDao()
            dao.insertCallLog(
                CallInteractionLogEntity(
                    id = "call_1",
                    contactId = "c_1",
                    displayName = "Alex Rivera",
                    phoneNumber = "+1 555 0199",
                    callType = CallLogType.INCOMING.name,
                    timestamp = 1_700_000_100L,
                    durationSeconds = 95,
                    appliedDesignId = "phone_obsidian_dark"
                )
            )
            dao.insertMessageLog(
                MessageInteractionLogEntity(
                    id = "msg_1",
                    threadId = "5550199",
                    address = "+1 555 0199",
                    body = "Private on-device note",
                    timestamp = 1_700_000_200L,
                    isIncoming = false,
                    appliedDesignId = "msg_modychat_wave"
                )
            )

            val calls = dao.observeCallLogs().first()
            val msgs = dao.observeMessageLogs().first()
            assertEquals(1, calls.size)
            assertEquals("Alex Rivera", calls.first().displayName)
            assertEquals("phone_obsidian_dark", calls.first().appliedDesignId)
            assertEquals(1, msgs.size)
            assertEquals("Private on-device note", msgs.first().body)

            dao.deleteCallLogById("call_1")
            assertTrue(dao.observeCallLogs().first().isEmpty())

            dao.clearAllMessageLogs()
            assertTrue(dao.observeMessageLogs().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `call manager resolves theme background and profile picture priority cleanly`() {
        val presets = DefaultPhoneDesigns.presets()
        val suiteState = CommunicationSuiteState(
            activePhoneDesignId = presets[0].id,
            phoneDesigns = presets
        )
        val contact = ContactRecord(
            id = "c_vip",
            name = "Maya Lin",
            phoneNumber = "+1 555 014 4000",
            customCallDesignId = presets[2].id,
            customCallBackgroundFile = "contact_bg.jpg",
            customAvatarFile = "contact_avatar.jpg"
        )
        val ringing = ActiveCallState(
            callId = "ring_1",
            displayName = "Unknown",
            phoneNumber = "555-014-4000",
            phase = ActiveCallPhase.RINGING_INCOMING
        )

        val resolved = CallManager.resolve(
            activeCall = ringing,
            suiteState = suiteState,
            contacts = listOf(contact)
        )
        assertEquals("Maya Lin", resolved.activeCall?.displayName)
        assertEquals(presets[2].id, resolved.activeTheme.id)
        assertEquals("contact_bg.jpg", resolved.effectiveBackgroundImageFile)
        assertEquals("contact_avatar.jpg", resolved.effectiveProfilePictureFile)
        assertEquals(DesignBackgroundMode.CUSTOM_PHOTO, resolved.effectiveBackgroundMode)

        val overridden = resolved
            .withTheme(presets[1].id)
            .withBackgroundImage("live_bg.jpg")
            .withProfilePicture("live_avatar.jpg")
        assertEquals(presets[1].id, overridden.activeTheme.id)
        assertEquals("live_bg.jpg", overridden.effectiveBackgroundImageFile)
        assertEquals("live_avatar.jpg", overridden.effectiveProfilePictureFile)
    }

    @Test
    fun `phone dialer dials numbers and opens phone design studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val designs = DefaultPhoneDesigns.presets()
        var dialedTarget: String? = null

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                PhoneDialerScreen(
                    design = designs.first(),
                    allDesigns = designs,
                    contacts = emptyList(),
                    callLogs = emptyList(),
                    repository = repo,
                    isDefaultDialer = true,
                    hasCallLogPermission = true,
                    initialNumber = null,
                    onConsumeInitialNumber = {},
                    onBack = {},
                    onPlaceCall = { num, _, _ -> dialedTarget = num },
                    onPreviewIncomingCall = {},
                    onOpenContacts = {},
                    onOpenMessagesForNumber = {},
                    onSaveQuickContact = {},
                    onRequestDefaultDialer = {},
                    onRequestPhonePermissions = {},
                    onSelectDesign = {},
                    onSaveDesign = {},
                    onCreateDesign = { designs.first().copy(id = "copy_1", name = "Copy") },
                    onDeleteDesign = {},
                    onRestoreDefaultDesigns = {},
                    onPickDesignBackground = {},
                    onPickDesignAvatar = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phone_dialer_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dial_key_5").performClick()
        composeRule.onNodeWithTag("dial_key_5").performClick()
        composeRule.onNodeWithTag("dial_key_5").performClick()
        composeRule.onNodeWithTag("dialer_call_button").performClick()
        composeRule.waitForIdle()
        assertEquals("555", dialedTarget)

        composeRule.onNodeWithTag("phone_open_designs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_design_studio_screen").assertIsDisplayed()
    }

    @Test
    fun `recent calls screen filters history and taps to trigger custom call ui`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val designs = DefaultPhoneDesigns.presets()
        val logs = listOf(
            CallLogEntry(
                id = "log_out",
                name = "Sam Patel",
                phoneNumber = "+1 555 0101",
                type = CallLogType.OUTGOING,
                timestamp = 1_700_000_500L,
                durationSeconds = 42,
                appliedDesignId = designs[0].id
            ),
            CallLogEntry(
                id = "log_missed",
                name = "Elena Rostova",
                phoneNumber = "+1 555 0102",
                type = CallLogType.MISSED,
                timestamp = 1_700_000_900L,
                durationSeconds = 0,
                appliedDesignId = designs[1].id
            )
        )
        var triggeredNumber: String? = null

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                RecentCallsScreen(
                    callLogs = logs,
                    contacts = emptyList(),
                    activePhoneDesign = designs.first(),
                    allPhoneDesigns = designs,
                    repository = repo,
                    hasCallLogPermission = false,
                    onBack = {},
                    onTriggerCall = { number, _, _ -> triggeredNumber = number },
                    onPreviewIncomingCall = { _, _ -> },
                    onOpenMessage = {},
                    onOpenDialer = {},
                    onOpenMiniThemeEditor = {},
                    onDeleteLocalLog = {},
                    onClearLocalLogs = {},
                    onRequestCallLogPermission = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("recent_calls_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_calls_filter_MISSED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("recent_call_item_log_missed").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_call_item_log_missed").performClick()
        composeRule.waitForIdle()
        assertEquals("+1 555 0102", triggeredNumber)
    }

    @Test
    fun `incoming call overlay shows live style and photo customizer sheet via call manager`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val designs = DefaultPhoneDesigns.presets()
        var pickedBg = false

        val manager = CallManager(
            activeCall = ActiveCallState(
                callId = "in_1",
                displayName = "Johny Doe",
                phoneNumber = "12 34 5678",
                phase = ActiveCallPhase.RINGING_INCOMING
            ),
            activeTheme = designs[1],
            availableThemes = designs
        )

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                InCallOverlayScreen(
                    callManager = manager,
                    repository = repo,
                    onAnswer = {},
                    onDeclineOrEnd = {},
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onToggleHold = {},
                    onToggleRecord = {},
                    onToggleKeypad = {},
                    onPressDtmf = {},
                    onPickLiveBackground = { pickedBg = true },
                    onPickLiveAvatar = {},
                    onSwitchDesign = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("incall_overlay_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Johny Doe").assertIsDisplayed()
        composeRule.onNodeWithTag("incall_customize_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incall_customize_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("incall_change_bg_photo").performClick()
        assertTrue(pickedBg)
    }

    @Test
    fun `messages screen opens messaging design studio with create and modify controls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val designs = DefaultMessagingDesigns.presets()

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                MessagesScreen(
                    design = designs.first(),
                    allDesigns = designs,
                    threads = emptyList(),
                    messagesByThread = emptyMap(),
                    contacts = emptyList(),
                    repository = repo,
                    hasSmsPermission = true,
                    initialThreadAddress = null,
                    onConsumeInitialThreadAddress = {},
                    onBack = {},
                    onOpenPhone = {},
                    onOpenContacts = {},
                    onCallContact = { _, _, _ -> },
                    onSendMessage = { _, _, _ -> },
                    onDeleteThread = {},
                    onRequestSmsPermission = {},
                    onSelectDesign = {},
                    onSaveDesign = {},
                    onCreateDesign = { designs.first().copy(id = "msg_copy", name = "New Theme") },
                    onDeleteDesign = {},
                    onRestoreDefaultDesigns = {},
                    onPickDesignBackground = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("messages_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_open_designs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("messaging_design_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_messaging_design_button").assertIsDisplayed()
    }

    @Test
    fun `contacts screen renders airy carousel and expands inline action pill`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        val sample = listOf(
            ContactRecord(
                id = "c1",
                name = "Olivia Stonefield",
                phoneNumber = "+1 555 0100",
                statusNote = "Available for videochat",
                isFavorite = true
            )
        )

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                ContactsScreen(
                    contacts = sample,
                    style = ContactsDesignStyle.AIRY_CAROUSEL,
                    phoneDesigns = DefaultPhoneDesigns.presets(),
                    repository = repo,
                    hasContactsPermission = true,
                    onBack = {},
                    onSelectStyle = {},
                    onCallContact = {},
                    onPreviewIncomingCall = {},
                    onMessageContact = {},
                    onSaveContact = { _, _, _, _, _, _ -> },
                    onToggleFavorite = {},
                    onPickContactAvatar = {},
                    onPickContactCallBackground = {},
                    onSetContactCallDesign = { _, _ -> },
                    onDeleteContact = {},
                    onRequestContactsPermission = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("contacts_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("contact_row_c1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_action_pill_c1").assertIsDisplayed()
    }

    @Test
    fun `contact design studio creates edits and deletes custom contact display designs`() {
        val presets = DefaultContactDisplayDesigns.presets()
        var deletedId: String? = null
        var created = false

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                ContactDesignStudioScreen(
                    designs = presets,
                    activeDesignId = presets.first().id,
                    onSelectDesign = {},
                    onSaveDesign = {},
                    onCreateDesign = { base ->
                        created = true
                        (base ?: presets.first()).copy(id = "contact_new", name = "New Contact Theme", isBuiltIn = false)
                    },
                    onDeleteDesign = { deletedId = it },
                    onRestoreDefaults = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("contact_design_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_contact_design_${presets.first().id}").performClick()
        composeRule.waitForIdle()
        assertEquals(presets.first().id, deletedId)

        composeRule.onNodeWithTag("create_contact_design_button").performClick()
        composeRule.waitForIdle()
        assertTrue(created)
    }

    @Test
    fun `mini theme editor and messaging visual theme creator save custom themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        var savedCallTheme: PhoneCallDesign? = null
        var savedMsgTheme: MessagingDesign? = null

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                ThemeMiniEditorDialog(
                    initialTab = MiniThemeEditorTab.INCOMING_CALL,
                    baseCallDesign = DefaultPhoneDesigns.presets().first(),
                    baseMessagingDesign = DefaultMessagingDesigns.presets().first(),
                    repository = repo,
                    onDismiss = {},
                    onSaveCallTheme = { savedCallTheme = it },
                    onSaveMessagingTheme = { savedMsgTheme = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("theme_mini_editor_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_editor_call_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_editor_call_name_input").performTextClearance()
        composeRule.onNodeWithTag("mini_editor_call_name_input").performTextInput("Evening Gold Call")
        composeRule.onNodeWithTag("mini_editor_save_btn").performClick()
        composeRule.waitForIdle()

        assertNotNull(savedCallTheme)
        assertEquals("Evening Gold Call", savedCallTheme?.name)
    }

    @Test
    fun `messaging visual theme creator defines and saves unique chat theme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CommunicationRepository(context)
        var savedMsgTheme: MessagingDesign? = null

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                MessagingThemeCreatorDialog(
                    baseDesign = DefaultMessagingDesigns.presets().first(),
                    repository = repo,
                    onDismiss = {},
                    onSaveTheme = { savedMsgTheme = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("messaging_theme_creator_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("messaging_creator_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("messaging_creator_name_input").performTextClearance()
        composeRule.onNodeWithTag("messaging_creator_name_input").performTextInput("Midnight Rose Chat")
        composeRule.onNodeWithTag("messaging_creator_save_btn").performClick()
        composeRule.waitForIdle()

        assertNotNull(savedMsgTheme)
        assertEquals("Midnight Rose Chat", savedMsgTheme?.name)
    }
}
