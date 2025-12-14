package com.example.tornadopotato

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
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
    private lateinit var addButton: ImageButton
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var toolbar: Toolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false) // 기본 타이틀 숨김

        titleView = findViewById(R.id.toolbarTitle)
        addButton = findViewById(R.id.addButton)
        bottomNav = findViewById(R.id.bottom_navigation)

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
            // 백스택 초기화 (탭 전환 시 이전 프래그먼트 기록 삭제)
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            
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

        // 백스택 변경 리스너 (채팅방 진입/복귀 시 UI 처리)
        supportFragmentManager.addOnBackStackChangedListener {
            val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            if (currentFragment is ChatRoomFragment) {
                // 채팅방에 들어왔을 때
                bottomNav.visibility = View.GONE
                addButton.visibility = View.GONE
                supportActionBar?.setDisplayHomeAsUpEnabled(true) // 뒤로가기 화살표 표시
            } else {
                // 목록으로 돌아왔을 때
                bottomNav.visibility = View.VISIBLE
                supportActionBar?.setDisplayHomeAsUpEnabled(false) // 뒤로가기 화살표 숨김
                
                // 현재 탭에 맞는 상태 복구
                when (bottomNav.selectedItemId) {
                    R.id.nav_chat -> {
                        changeToolbarTitle(getString(R.string.title_chat))
                        updateAddButtonVisibility(true)
                    }
                    // 다른 탭일 경우도 필요 시 추가
                    R.id.nav_friend -> changeToolbarTitle(getString(R.string.title_friend))
                    R.id.nav_todo -> changeToolbarTitle(getString(R.string.title_todo))
                    R.id.nav_setting -> changeToolbarTitle(getString(R.string.title_setting))
                }
            }
        }

        // 뒤로가기 처리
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
    
    private fun updateAddButtonVisibility(isVisible: Boolean) {
        addButton.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}