package com.example.tornadopotato.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ChatRoomDao {
    @Query("SELECT * FROM chat_rooms ORDER BY timestamp DESC")
    fun getAllChatRooms(): LiveData<List<ChatRoom>>

    @Insert
    suspend fun insert(chatRoom: ChatRoom)
}