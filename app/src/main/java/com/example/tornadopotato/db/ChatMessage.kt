package com.example.tornadopotato.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatRoom::class,
            parentColumns = ["id"],
            childColumns = ["chatRoomId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["chatRoomId"])]
)
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chatRoomId: Int,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val senderId: String = "me" // 나중을 위해 추가 (현재는 모두 "me")
)