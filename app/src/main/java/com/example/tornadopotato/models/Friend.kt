package com.example.tornadopotato.models

import com.google.firebase.database.Exclude

data class Friend(
    var nickname: String? = null
) {
    @Exclude
    var uid: String? = null
}