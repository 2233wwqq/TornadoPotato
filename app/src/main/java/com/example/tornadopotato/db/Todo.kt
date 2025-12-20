package com.example.tornadopotato.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todos")
data class Todo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val details: String,
    val deadline: Long? = null, // timestamp
    val isRepeating: Boolean = false,
    val repeatDays: String? = null, // "월,화,수"
    val repeatTime: String? = null, // "HH:mm"
    var isCompleted: Boolean = false,
    val userId: String,
    val isFromChat: Boolean = false,
    val chatRoomId: String? = null,
    val chatRoomName: String? = null
)