package com.example.tornadopotato.models

import com.google.firebase.database.Exclude
import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatTask(
    var id: String = "",
    val name: String = "",
    val createdBy: String = "", // 할 일을 생성한 사람의 UID
    var assignedTo: String = "", // 할 일을 할당받은 사람의 UID (비어있으면 미지정)
    var assignedToName: String = "", // 할당받은 사람의 닉네임
    val timestamp: Long = System.currentTimeMillis(),
    var isCompleted: Boolean = false
) {
    @Exclude
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "name" to name,
            "createdBy" to createdBy,
            "assignedTo" to assignedTo,
            "assignedToName" to assignedToName,
            "timestamp" to timestamp,
            "isCompleted" to isCompleted
        )
    }
}