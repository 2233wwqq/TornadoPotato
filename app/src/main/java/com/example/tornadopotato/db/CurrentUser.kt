package com.example.tornadopotato.db

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

object CurrentUser {
    private val auth = FirebaseAuth.getInstance()
    private val _user = MutableLiveData<FirebaseUser?>()
    val user: LiveData<FirebaseUser?> = _user

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _user.postValue(firebaseAuth.currentUser)
    }

    init {
        auth.addAuthStateListener(authStateListener)
        // Set initial value
        _user.postValue(auth.currentUser)
    }

    fun isLoggedIn(): Boolean = auth.currentUser != null
}