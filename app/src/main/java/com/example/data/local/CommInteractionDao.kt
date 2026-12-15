package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CommInteractionDao {

    @Query("SELECT * FROM call_interaction_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeCallLogs(): Flow<List<CallInteractionLogEntity>>

    @Query("SELECT * FROM call_interaction_logs ORDER BY timestamp DESC LIMIT 200")
    suspend fun getAllCallLogsOnce(): List<CallInteractionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(entry: CallInteractionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLogs(entries: List<CallInteractionLogEntity>)

    @Query("DELETE FROM call_interaction_logs WHERE id = :id")
    suspend fun deleteCallLogById(id: String)

    @Query("DELETE FROM call_interaction_logs")
    suspend fun clearAllCallLogs()

    @Query("SELECT * FROM message_interaction_logs ORDER BY timestamp ASC")
    fun observeMessageLogs(): Flow<List<MessageInteractionLogEntity>>

    @Query("SELECT * FROM message_interaction_logs ORDER BY timestamp ASC")
    suspend fun getAllMessageLogsOnce(): List<MessageInteractionLogEntity>

    @Query("SELECT * FROM message_interaction_logs WHERE threadId = :threadId ORDER BY timestamp ASC")
    fun observeMessagesForThread(threadId: String): Flow<List<MessageInteractionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessageLog(message: MessageInteractionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessageLogs(messages: List<MessageInteractionLogEntity>)

    @Query("DELETE FROM message_interaction_logs WHERE threadId = :threadId")
    suspend fun deleteMessagesForThread(threadId: String)

    @Query("DELETE FROM message_interaction_logs")
    suspend fun clearAllMessageLogs()
}
