package com.example.tornadopotato.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todos")
data class Todo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val details: String,
    val deadline: Long?,
    val isRepeating: Boolean,
    val repeatDays: String?,
    val repeatTime: Boolean?,
    val isCompleted: Boolean = false,
    val userId: Int
)