package com.example.tornadopotato

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.ChatMessage
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class ChatRoomFragment : Fragment() {

    private var chatRoomId: String = ""
    private var chatRoomName: String = ""
    private lateinit var messagesRef: DatabaseReference
    private lateinit var chatMessageAdapter: ChatMessageAdapter
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            chatRoomId = it.getString(ARG_CHAT_ROOM_ID) ?: ""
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

        messagesRef = Firebase.database.reference.child("chat_messages").child(chatRoomId)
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
                stackFromEnd = true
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
        val newMessage = ChatMessage(
            chatRoomId = chatRoomId,
            content = content,
            senderId = "me"
        )
        messagesRef.push().setValue(newMessage)
    }

    private fun observeMessages() {
        messagesRef.addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val message = snapshot.getValue(ChatMessage::class.java)
                if (message != null) {
                    val currentList = chatMessageAdapter.currentList.toMutableList()
                    currentList.add(message)
                    chatMessageAdapter.submitList(currentList) {
                        recyclerView.scrollToPosition(currentList.size - 1)
                    }
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onChildRemoved(snapshot: DataSnapshot) {}

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Failed to load messages.", Toast.LENGTH_SHORT).show()
            }
        })
    }

    companion object {
        private const val ARG_CHAT_ROOM_ID = "chat_room_id"
        private const val ARG_CHAT_ROOM_NAME = "chat_room_name"

        @JvmStatic
        fun newInstance(chatRoomId: String, chatRoomName: String) =
            ChatRoomFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_CHAT_ROOM_ID, chatRoomId)
                    putString(ARG_CHAT_ROOM_NAME, chatRoomName)
                }
            }
    }
}