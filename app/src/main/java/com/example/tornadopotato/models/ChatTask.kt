package com.example.tornadopotato.models

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatTask(
    val name: String = "",
    val createdBy: String = "", // UID of the user who created the task
    val timestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false
)