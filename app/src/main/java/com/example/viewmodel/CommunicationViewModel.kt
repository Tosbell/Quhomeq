package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunicationRepository
import com.example.model.ActiveCallPhase
import com.example.model.ActiveCallState
import com.example.model.CallLogEntry
import com.example.model.CallLogType
import com.example.model.CallManager
import com.example.model.ChatMessage
import com.example.model.CommunicationSuiteState
import com.example.model.ContactDisplayDesign
import com.example.model.ContactRecord
import com.example.model.ContactsDesignStyle
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.DefaultPhoneDesigns
import com.example.model.DesignBackgroundMode
import com.example.model.MessageThread
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import com.example.model.PostCallSummary
import com.example.model.ScheduledSmsMessage
import com.example.system.QuietCallBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class CommunicationViewModel(application: Application) : AndroidViewModel(application) {

    val repository = CommunicationRepository(application.applicationContext)

    private val _suiteState = MutableStateFlow(CommunicationSuiteState())
    val suiteState: StateFlow<CommunicationSuiteState> = _suiteState.asStateFlow()

    val activePhoneDesign: StateFlow<PhoneCallDesign> = _suiteState
        .map { s -> resolveActivePhoneDesign(s) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DefaultPhoneDesigns.presets().first())

    val activeMessagingDesign: StateFlow<MessagingDesign> = _suiteState
        .map { s -> resolveActiveMessagingDesign(s) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DefaultMessagingDesigns.presets().first())

    val activeContactDesign: StateFlow<ContactDisplayDesign> = _suiteState
        .map { s -> resolveActiveContactDesign(s) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DefaultContactDisplayDesigns.presets().first())

    private val _contacts = MutableStateFlow<List<ContactRecord>>(emptyList())
    val contacts: StateFlow<List<ContactRecord>> = _contacts.asStateFlow()

    private val _deviceCallLogs = MutableStateFlow<List<CallLogEntry>>(emptyList())
    val callLogs: StateFlow<List<CallLogEntry>> = combine(
        repository.observeLocalCallLogs(),
        _deviceCallLogs
    ) { local, device ->
        (local + device).sortedByDescending { it.timestamp }.take(150)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _deviceMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val mergedMessagePair: StateFlow<Pair<List<MessageThread>, Map<String, List<ChatMessage>>>> = combine(
        repository.observeLocalMessageLogs(),
        _deviceMessages,
        _contacts
    ) { local, device, contactsList ->
        repository.buildThreadsAndGroupedMessages(local, device, contactsList)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<MessageThread>() to emptyMap())

    val threads: StateFlow<List<MessageThread>> = combine(
        mergedMessagePair,
        _suiteState
    ) { (list, _), suite ->
        val pinnedSet = suite.pinnedThreadAddresses
        list.map { thread ->
            val key = repository.normalizePhoneKey(thread.address).ifBlank { thread.address }
            thread.copy(isPinned = key in pinnedSet || thread.address in pinnedSet)
        }.sortedWith(
            compareByDescending<MessageThread> { it.isPinned }
                .thenByDescending { it.lastTimestamp }
        )
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val messagesByThread: StateFlow<Map<String, List<ChatMessage>>> = mergedMessagePair
        .map { it.second }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _localPreviewCall = MutableStateFlow<ActiveCallState?>(null)

    val callManager: StateFlow<CallManager> = combine(
        QuietCallBridge.liveTelecomState,
        _localPreviewCall,
        _suiteState,
        _contacts
    ) { live, local, suite, contactsList ->
        CallManager.resolve(
            activeCall = live ?: local,
            suiteState = suite,
            contacts = contactsList,
            normalizePhone = repository::normalizePhoneKey
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CallManager())

    val activeCall: StateFlow<ActiveCallState?> = callManager
        .map { it.activeCall }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _isDefaultDialer = MutableStateFlow(false)
    val isDefaultDialer: StateFlow<Boolean> = _isDefaultDialer.asStateFlow()

    private val _hasContactsPermission = MutableStateFlow(false)
    val hasContactsPermission: StateFlow<Boolean> = _hasContactsPermission.asStateFlow()

    private val _hasCallLogPermission = MutableStateFlow(false)
    val hasCallLogPermission: StateFlow<Boolean> = _hasCallLogPermission.asStateFlow()

    private val _hasPhoneCallPermission = MutableStateFlow(false)
    val hasPhoneCallPermission: StateFlow<Boolean> = _hasPhoneCallPermission.asStateFlow()

    private val _hasSmsPermission = MutableStateFlow(false)
    val hasSmsPermission: StateFlow<Boolean> = _hasSmsPermission.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingOpenThreadAddress = MutableStateFlow<String?>(null)
    val pendingOpenThreadAddress: StateFlow<String?> = _pendingOpenThreadAddress.asStateFlow()

    private val _pendingDialerNumber = MutableStateFlow<String?>(null)
    val pendingDialerNumber: StateFlow<String?> = _pendingDialerNumber.asStateFlow()

    private val _postCallSummary = MutableStateFlow<PostCallSummary?>(null)
    val postCallSummary: StateFlow<PostCallSummary?> = _postCallSummary.asStateFlow()

    private var suiteStateLoaded = false
    private var commDataLoaded = false
    private var pendingSuiteSaveJob: Job? = null
    private val _isAppInForeground = MutableStateFlow(true)

    init {
        // Load only lightweight suite design preferences lazily when a real Telecom call arrives,
        // keeping Home cold-start free of Room, Contacts, CallLog, and SMS I/O.
        viewModelScope.launch {
            var lastLiveCall: ActiveCallState? = null
            QuietCallBridge.liveTelecomState.collect { live ->
                if (live != null) {
                    ensureLoaded()
                    lastLiveCall = live
                } else if (lastLiveCall != null) {
                    emitPostCallSummary(lastLiveCall!!)
                    lastLiveCall = null
                }
            }
        }
        // Zero-idle-wake foreground scheduled SMS dispatcher:
        // completely paused when app is backgrounded or when no scheduled SMS exist.
        // Background delivery is handled reliably by ScheduledSmsAlarmReceiver (AlarmManager).
        viewModelScope.launch {
            combine(
                _isAppInForeground,
                _suiteState.map { it.scheduledMessages }.distinctUntilChanged()
            ) { fg, msgs -> fg to msgs }.collect { (fg, msgs) ->
                if (!fg || msgs.isEmpty()) return@collect
                val earliest = msgs.minByOrNull { it.scheduledAtMillis } ?: return@collect
                val waitMs = (earliest.scheduledAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                if (waitMs > 0L) {
                    delay(waitMs.coerceAtMost(60_000L))
                }
                if (_isAppInForeground.value) {
                    dispatchDueScheduledMessagesNow()
                }
            }
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        val changed = _isAppInForeground.value != inForeground
        _isAppInForeground.value = inForeground
        if (inForeground && changed && suiteStateLoaded) {
            viewModelScope.launch {
                val persisted = repository.loadSuiteState()
                if (persisted.scheduledMessages != _suiteState.value.scheduledMessages) {
                    _suiteState.update { it.copy(scheduledMessages = persisted.scheduledMessages) }
                }
                dispatchDueScheduledMessagesNow()
            }
        }
    }

    private fun dispatchDueScheduledMessagesNow() {
        val now = System.currentTimeMillis()
        val current = _suiteState.value.scheduledMessages
        if (current.isEmpty()) return
        val due = current.filter { it.scheduledAtMillis <= now }
        if (due.isEmpty()) return
        due.forEach { msg ->
            sendMessage(msg.address, msg.body)
        }
        val dueIds = due.map { it.id }.toSet()
        val remaining = current.filterNot { it.id in dueIds }
        updateSuite { s -> s.copy(scheduledMessages = remaining) }
        com.example.system.ScheduledSmsAlarmScheduler.syncNextAlarm(getApplication(), remaining)
        showToast("Sent ${due.size} scheduled message${if (due.size > 1) "s" else ""}")
    }

    private fun emitPostCallSummary(call: ActiveCallState) {
        val duration = call.connectedAtMillis?.let {
            ((System.currentTimeMillis() - it) / 1000L).toInt().coerceAtLeast(0)
        } ?: 0
        val norm = repository.normalizePhoneKey(call.phoneNumber)
        val matched = _contacts.value.firstOrNull {
            (call.contactId != null && it.id == call.contactId) ||
                (norm.isNotBlank() && repository.normalizePhoneKey(it.phoneNumber) == norm)
        }
        _postCallSummary.value = PostCallSummary(
            displayName = matched?.name ?: call.displayName.ifBlank { call.phoneNumber },
            phoneNumber = call.phoneNumber,
            contactId = matched?.id ?: call.contactId,
            durationSeconds = duration,
            endedAtMillis = System.currentTimeMillis(),
            isUnsavedContact = matched == null
        )
    }

    fun dismissPostCallSummary() {
        _postCallSummary.value = null
    }

    override fun onCleared() {
        pendingSuiteSaveJob?.cancel()
        super.onCleared()
    }

    fun onTrimMemory(level: Int) {
        repository.trimMemory(level)
    }

    fun ensureSuiteStateLoaded() {
        if (suiteStateLoaded) return
        suiteStateLoaded = true
        viewModelScope.launch {
            _suiteState.value = repository.loadSuiteState()
        }
    }

    fun ensureLoaded() {
        val needSuite = !suiteStateLoaded
        val needData = !commDataLoaded
        if (!needSuite && !needData) return
        suiteStateLoaded = true
        commDataLoaded = true
        viewModelScope.launch {
            if (needSuite) {
                _suiteState.value = repository.loadSuiteState()
            }
            if (needData) {
                refreshPermissionsAndData()
            }
        }
    }

    private fun resolveActivePhoneDesign(s: CommunicationSuiteState): PhoneCallDesign =
        s.phoneDesigns.firstOrNull { it.id == s.activePhoneDesignId }
            ?: s.phoneDesigns.firstOrNull()
            ?: DefaultPhoneDesigns.presets().first()

    private fun resolveActiveMessagingDesign(s: CommunicationSuiteState): MessagingDesign =
        s.messagingDesigns.firstOrNull { it.id == s.activeMessagingDesignId }
            ?: s.messagingDesigns.firstOrNull()
            ?: DefaultMessagingDesigns.presets().first()

    private fun resolveActiveContactDesign(s: CommunicationSuiteState): ContactDisplayDesign =
        s.contactDisplayDesigns.firstOrNull { it.id == s.activeContactDesignId }
            ?: s.contactDisplayDesigns.firstOrNull()
            ?: DefaultContactDisplayDesigns.presets().first()

    private fun currentActiveCall(): ActiveCallState? =
        QuietCallBridge.liveTelecomState.value ?: _localPreviewCall.value

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setPendingThreadAddress(address: String?) {
        _pendingOpenThreadAddress.value = address
    }

    fun setPendingDialerNumber(number: String?) {
        _pendingDialerNumber.value = number
    }

    fun refreshPermissionsAndData() {
        suiteStateLoaded = true
        commDataLoaded = true
        viewModelScope.launch(Dispatchers.IO) {
            _isDefaultDialer.value = repository.isDefaultDialer()
            _hasContactsPermission.value = repository.hasPermission(Manifest.permission.READ_CONTACTS)
            _hasCallLogPermission.value = repository.hasPermission(Manifest.permission.READ_CALL_LOG)
            _hasPhoneCallPermission.value = repository.hasPermission(Manifest.permission.CALL_PHONE)
            _hasSmsPermission.value = repository.hasPermission(Manifest.permission.READ_SMS)

            coroutineScope {
                val migrationJob = launch { repository.ensureLegacyLogsMigratedOnce() }
                val contactsDeferred = async { repository.loadMergedContacts() }
                val smsDeferred = async { repository.loadDeviceSms() }

                val mergedContacts = contactsDeferred.await()
                _contacts.value = mergedContacts

                val deviceCallsDeferred = async { repository.loadDeviceCallLogs(mergedContacts) }
                _deviceMessages.value = smsDeferred.await()
                _deviceCallLogs.value = deviceCallsDeferred.await()
                migrationJob.join()
            }
        }
    }

    fun buildDefaultDialerIntent(): Intent? = repository.buildRequestDefaultDialerIntent()

    private fun updateSuite(transform: (CommunicationSuiteState) -> CommunicationSuiteState) {
        _suiteState.update { current -> transform(current) }
        pendingSuiteSaveJob?.cancel()
        pendingSuiteSaveJob = viewModelScope.launch {
            delay(200L)
            repository.saveSuiteState(_suiteState.value)
        }
    }

    fun setInterceptSystemPhoneIcons(enabled: Boolean) {
        updateSuite { it.copy(interceptSystemPhoneIcons = enabled) }
    }

    fun exportThemesBackupJson(): org.json.JSONObject {
        return repository.exportThemesBackupJson(_suiteState.value)
    }

    fun importThemesBackupJson(obj: org.json.JSONObject) {
        viewModelScope.launch {
            val restored = repository.importThemesBackupJson(obj)
            if (restored != null) {
                _suiteState.value = restored
                refreshPermissionsAndData()
            }
        }
    }

    // --- Phone & Call Designs CRUD ---

    fun applyPresetCommDesigns(
        phoneDesignId: String,
        messagingDesignId: String,
        contactDesignId: String,
        contactsStyle: ContactsDesignStyle,
        toastMessage: String? = null
    ) {
        ensureSuiteStateLoaded()
        updateSuite { s ->
            val nextPhoneId = if (s.phoneDesigns.any { it.id == phoneDesignId }) {
                phoneDesignId
            } else {
                s.activePhoneDesignId
            }
            val nextMsgId = if (s.messagingDesigns.any { it.id == messagingDesignId }) {
                messagingDesignId
            } else {
                s.activeMessagingDesignId
            }
            val nextContactId = if (s.contactDisplayDesigns.any { it.id == contactDesignId }) {
                contactDesignId
            } else {
                s.activeContactDesignId
            }
            s.copy(
                activePhoneDesignId = nextPhoneId,
                activeMessagingDesignId = nextMsgId,
                activeContactDesignId = nextContactId,
                contactsDesignStyle = contactsStyle
            )
        }
        if (!toastMessage.isNullOrBlank()) {
            showToast(toastMessage)
        }
    }

    fun selectPhoneDesign(designId: String) {
        updateSuite { s ->
            if (s.phoneDesigns.any { it.id == designId }) s.copy(activePhoneDesignId = designId) else s
        }
    }

    fun savePhoneDesign(design: PhoneCallDesign, setActive: Boolean = true) {
        val cleaned = design.copy(name = design.name.trim().ifBlank { "Custom Phone" })
        updateSuite { s ->
            val exists = s.phoneDesigns.any { it.id == cleaned.id }
            val updated = if (exists) {
                s.phoneDesigns.map { if (it.id == cleaned.id) cleaned else it }
            } else {
                s.phoneDesigns + cleaned
            }
            s.copy(
                phoneDesigns = updated,
                activePhoneDesignId = if (setActive) cleaned.id else s.activePhoneDesignId
            )
        }
        showToast("Saved \"${cleaned.name}\"")
    }

    fun createNewPhoneDesignFrom(template: PhoneCallDesign? = null): PhoneCallDesign {
        val base = template ?: resolveActivePhoneDesign(_suiteState.value)
        val created = base.copy(
            id = "phone_custom_${UUID.randomUUID().toString().take(8)}",
            name = "${base.name} Copy",
            isBuiltIn = false
        )
        savePhoneDesign(created, setActive = true)
        return created
    }

    fun deletePhoneDesign(designId: String) {
        val current = _suiteState.value
        if (current.phoneDesigns.size <= 1) {
            showToast("At least one phone design must remain")
            return
        }
        updateSuite { s ->
            val remaining = s.phoneDesigns.filterNot { it.id == designId }
            val nextActive = if (s.activePhoneDesignId == designId) {
                remaining.first().id
            } else {
                s.activePhoneDesignId
            }
            s.copy(phoneDesigns = remaining, activePhoneDesignId = nextActive)
        }
        showToast("Phone design deleted")
    }

    fun restoreDefaultPhoneDesigns() {
        updateSuite { s ->
            val existingIds = s.phoneDesigns.map { it.id }.toSet()
            val missing = DefaultPhoneDesigns.presets().filterNot { it.id in existingIds }
            s.copy(phoneDesigns = missing + s.phoneDesigns)
        }
        showToast("Default phone designs restored")
    }

    fun setPhoneDesignBackgroundFromUri(designId: String, uri: Uri) {
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "call_bg", maxEdgePx = 1440)
            if (saved == null) {
                showToast("Could not load photo")
                return@launch
            }
            updateSuite { s ->
                s.copy(
                    phoneDesigns = s.phoneDesigns.map {
                        if (it.id == designId) {
                            it.copy(
                                backgroundMode = DesignBackgroundMode.CUSTOM_PHOTO,
                                backgroundImageFile = saved
                            )
                        } else it
                    }
                )
            }
            showToast("Call background updated")
        }
    }

    fun setPhoneDesignAvatarFromUri(designId: String, uri: Uri) {
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "caller_avatar", maxEdgePx = 640)
            if (saved == null) {
                showToast("Could not load profile picture")
                return@launch
            }
            updateSuite { s ->
                s.copy(
                    phoneDesigns = s.phoneDesigns.map {
                        if (it.id == designId) it.copy(defaultCallerAvatarFile = saved) else it
                    }
                )
            }
            showToast("Caller profile picture updated")
        }
    }

    // --- Messaging Designs CRUD ---

    fun selectMessagingDesign(designId: String) {
        updateSuite { s ->
            if (s.messagingDesigns.any { it.id == designId }) s.copy(activeMessagingDesignId = designId) else s
        }
    }

    fun saveMessagingDesign(design: MessagingDesign, setActive: Boolean = true) {
        val cleaned = design.copy(name = design.name.trim().ifBlank { "Custom Theme" })
        updateSuite { s ->
            val exists = s.messagingDesigns.any { it.id == cleaned.id }
            val updated = if (exists) {
                s.messagingDesigns.map { if (it.id == cleaned.id) cleaned else it }
            } else {
                s.messagingDesigns + cleaned
            }
            s.copy(
                messagingDesigns = updated,
                activeMessagingDesignId = if (setActive) cleaned.id else s.activeMessagingDesignId
            )
        }
        showToast("Saved \"${cleaned.name}\"")
    }

    fun createNewMessagingDesignFrom(template: MessagingDesign? = null): MessagingDesign {
        val base = template ?: resolveActiveMessagingDesign(_suiteState.value)
        val created = base.copy(
            id = "msg_custom_${UUID.randomUUID().toString().take(8)}",
            name = "${base.name} Copy",
            isBuiltIn = false
        )
        saveMessagingDesign(created, setActive = true)
        return created
    }

    fun deleteMessagingDesign(designId: String) {
        val current = _suiteState.value
        if (current.messagingDesigns.size <= 1) {
            showToast("At least one messaging design must remain")
            return
        }
        updateSuite { s ->
            val remaining = s.messagingDesigns.filterNot { it.id == designId }
            val nextActive = if (s.activeMessagingDesignId == designId) {
                remaining.first().id
            } else {
                s.activeMessagingDesignId
            }
            s.copy(messagingDesigns = remaining, activeMessagingDesignId = nextActive)
        }
        showToast("Messaging design deleted")
    }

    fun restoreDefaultMessagingDesigns() {
        updateSuite { s ->
            val existingIds = s.messagingDesigns.map { it.id }.toSet()
            val missing = DefaultMessagingDesigns.presets().filterNot { it.id in existingIds }
            s.copy(messagingDesigns = missing + s.messagingDesigns)
        }
        showToast("Default messaging designs restored")
    }

    fun setMessagingDesignBackgroundFromUri(designId: String, uri: Uri) {
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "chat_bg", maxEdgePx = 1440)
            if (saved == null) {
                showToast("Could not load chat background")
                return@launch
            }
            updateSuite { s ->
                s.copy(
                    messagingDesigns = s.messagingDesigns.map {
                        if (it.id == designId) {
                            it.copy(
                                backgroundMode = DesignBackgroundMode.CUSTOM_PHOTO,
                                backgroundImageFile = saved
                            )
                        } else it
                    }
                )
            }
            showToast("Chat background updated")
        }
    }

    // --- Contact Display Designs CRUD & Contact Management ---

    fun setContactsDesignStyle(style: ContactsDesignStyle) {
        updateSuite { s ->
            val matching = s.contactDisplayDesigns.firstOrNull { it.layoutStyle == style }
            if (matching != null) {
                s.copy(contactsDesignStyle = style, activeContactDesignId = matching.id)
            } else {
                s.copy(contactsDesignStyle = style)
            }
        }
    }

    fun selectContactDesign(designId: String) {
        updateSuite { s ->
            val found = s.contactDisplayDesigns.firstOrNull { it.id == designId } ?: return@updateSuite s
            s.copy(
                activeContactDesignId = found.id,
                contactsDesignStyle = found.layoutStyle
            )
        }
    }

    fun saveContactDesign(design: ContactDisplayDesign, setActive: Boolean = true) {
        val cleaned = design.copy(name = design.name.trim().ifBlank { "Custom Contact Theme" })
        updateSuite { s ->
            val exists = s.contactDisplayDesigns.any { it.id == cleaned.id }
            val updated = if (exists) {
                s.contactDisplayDesigns.map { if (it.id == cleaned.id) cleaned else it }
            } else {
                s.contactDisplayDesigns + cleaned
            }
            s.copy(
                contactDisplayDesigns = updated,
                activeContactDesignId = if (setActive) cleaned.id else s.activeContactDesignId,
                contactsDesignStyle = if (setActive) cleaned.layoutStyle else s.contactsDesignStyle
            )
        }
        showToast("Saved \"${cleaned.name}\"")
    }

    fun createNewContactDesignFrom(template: ContactDisplayDesign? = null): ContactDisplayDesign {
        val base = template ?: resolveActiveContactDesign(_suiteState.value)
        val created = base.copy(
            id = "contact_custom_${UUID.randomUUID().toString().take(8)}",
            name = "${base.name} Copy",
            isBuiltIn = false
        )
        saveContactDesign(created, setActive = true)
        return created
    }

    fun deleteContactDesign(designId: String) {
        val current = _suiteState.value
        if (current.contactDisplayDesigns.size <= 1) {
            showToast("At least one contact display design must remain")
            return
        }
        updateSuite { s ->
            val remaining = s.contactDisplayDesigns.filterNot { it.id == designId }
            val nextActive = if (s.activeContactDesignId == designId) {
                remaining.first()
            } else {
                remaining.firstOrNull { it.id == s.activeContactDesignId } ?: remaining.first()
            }
            s.copy(
                contactDisplayDesigns = remaining,
                activeContactDesignId = nextActive.id,
                contactsDesignStyle = nextActive.layoutStyle
            )
        }
        showToast("Contact display design deleted")
    }

    fun restoreDefaultContactDesigns() {
        updateSuite { s ->
            val existingIds = s.contactDisplayDesigns.map { it.id }.toSet()
            val missing = DefaultContactDisplayDesigns.presets().filterNot { it.id in existingIds }
            s.copy(contactDisplayDesigns = missing + s.contactDisplayDesigns)
        }
        showToast("Default contact designs restored")
    }

    private fun updateContactInMemory(contactId: String, transform: (ContactRecord) -> ContactRecord) {
        _contacts.update { list ->
            list.map { if (it.id == contactId) transform(it) else it }
                .sortedBy { it.name.lowercase() }
        }
    }

    fun saveContact(
        existingId: String?,
        name: String,
        phoneNumber: String,
        email: String,
        statusNote: String,
        isFavorite: Boolean,
        customAvatarFile: String? = null,
        customCallBackgroundFile: String? = null,
        customCallDesignId: String? = null,
        customMessageDesignId: String? = null,
        customContactDisplayDesignId: String? = null
    ) {
        val cleanedPhone = phoneNumber.trim()
        if (cleanedPhone.isEmpty()) {
            showToast("Enter a phone number")
            return
        }
        val cleanedName = name.trim().ifBlank { cleanedPhone }
        val existing = existingId?.let { id -> _contacts.value.firstOrNull { it.id == id } }
        val record = ContactRecord(
            id = existing?.id ?: "loc_${UUID.randomUUID().toString().take(8)}",
            name = cleanedName,
            phoneNumber = cleanedPhone,
            email = email.trim(),
            statusNote = statusNote.trim().ifBlank { "Available" },
            isFavorite = isFavorite,
            isFromDevice = existing?.isFromDevice ?: false,
            devicePhotoUri = existing?.devicePhotoUri,
            customAvatarFile = customAvatarFile ?: existing?.customAvatarFile,
            customCallBackgroundFile = customCallBackgroundFile ?: existing?.customCallBackgroundFile,
            customCallDesignId = customCallDesignId ?: existing?.customCallDesignId,
            customMessageDesignId = customMessageDesignId ?: existing?.customMessageDesignId,
            customContactDisplayDesignId = customContactDisplayDesignId ?: existing?.customContactDisplayDesignId,
            lastInteractionTime = System.currentTimeMillis()
        )
        _contacts.update { list ->
            val without = list.filterNot { it.id == record.id }
            (without + record).sortedBy { it.name.lowercase() }
        }
        viewModelScope.launch {
            repository.saveContactRecord(record)
            showToast("Contact saved")
        }
    }

    fun toggleFavoriteContact(contact: ContactRecord) {
        val nextFav = !contact.isFavorite
        updateContactInMemory(contact.id) { it.copy(isFavorite = nextFav) }
        viewModelScope.launch {
            repository.updateContactOverride(contact) { it.copy(isFavorite = nextFav) }
        }
    }

    fun setContactAvatarFromUri(contact: ContactRecord, uri: Uri) {
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "c_avatar", maxEdgePx = 640) ?: return@launch
            updateContactInMemory(contact.id) { it.copy(customAvatarFile = saved) }
            repository.updateContactOverride(contact) { it.copy(customAvatarFile = saved) }
            showToast("Updated ${contact.name}'s profile picture")
        }
    }

    fun setContactCallBackgroundFromUri(contact: ContactRecord, uri: Uri) {
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "c_bg", maxEdgePx = 1440) ?: return@launch
            updateContactInMemory(contact.id) { it.copy(customCallBackgroundFile = saved) }
            repository.updateContactOverride(contact) { it.copy(customCallBackgroundFile = saved) }
            showToast("Updated ${contact.name}'s call background")
        }
    }

    fun setContactCallDesign(contact: ContactRecord, designId: String?) {
        updateContactInMemory(contact.id) { it.copy(customCallDesignId = designId) }
        viewModelScope.launch {
            repository.updateContactOverride(contact) { it.copy(customCallDesignId = designId) }
        }
    }

    fun setContactMessageDesign(contact: ContactRecord, designId: String?) {
        updateContactInMemory(contact.id) { it.copy(customMessageDesignId = designId) }
        viewModelScope.launch {
            repository.updateContactOverride(contact) { it.copy(customMessageDesignId = designId) }
        }
    }

    fun setContactDisplayDesign(contact: ContactRecord, designId: String?) {
        updateContactInMemory(contact.id) { it.copy(customContactDisplayDesignId = designId) }
        viewModelScope.launch {
            repository.updateContactOverride(contact) { it.copy(customContactDisplayDesignId = designId) }
        }
    }

    fun deleteContact(contact: ContactRecord) {
        _contacts.update { list ->
            if (contact.isFromDevice) {
                list.map {
                    if (it.id == contact.id) {
                        it.copy(
                            customAvatarFile = null,
                            customCallBackgroundFile = null,
                            customCallDesignId = null,
                            customMessageDesignId = null,
                            customContactDisplayDesignId = null
                        )
                    } else it
                }
            } else {
                list.filterNot { it.id == contact.id }
            }
        }
        viewModelScope.launch {
            repository.deleteLocalContact(contact.id, contact.phoneNumber)
            showToast(if (contact.isFromDevice) "Cleared custom QuHome profile" else "Contact deleted")
        }
    }

    // --- Call Control (Real Telecom + Instant Custom Call Screen Experience) ---

    fun startOutgoingCall(phoneNumber: String, displayName: String? = null, contactId: String? = null) {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) {
            showToast("Enter a number to dial")
            return
        }
        val matched = _contacts.value.firstOrNull {
            (contactId != null && it.id == contactId) ||
                repository.normalizePhoneKey(it.phoneNumber) == repository.normalizePhoneKey(cleaned)
        }
        val resolvedName = displayName?.takeIf { it.isNotBlank() } ?: matched?.name ?: cleaned
        val callId = "call_${UUID.randomUUID().toString().take(8)}"

        val appliedDesignId = matched?.customCallDesignId ?: _suiteState.value.activePhoneDesignId
        viewModelScope.launch {
            repository.appendLocalCallLog(
                CallLogEntry(
                    id = callId,
                    contactId = matched?.id ?: contactId,
                    name = resolvedName,
                    phoneNumber = cleaned,
                    type = CallLogType.OUTGOING,
                    timestamp = System.currentTimeMillis(),
                    appliedDesignId = appliedDesignId
                )
            )
        }

        // If user granted CALL_PHONE and QuHome is default dialer, place real Telecom call
        if (repository.hasPermission(Manifest.permission.CALL_PHONE) && repository.isDefaultDialer()) {
            if (repository.placeSystemCall(cleaned)) {
                return
            }
        } else if (repository.hasPermission(Manifest.permission.CALL_PHONE)) {
            // Place real carrier call AND also show our launcher call screen preview if Telecom doesn't intercept
            val placed = repository.placeSystemCall(cleaned)
            if (placed) return
        }

        // In-launcher custom call screen (e.g. emulator / no SIM / preview mode)
        _localPreviewCall.value = ActiveCallState(
            callId = callId,
            displayName = resolvedName,
            phoneNumber = cleaned,
            contactId = matched?.id ?: contactId,
            phase = ActiveCallPhase.DIALING,
            isLiveTelecomCall = false,
            overrideBackgroundFile = matched?.customCallBackgroundFile,
            overrideAvatarFile = matched?.customAvatarFile,
            overrideDesignId = matched?.customCallDesignId
        )
        viewModelScope.launch {
            delay(2200L)
            _localPreviewCall.update { current ->
                if (current != null && current.callId == callId && current.phase == ActiveCallPhase.DIALING) {
                    current.copy(phase = ActiveCallPhase.ACTIVE, connectedAtMillis = System.currentTimeMillis())
                } else current
            }
        }
    }

    fun triggerIncomingCallPreview(contact: ContactRecord? = null, designIdOverride: String? = null) {
        val target = contact ?: _contacts.value.firstOrNull()
        val displayName = target?.name ?: "Incoming Caller"
        val number = target?.phoneNumber ?: "+1 (555) 234-5678"
        _localPreviewCall.value = ActiveCallState(
            callId = "in_${UUID.randomUUID().toString().take(8)}",
            displayName = displayName,
            phoneNumber = number,
            contactId = target?.id,
            phase = ActiveCallPhase.RINGING_INCOMING,
            isLiveTelecomCall = false,
            overrideBackgroundFile = target?.customCallBackgroundFile,
            overrideAvatarFile = target?.customAvatarFile,
            overrideDesignId = designIdOverride ?: target?.customCallDesignId
        )
    }

    fun answerActiveCall() {
        val current = currentActiveCall() ?: return
        if (current.isLiveTelecomCall) {
            QuietCallBridge.answer()
        } else {
            _localPreviewCall.update { c ->
                c?.copy(phase = ActiveCallPhase.ACTIVE, connectedAtMillis = System.currentTimeMillis())
            }
        }
    }

    fun declineOrEndActiveCall() {
        val current = currentActiveCall() ?: return
        if (current.isLiveTelecomCall) {
            QuietCallBridge.rejectOrDisconnect()
        } else {
            val wasRinging = current.phase == ActiveCallPhase.RINGING_INCOMING
            val duration = current.connectedAtMillis?.let { ((System.currentTimeMillis() - it) / 1000L).toInt().coerceAtLeast(0) } ?: 0
            _localPreviewCall.value = null
            viewModelScope.launch {
                repository.appendLocalCallLog(
                    CallLogEntry(
                        id = "end_${UUID.randomUUID().toString().take(8)}",
                        contactId = current.contactId,
                        name = current.displayName,
                        phoneNumber = current.phoneNumber,
                        type = if (wasRinging) CallLogType.MISSED else CallLogType.INCOMING,
                        timestamp = System.currentTimeMillis(),
                        durationSeconds = duration,
                        appliedDesignId = current.overrideDesignId ?: _suiteState.value.activePhoneDesignId
                    ),
                    isSimulatedPreview = !current.isLiveTelecomCall
                )
            }
        }
    }

    fun deleteCallLog(id: String) {
        viewModelScope.launch {
            repository.deleteLocalCallLog(id)
            showToast("Call log removed")
        }
    }

    fun clearLocalCallLogs() {
        viewModelScope.launch {
            repository.clearAllLocalCallLogs()
            showToast("Local call history cleared")
        }
    }

    fun clearAllLocalInteractionLogs() {
        viewModelScope.launch {
            repository.clearAllLocalInteractionLogs()
            showToast("Private local call & message logs cleared")
        }
    }

    fun toggleCallMute() {
        val current = currentActiveCall() ?: return
        if (current.isLiveTelecomCall) {
            QuietCallBridge.setMuted(!current.isMuted)
        } else {
            _localPreviewCall.update { it?.copy(isMuted = !it.isMuted) }
        }
    }

    fun toggleCallSpeaker() {
        val current = currentActiveCall() ?: return
        if (current.isLiveTelecomCall) {
            QuietCallBridge.setSpeaker(!current.isSpeakerOn)
        } else {
            _localPreviewCall.update { it?.copy(isSpeakerOn = !it.isSpeakerOn) }
        }
    }

    fun toggleCallHold() {
        val current = currentActiveCall() ?: return
        val nextHold = !current.isOnHold
        if (current.isLiveTelecomCall) {
            QuietCallBridge.setHold(nextHold)
        } else {
            _localPreviewCall.update {
                it?.copy(
                    isOnHold = nextHold,
                    phase = if (nextHold) ActiveCallPhase.HOLDING else ActiveCallPhase.ACTIVE
                )
            }
        }
    }

    fun toggleCallRecord() {
        _localPreviewCall.update { it?.copy(isRecording = !it.isRecording) }
    }

    fun toggleCallKeypad() {
        _localPreviewCall.update { it?.copy(isKeypadOpen = !it.isKeypadOpen) }
    }

    fun pressCallDtmf(digit: Char) {
        val current = currentActiveCall() ?: return
        if (current.isLiveTelecomCall) {
            QuietCallBridge.playDtmf(digit)
        }
        _localPreviewCall.update { it?.copy(dtmfDigits = (it.dtmfDigits + digit).takeLast(18)) }
    }

    /**
     * Allows changing the call screen background photo right when a call comes in or is active!
     * Also persists it to the active phone design (and matched contact if present).
     */
    fun updateActiveCallBackgroundFromUri(uri: Uri) {
        val call = currentActiveCall()
        val activeDesignId = call?.overrideDesignId ?: _suiteState.value.activePhoneDesignId
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "call_live_bg", maxEdgePx = 1440)
            if (saved == null) {
                showToast("Could not load photo")
                return@launch
            }
            _localPreviewCall.update { it?.copy(overrideBackgroundFile = saved) }
            updateSuite { s ->
                s.copy(
                    phoneDesigns = s.phoneDesigns.map { d ->
                        if (d.id == activeDesignId) {
                            d.copy(
                                backgroundMode = DesignBackgroundMode.CUSTOM_PHOTO,
                                backgroundImageFile = saved
                            )
                        } else d
                    }
                )
            }
            val matchedContact = call?.contactId?.let { cid -> _contacts.value.firstOrNull { it.id == cid } }
            if (matchedContact != null) {
                updateContactInMemory(matchedContact.id) { it.copy(customCallBackgroundFile = saved) }
                repository.updateContactOverride(matchedContact) { it.copy(customCallBackgroundFile = saved) }
            }
            showToast("Call background updated")
        }
    }

    /**
     * Allows changing the caller profile picture right when a call comes in or is active!
     */
    fun updateActiveCallAvatarFromUri(uri: Uri) {
        val call = currentActiveCall()
        val activeDesignId = call?.overrideDesignId ?: _suiteState.value.activePhoneDesignId
        viewModelScope.launch {
            val saved = repository.savePickedImage(uri, "call_live_avatar", maxEdgePx = 640)
            if (saved == null) {
                showToast("Could not load profile picture")
                return@launch
            }
            _localPreviewCall.update { it?.copy(overrideAvatarFile = saved) }
            val matchedContact = call?.contactId?.let { cid -> _contacts.value.firstOrNull { it.id == cid } }
            if (matchedContact != null) {
                updateContactInMemory(matchedContact.id) { it.copy(customAvatarFile = saved) }
                repository.updateContactOverride(matchedContact) { it.copy(customAvatarFile = saved) }
            } else {
                updateSuite { s ->
                    s.copy(
                        phoneDesigns = s.phoneDesigns.map { d ->
                            if (d.id == activeDesignId) d.copy(defaultCallerAvatarFile = saved) else d
                        }
                    )
                }
            }
            showToast("Caller profile picture updated")
        }
    }

    fun switchActiveCallDesign(designId: String) {
        selectPhoneDesign(designId)
        _localPreviewCall.update { it?.copy(overrideDesignId = designId) }
    }

    fun resolveDesignForCall(call: ActiveCallState): PhoneCallDesign {
        val suite = _suiteState.value
        val overrideId = call.overrideDesignId
        if (!overrideId.isNullOrBlank()) {
            suite.phoneDesigns.firstOrNull { it.id == overrideId }?.let { return it }
        }
        return resolveActivePhoneDesign(suite)
    }

    // --- Messaging Actions ---

    fun sendMessage(address: String, body: String, attachmentTag: String? = null) {
        val cleanAddr = address.trim()
        val cleanBody = body.trim()
        if (cleanAddr.isEmpty() || cleanBody.isEmpty()) return
        val norm = repository.normalizePhoneKey(cleanAddr)
        val matchedContact = _contacts.value.firstOrNull {
            norm.isNotBlank() && repository.normalizePhoneKey(it.phoneNumber) == norm
        }
        val appliedMsgDesignId = matchedContact?.customMessageDesignId ?: _suiteState.value.activeMessagingDesignId
        viewModelScope.launch {
            val (_, sentViaCarrier) = repository.sendSmsAndStore(
                address = cleanAddr,
                body = cleanBody,
                attachmentTag = attachmentTag,
                appliedDesignId = appliedMsgDesignId
            )
            if (sentViaCarrier) {
                showToast("SMS sent")
            }
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch {
            repository.deleteLocalThread(threadId)
            showToast("Conversation deleted")
        }
    }

    // --- All-Rounder Communication Suite: Spam Block, Quick-Decline, Speed Dial, Dual-SIM, Pins, Scheduled SMS ---

    fun isNumberBlocked(rawNumber: String): Boolean {
        val key = repository.normalizePhoneKey(rawNumber)
        return key.isNotBlank() && key in _suiteState.value.blockedNumbers
    }

    fun toggleBlockNumber(rawNumber: String) {
        val key = repository.normalizePhoneKey(rawNumber).ifBlank { rawNumber.trim() }
        if (key.isBlank()) return
        val wasBlocked = key in _suiteState.value.blockedNumbers
        updateSuite { s ->
            val next = if (wasBlocked) s.blockedNumbers - key else s.blockedNumbers + key
            s.copy(blockedNumbers = next)
        }
        showToast(if (wasBlocked) "Unblocked $rawNumber" else "Blocked $rawNumber")
    }

    fun setSilenceUnknownCallers(enabled: Boolean) {
        updateSuite { it.copy(silenceUnknownCallers = enabled) }
        showToast(if (enabled) "Unknown callers silenced" else "Unknown callers allowed")
    }

    fun declineCallWithQuickSms(message: String) {
        val call = currentActiveCall() ?: return
        val targetNumber = call.phoneNumber
        declineOrEndActiveCall()
        if (targetNumber.isNotBlank() && message.isNotBlank()) {
            sendMessage(targetNumber, message)
            showToast("Declined with quick reply")
        }
    }

    fun addQuickDeclineMessage(message: String) {
        val clean = message.trim().take(120)
        if (clean.isBlank()) return
        updateSuite { s ->
            if (s.quickDeclineMessages.any { it.equals(clean, ignoreCase = true) }) s
            else s.copy(quickDeclineMessages = (s.quickDeclineMessages + clean).take(8))
        }
        showToast("Added quick reply")
    }

    fun updateQuickDeclineMessage(index: Int, newMessage: String) {
        val clean = newMessage.trim().take(120)
        if (clean.isBlank()) return
        updateSuite { s ->
            if (index !in s.quickDeclineMessages.indices) s
            else {
                val mutable = s.quickDeclineMessages.toMutableList()
                mutable[index] = clean
                s.copy(quickDeclineMessages = mutable)
            }
        }
        showToast("Updated quick reply")
    }

    fun removeQuickDeclineMessage(index: Int) {
        updateSuite { s ->
            if (index !in s.quickDeclineMessages.indices) s
            else s.copy(quickDeclineMessages = s.quickDeclineMessages.filterIndexed { i, _ -> i != index })
        }
        showToast("Removed quick reply")
    }

    fun resetQuickDeclineMessages() {
        updateSuite { s ->
            s.copy(quickDeclineMessages = CommunicationSuiteState().quickDeclineMessages)
        }
        showToast("Restored default quick replies")
    }

    fun setSpeedDial(digit: Int, phoneNumber: String?) {
        if (digit !in 2..9) return
        val clean = phoneNumber?.trim().orEmpty()
        updateSuite { s ->
            val next = s.speedDialMap.toMutableMap()
            if (clean.isBlank()) next.remove(digit) else next[digit] = clean
            s.copy(speedDialMap = next)
        }
        showToast(if (clean.isBlank()) "Cleared speed dial $digit" else "Assigned speed dial $digit")
    }

    fun setSelectedSimSlot(slot: Int?) {
        updateSuite { it.copy(selectedSimSlot = slot) }
        if (slot != null) showToast("Dialing with SIM ${slot + 1}")
    }

    fun togglePinThread(address: String) {
        val key = repository.normalizePhoneKey(address).ifBlank { address.trim() }
        if (key.isBlank()) return
        val wasPinned = key in _suiteState.value.pinnedThreadAddresses
        updateSuite { s ->
            val next = if (wasPinned) s.pinnedThreadAddresses - key else s.pinnedThreadAddresses + key
            s.copy(pinnedThreadAddresses = next)
        }
        showToast(if (wasPinned) "Conversation unpinned" else "Conversation pinned to top")
    }

    fun scheduleMessage(
        address: String,
        displayName: String,
        body: String,
        scheduledAtMillis: Long
    ) {
        val cleanAddr = address.trim()
        val cleanBody = body.trim()
        if (cleanAddr.isBlank() || cleanBody.isBlank()) return
        val item = ScheduledSmsMessage(
            id = "sched_${UUID.randomUUID().toString().take(8)}",
            address = cleanAddr,
            displayName = displayName.ifBlank { cleanAddr },
            body = cleanBody,
            scheduledAtMillis = scheduledAtMillis,
            simSlot = _suiteState.value.selectedSimSlot
        )
        updateSuite { s ->
            val next = (s.scheduledMessages + item).sortedBy { it.scheduledAtMillis }
            com.example.system.ScheduledSmsAlarmScheduler.syncNextAlarm(getApplication(), next)
            s.copy(scheduledMessages = next)
        }
        showToast("Message scheduled")
    }

    fun cancelScheduledMessage(id: String) {
        updateSuite { s ->
            val next = s.scheduledMessages.filterNot { it.id == id }
            com.example.system.ScheduledSmsAlarmScheduler.syncNextAlarm(getApplication(), next)
            s.copy(scheduledMessages = next)
        }
        showToast("Scheduled message canceled")
    }

    fun sendScheduledMessageNow(id: String) {
        val item = _suiteState.value.scheduledMessages.firstOrNull { it.id == id } ?: return
        updateSuite { s ->
            val next = s.scheduledMessages.filterNot { it.id == id }
            com.example.system.ScheduledSmsAlarmScheduler.syncNextAlarm(getApplication(), next)
            s.copy(scheduledMessages = next)
        }
        sendMessage(item.address, item.body)
    }

    fun saveQuickPostCallNote(summary: PostCallSummary, note: String) {
        val cleanNote = note.trim()
        if (cleanNote.isBlank()) return
        val existing = summary.contactId?.let { id -> _contacts.value.firstOrNull { it.id == id } }
        if (existing != null) {
            saveContact(
                existingId = existing.id,
                name = existing.name,
                phoneNumber = existing.phoneNumber,
                email = existing.email,
                statusNote = cleanNote,
                isFavorite = existing.isFavorite
            )
        } else {
            saveContact(
                existingId = null,
                name = summary.displayName.ifBlank { summary.phoneNumber },
                phoneNumber = summary.phoneNumber,
                email = "",
                statusNote = cleanNote,
                isFavorite = false
            )
        }
    }
}
