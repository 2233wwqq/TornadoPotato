package com.example.tornadopotato.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val userid: Int = 0,
    val id: String,
    val pass: String,
    val name: String
)