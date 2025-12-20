package com.example.tornadopotato.db

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatMessage(
    val chatRoomId: String = "",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val senderId: String = "me" // 나중을 위해 추가 (현재는 모두 \"me\")
)
