package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CallLogEntry
import com.example.model.CallLogType
import com.example.model.ChatMessage

@Entity(
    tableName = "call_interaction_logs",
    indices = [Index(value = ["timestamp"]), Index(value = ["phoneNumber"])]
)
data class CallInteractionLogEntity(
    @PrimaryKey
    val id: String,
    val contactId: String? = null,
    val displayName: String,
    val phoneNumber: String,
    val callType: String,
    val timestamp: Long,
    val durationSeconds: Int = 0,
    val appliedDesignId: String? = null,
    val isSimulatedPreview: Boolean = false
) {
    fun toModel(): CallLogEntry = CallLogEntry(
        id = id,
        contactId = contactId,
        name = displayName,
        phoneNumber = phoneNumber,
        type = CallLogType.entries.firstOrNull { it.name == callType } ?: CallLogType.OUTGOING,
        timestamp = timestamp,
        durationSeconds = durationSeconds,
        isFromDevice = false,
        appliedDesignId = appliedDesignId
    )

    companion object {
        fun fromModel(entry: CallLogEntry, isSimulatedPreview: Boolean = false): CallInteractionLogEntity =
            CallInteractionLogEntity(
                id = entry.id,
                contactId = entry.contactId,
                displayName = entry.name,
                phoneNumber = entry.phoneNumber,
                callType = entry.type.name,
                timestamp = entry.timestamp,
                durationSeconds = entry.durationSeconds,
                appliedDesignId = entry.appliedDesignId,
                isSimulatedPreview = isSimulatedPreview
            )
    }
}

@Entity(
    tableName = "message_interaction_logs",
    indices = [Index(value = ["threadId"]), Index(value = ["timestamp"])]
)
data class MessageInteractionLogEntity(
    @PrimaryKey
    val id: String,
    val threadId: String,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val attachmentTag: String? = null,
    val appliedDesignId: String? = null
) {
    fun toModel(): ChatMessage = ChatMessage(
        id = id,
        threadId = threadId,
        address = address,
        body = body,
        timestamp = timestamp,
        isIncoming = isIncoming,
        isFromDeviceSms = false,
        attachmentTag = attachmentTag
    )

    companion object {
        fun fromModel(msg: ChatMessage, appliedDesignId: String? = null): MessageInteractionLogEntity =
            MessageInteractionLogEntity(
                id = msg.id,
                threadId = msg.threadId,
                address = msg.address,
                body = msg.body,
                timestamp = msg.timestamp,
                isIncoming = msg.isIncoming,
                attachmentTag = msg.attachmentTag,
                appliedDesignId = appliedDesignId
            )
    }
}
