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
import com.example.tornadopotato.db.CurrentUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch

class ChatFragment : Fragment() {

    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private lateinit var chatRoomAdapter: ChatRoomAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_chat, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView(view)
        observeUser()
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

    private fun observeUser() {
        CurrentUser.user.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                observeChatRooms(user.uid)
            } else {
                chatRoomAdapter.submitList(emptyList())
            }
        }
    }

    private fun observeChatRooms(userId: String) {
        database.chatRoomDao().getAllChatRooms(userId).observe(viewLifecycleOwner) { chatRooms ->
            chatRoomAdapter.submitList(chatRooms)
        }
    }

    private fun onChatRoomClicked(chatRoom: ChatRoom) {
        val message = getString(R.string.chat_room_enter_toast, chatRoom.name)
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        
        val chatRoomFragment = ChatRoomFragment.newInstance(chatRoom.id, chatRoom.name)
        
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, chatRoomFragment)
            .addToBackStack(null)
            .commit()
    }

    fun showAddChatRoomDialog() {
        val user = Firebase.auth.currentUser
        if (user == null) {
            Toast.makeText(requireContext(), "Please log in to create a chat room", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(requireContext())
        input.hint = getString(R.string.dialog_chat_name_hint)
        
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.dialog_create_chat_title))
            .setView(input)
            .setPositiveButton(getString(R.string.dialog_create_button)) { _, _ ->
                val roomName = input.text.toString()
                if (roomName.isNotBlank()) {
                    createChatRoom(roomName, user.uid)
                }
            }
            .setNegativeButton(getString(R.string.dialog_cancel_button), null)
            .show()
    }

    private fun createChatRoom(name: String, userId: String) {
        lifecycleScope.launch {
            val newRoom = ChatRoom(name = name, userId = userId)
            database.chatRoomDao().insert(newRoom)
            val message = getString(R.string.chat_room_created_toast, name)
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }
}