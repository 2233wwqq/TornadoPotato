package com.example.tornadopotato.models

import com.example.tornadopotato.db.Todo
import com.google.firebase.database.Exclude
import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatTask(
    var id: String = "",
    val name: String = "",
    val details: String = "",
    val createdBy: String = "",
    var assignedTo: String = "",
    var assignedToName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    var isCompleted: Boolean = false,
    var deadline: Long? = null,
    var isRepeating: Boolean = false,
    var repeatDays: String? = null,
    var repeatTime: String? = null
) {
    @Exclude
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "name" to name,
            "details" to details,
            "createdBy" to createdBy,
            "assignedTo" to assignedTo,
            "assignedToName" to assignedToName,
            "timestamp" to timestamp,
            "isCompleted" to isCompleted,
            "deadline" to deadline,
            "isRepeating" to isRepeating,
            "repeatDays" to repeatDays,
            "repeatTime" to repeatTime
        )
    }

    fun toTodo(chatRoomId: String, chatRoomName: String): Todo {
        return Todo(
            name = this.name,
            details = this.details,
            deadline = this.deadline,
            isRepeating = this.isRepeating,
            repeatDays = this.repeatDays,
            repeatTime = this.repeatTime,
            userId = this.assignedTo,
            isCompleted = this.isCompleted,
            isFromChat = true,
            chatRoomId = chatRoomId,
            chatRoomName = chatRoomName
        )
    }
}