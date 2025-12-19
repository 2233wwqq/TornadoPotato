package com.example.tornadopotato.db

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

object CurrentUser {
    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    fun login(user: User) {
        _user.postValue(user)
    }

    fun logout() {
        _user.postValue(null)
    }

    fun isLoggedIn(): Boolean = _user.value != null
}