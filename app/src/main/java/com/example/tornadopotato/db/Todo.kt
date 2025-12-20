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
    val isCompleted: Boolean = false,
    val userId: String,
    val isFromChat: Boolean = false // 이 작업이 채팅에서 왔는지 여부
)