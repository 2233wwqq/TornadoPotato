package com.example.tornadopotato

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var titleView: TextView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var toolbar: Toolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        titleView = findViewById(R.id.toolbarTitle)
        bottomNav = findViewById(R.id.bottom_navigation)

        if (savedInstanceState == null) {
            replaceFragment(FriendFragment())
            changeToolbarTitle(getString(R.string.title_friend))
        }

        bottomNav.setOnItemSelectedListener { item ->
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            
            when (item.itemId) {
                R.id.nav_friend -> {
                    replaceFragment(FriendFragment())
                    changeToolbarTitle(getString(R.string.title_friend))
                    true
                }
                R.id.nav_chat -> {
                    replaceFragment(ChatFragment())
                    changeToolbarTitle(getString(R.string.title_chat))
                    true
                }
                R.id.nav_todo -> {
                    replaceFragment(TodoFragment())
                    changeToolbarTitle(getString(R.string.title_todo))
                    true
                }
                R.id.nav_setting -> {
                    replaceFragment(SettingFragment())
                    changeToolbarTitle(getString(R.string.title_setting))
                    true
                }
                else -> false
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            if (currentFragment is ChatRoomFragment) {
                bottomNav.visibility = View.GONE
                supportActionBar?.setDisplayHomeAsUpEnabled(true)
            } else {
                bottomNav.visibility = View.VISIBLE
                supportActionBar?.setDisplayHomeAsUpEnabled(false)
                
                when (bottomNav.selectedItemId) {
                    R.id.nav_chat -> changeToolbarTitle(getString(R.string.title_chat))
                    R.id.nav_friend -> changeToolbarTitle(getString(R.string.title_friend))
                    R.id.nav_todo -> changeToolbarTitle(getString(R.string.title_todo))
                    R.id.nav_setting -> changeToolbarTitle(getString(R.string.title_setting))
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    fun changeToolbarTitle(title: String) {
        titleView.text = title
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}