package com.example.tornadopotato.db

import com.google.firebase.database.Exclude
import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatRoom(
    var name: String = "",
    var lastMessage: String = "",
    var userId: String = ""
) {
    @Exclude
    var id: String? = null
}