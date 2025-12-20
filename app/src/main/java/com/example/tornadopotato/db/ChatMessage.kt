package com.example.tornadopotato.db

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatMessage(
    val chatRoomId: String = "",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val senderId: String = "",
    val senderName: String = ""
)
