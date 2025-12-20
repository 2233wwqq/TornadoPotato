package com.example.tornadopotato

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.ChatRoom
import com.example.tornadopotato.db.CurrentUser
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class ChatFragment : Fragment() {

    private lateinit var chatRoomsRef: DatabaseReference
    private lateinit var userChatsRef: DatabaseReference
    private lateinit var chatRoomAdapter: ChatRoomAdapter
    private var userChatsListener: ChildEventListener? = null
    private var currentUserId: String? = null
    private val chatRoomListeners = mutableMapOf<String, ValueEventListener>()
    private val chatRoomData = mutableMapOf<String, ChatRoom>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_chat, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val database = Firebase.database.reference
        chatRoomsRef = database.child("chat_rooms")
        userChatsRef = database.child("user-chats")

        setupMenu()
        setupRecyclerView(view)
        observeUser()
    }

    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.chat_fragment_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_add_chat_room -> {
                        showAddChatRoomDialog()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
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
            removeUserChatsListener()
            currentUserId = user?.uid
            if (user != null) {
                observeChatRooms(user.uid)
            } else {
                chatRoomData.clear()
                updateChatRoomList()
            }
        }
    }

    private fun observeChatRooms(userId: String) {
        userChatsListener = userChatsRef.child(userId).addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val roomId = snapshot.key ?: return

                val roomListener = chatRoomsRef.child(roomId).addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(roomSnapshot: DataSnapshot) {
                        val room = roomSnapshot.getValue(ChatRoom::class.java)
                        if (room != null) {
                            room.id = roomSnapshot.key
                            chatRoomData[roomId] = room
                        } else {
                            chatRoomData.remove(roomId)
                        }
                        updateChatRoomList()
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.w("ChatFragment", "Listen failed for room $roomId: ${error.message}")
                    }
                })
                chatRoomListeners[roomId] = roomListener
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val roomId = snapshot.key ?: return

                chatRoomListeners[roomId]?.let {
                    chatRoomsRef.child(roomId).removeEventListener(it)
                }
                chatRoomListeners.remove(roomId)

                chatRoomData.remove(roomId)
                updateChatRoomList()
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
                Log.w("ChatFragment", "Failed to observe user chats: ${error.message}")
            }
        })
    }

    private fun updateChatRoomList() {
        val sortedList = chatRoomData.values.toMutableList().sortedByDescending { it.lastMessageTime }
        chatRoomAdapter.submitList(sortedList)
    }

    private fun removeUserChatsListener() {
        userChatsListener?.let { listener ->
            currentUserId?.let { uid ->
                userChatsRef.child(uid).removeEventListener(listener)
            }
        }
        userChatsListener = null

        chatRoomListeners.forEach { (roomId, listener) ->
            chatRoomsRef.child(roomId).removeEventListener(listener)
        }
        chatRoomListeners.clear()

        chatRoomData.clear()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        removeUserChatsListener()
    }

    private fun onChatRoomClicked(chatRoom: ChatRoom) {
        chatRoom.id?.let {
            val chatRoomFragment = ChatRoomFragment.newInstance(it, chatRoom.name)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, chatRoomFragment)
                .addToBackStack(null)
                .commit()
        }
    }

    private fun showAddChatRoomDialog() {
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
                    createChatRoom(roomName, user)
                }
            }
            .setNegativeButton(getString(R.string.dialog_cancel_button), null)
            .show()
    }

    private fun createChatRoom(name: String, user: FirebaseUser) {
        val newRoomKey = chatRoomsRef.push().key ?: return

        val participants = mapOf(user.uid to true)
        val newRoom = ChatRoom(
            name = name,
            participants = participants,
            lastMessageTime = System.currentTimeMillis()
        )

        val childUpdates = hashMapOf<String, Any>(
            "/chat_rooms/$newRoomKey" to newRoom,
            "/user-chats/${user.uid}/$newRoomKey" to true
        )

        Firebase.database.reference.updateChildren(childUpdates)
            .addOnSuccessListener {
                if (context != null) {
                    val message = getString(R.string.chat_room_created_toast, name)
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Log.w("ChatFragment", "Failed to create chat room", e)
            }
    }
}
