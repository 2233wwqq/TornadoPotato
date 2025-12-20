package com.example.tornadopotato.db

import com.google.firebase.database.Exclude
import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatRoom(
    var name: String = "",
    var lastMessage: String = "",
    var lastMessageTime: Long = 0,
    var participants: Map<String, Boolean> = emptyMap()
) {
    @Exclude
    var id: String? = null
}
