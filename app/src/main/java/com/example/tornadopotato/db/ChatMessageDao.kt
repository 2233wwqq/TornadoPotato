package com.example.tornadopotato.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE chatRoomId = :chatRoomId ORDER BY timestamp ASC")
    fun getMessagesByChatRoomId(chatRoomId: Int): LiveData<List<ChatMessage>>

    @Insert
    suspend fun insert(chatMessage: ChatMessage)
}