package com.example.tornadopotato.models

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class UserInfo(
    val email: String? = null,
    val nickname: String? = null
)