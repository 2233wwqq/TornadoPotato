package com.example.tornadopotato.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_rooms")
data class ChatRoom(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val lastMessage: String = "",
    val timestamp: Long = System.currentTimeMillis()
)