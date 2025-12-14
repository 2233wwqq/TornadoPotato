package com.example.tornadopotato

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.ChatMessage
import kotlinx.coroutines.launch

class ChatRoomFragment : Fragment() {

    private var chatRoomId: Int = 0
    private var chatRoomName: String = ""
    private lateinit var database: AppDatabase
    private lateinit var chatMessageAdapter: ChatMessageAdapter
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            chatRoomId = it.getInt(ARG_CHAT_ROOM_ID)
            chatRoomName = it.getString(ARG_CHAT_ROOM_NAME) ?: ""
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_chat_room, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        database = AppDatabase.getDatabase(requireContext())
        (activity as? MainActivity)?.changeToolbarTitle(chatRoomName)

        messageInput = view.findViewById(R.id.messageInput)
        sendButton = view.findViewById(R.id.sendButton)
        recyclerView = view.findViewById(R.id.chatRecyclerView)

        setupRecyclerView()
        setupMessageInput()
        observeMessages()
    }

    private fun setupRecyclerView() {
        chatMessageAdapter = ChatMessageAdapter()
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context).apply {
                stackFromEnd = true // 키보드가 올라오면 마지막 메시지부터 보이게 함
            }
            adapter = chatMessageAdapter
        }
    }

    private fun setupMessageInput() {
        sendButton.setOnClickListener {
            val content = messageInput.text.toString()
            if (content.isNotBlank()) {
                sendMessage(content)
                messageInput.text.clear()
            }
        }
    }

    private fun sendMessage(content: String) {
        lifecycleScope.launch {
            val newMessage = ChatMessage(
                chatRoomId = chatRoomId,
                content = content,
                senderId = "me"
            )
            database.chatMessageDao().insert(newMessage)
        }
    }

    private fun observeMessages() {
        database.chatMessageDao().getMessagesByChatRoomId(chatRoomId).observe(viewLifecycleOwner) { messages ->
            chatMessageAdapter.submitList(messages) {
                // 새 메시지가 오면 스크롤을 맨 아래로 이동
                if (messages.isNotEmpty()) {
                    recyclerView.scrollToPosition(messages.size - 1)
                }
            }
        }
    }

    companion object {
        private const val ARG_CHAT_ROOM_ID = "chat_room_id"
        private const val ARG_CHAT_ROOM_NAME = "chat_room_name"

        @JvmStatic
        fun newInstance(chatRoomId: Int, chatRoomName: String) =
            ChatRoomFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_CHAT_ROOM_ID, chatRoomId)
                    putString(ARG_CHAT_ROOM_NAME, chatRoomName)
                }
            }
    }
}