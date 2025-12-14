package com.example.tornadopotato

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.ChatRoom
import kotlinx.coroutines.launch

class ChatFragment : Fragment() {

    private lateinit var database: AppDatabase
    private lateinit var chatRoomAdapter: ChatRoomAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_chat, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        database = AppDatabase.getDatabase(requireContext())
        
        setupRecyclerView(view)
        observeChatRooms()
    }

    private fun setupRecyclerView(view: View) {
        val recyclerView = view.findViewById<RecyclerView>(R.id.chatListRecyclerView)
        chatRoomAdapter = ChatRoomAdapter { chatRoom ->
            onChatRoomClicked(chatRoom)
        }
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = chatRoomAdapter
            addItemDecoration(DividerItemDecoration(context, DividerItemDecoration.VERTICAL))
        }
    }

    private fun observeChatRooms() {
        database.chatRoomDao().getAllChatRooms().observe(viewLifecycleOwner) { chatRooms ->
            chatRoomAdapter.submitList(chatRooms)
        }
    }

    private fun onChatRoomClicked(chatRoom: ChatRoom) {
        val chatRoomFragment = ChatRoomFragment.newInstance(chatRoom.id, chatRoom.name)
        
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, chatRoomFragment)
            .addToBackStack(null) // 뒤로가기 버튼을 누르면 목록으로 돌아오게 함
            .commit()
    }

    fun showAddChatRoomDialog() {
        val input = EditText(requireContext())
        input.hint = "채팅방 이름"
        
        AlertDialog.Builder(requireContext())
            .setTitle("새 채팅방 만들기")
            .setView(input)
            .setPositiveButton("생성") { _, _ ->
                val roomName = input.text.toString()
                if (roomName.isNotBlank()) {
                    createChatRoom(roomName)
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun createChatRoom(name: String) {
        lifecycleScope.launch {
            val newRoom = ChatRoom(name = name)
            database.chatRoomDao().insert(newRoom)
            Toast.makeText(requireContext(), "$name 채팅방이 생성되었습니다.", Toast.LENGTH_SHORT).show()
        }
    }
}