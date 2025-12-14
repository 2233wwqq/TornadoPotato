package com.example.tornadopotato

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var titleView: TextView
    private lateinit var addButton: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        titleView = findViewById(R.id.toolbarTitle)
        addButton = findViewById(R.id.addButton)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        // 초기 화면 설정 (FriendFragment)
        if (savedInstanceState == null) {
            replaceFragment(FriendFragment())
            changeToolbarTitle(getString(R.string.title_friend))
            updateAddButtonVisibility(false)
        }

        addButton.setOnClickListener {
            // 현재 ChatFragment가 떠있다면 다이얼로그 호출
            val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            if (currentFragment is ChatFragment) {
                currentFragment.showAddChatRoomDialog()
            }
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_friend -> {
                    replaceFragment(FriendFragment())
                    changeToolbarTitle(getString(R.string.title_friend))
                    updateAddButtonVisibility(false)
                    true
                }
                R.id.nav_chat -> {
                    replaceFragment(ChatFragment())
                    changeToolbarTitle(getString(R.string.title_chat))
                    updateAddButtonVisibility(true)
                    true
                }
                R.id.nav_todo -> {
                    replaceFragment(TodoFragment())
                    changeToolbarTitle(getString(R.string.title_todo))
                    updateAddButtonVisibility(false)
                    true
                }
                R.id.nav_setting -> {
                    replaceFragment(SettingFragment())
                    changeToolbarTitle(getString(R.string.title_setting))
                    updateAddButtonVisibility(false)
                    true
                }
                else -> false
            }
        }
    }

    fun changeToolbarTitle(title: String) {
        titleView.text = title
    }
    
    private fun updateAddButtonVisibility(isVisible: Boolean) {
        addButton.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}