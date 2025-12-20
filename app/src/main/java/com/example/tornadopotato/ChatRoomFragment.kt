package com.example.tornadopotato

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.GravityCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.ChatMessage
import com.example.tornadopotato.models.ChatTask
import com.example.tornadopotato.models.Friend
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class ChatRoomFragment : Fragment(), NavigationView.OnNavigationItemSelectedListener {

    private var chatRoomId: String = ""
    private var chatRoomName: String = ""
    private lateinit var messagesRef: DatabaseReference
    private var messagesListener: ChildEventListener? = null
    private lateinit var friendsRef: DatabaseReference
    private lateinit var chatRoomRef: DatabaseReference
    private lateinit var chatTasksRef: DatabaseReference
    private lateinit var chatMessageAdapter: ChatMessageAdapter
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private var currentUser: FirebaseUser? = null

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

        currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "Please log in.", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }

        val database = Firebase.database.reference
        drawerLayout = view.findViewById(R.id.drawer_layout)
        navView = view.findViewById(R.id.nav_view)
        chatRoomRef = database.child("chat_rooms").child(chatRoomId)
        messagesRef = database.child("chat_messages").child(chatRoomId)
        chatTasksRef = database.child("chat-tasks").child(chatRoomId)
        friendsRef = database.child("friends").child(currentUser!!.uid)
        (activity as? MainActivity)?.changeToolbarTitle(chatRoomName)

        messageInput = view.findViewById(R.id.messageInput)
        sendButton = view.findViewById(R.id.sendButton)
        recyclerView = view.findViewById(R.id.chatRecyclerView)

        setupMenu()
        setupRecyclerView()
        setupMessageInput()
        observeMessages()
        navView.setNavigationItemSelectedListener(this)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        messagesListener?.let {
            messagesRef.removeEventListener(it)
        }
    }

    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.chat_room_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_open_drawer -> {
                        drawerLayout.openDrawer(GravityCompat.END)
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun setupRecyclerView() {
        chatMessageAdapter = ChatMessageAdapter(currentUser!!.uid)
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
        val user = currentUser ?: return
        val newMessage = ChatMessage(
            chatRoomId = chatRoomId,
            content = content,
            senderId = user.uid,
            senderName = user.displayName ?: "Anonymous"
        )
        messagesRef.push().setValue(newMessage)
    }

    private fun observeMessages() {
        val messageList = mutableListOf<ChatMessage>()
        messagesListener = messagesRef.addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val message = snapshot.getValue(ChatMessage::class.java)
                if (message != null) {
                    messageList.add(message)
                    chatMessageAdapter.submitList(messageList.toList()) {
                        recyclerView.scrollToPosition(messageList.size - 1)
                    }
                }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                if (context != null) {
                    Log.w("ChatRoomFragment", "Failed to load messages: ${error.message}")
                }
            }
        })
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_invite_user -> showInviteFriendDialog()
            R.id.nav_view_participants -> showParticipantsDialog()
            R.id.nav_add_task -> showAddChatTaskDialog()
            R.id.nav_leave_room -> showLeaveRoomConfirmationDialog()
        }
        drawerLayout.closeDrawer(GravityCompat.END)
        return true
    }

    private fun showInviteFriendDialog() {
        friendsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val friends = snapshot.children.mapNotNull { 
                    Friend(it.getValue(String::class.java)).apply { uid = it.key } 
                }

                if (friends.isEmpty()) {
                    Toast.makeText(requireContext(), "You have no friends to invite.", Toast.LENGTH_SHORT).show()
                    return
                }

                val friendNicknames = friends.map { it.nickname }.toTypedArray()
                val selectedFriends = mutableListOf<String>()

                AlertDialog.Builder(requireContext())
                    .setTitle("Invite Friend")
                    .setMultiChoiceItems(friendNicknames, null) { _, which, isChecked ->
                        friends[which].uid?.let {
                            if (isChecked) selectedFriends.add(it) else selectedFriends.remove(it)
                        }
                    }
                    .setPositiveButton("Invite") { _, _ ->
                        if (selectedFriends.isNotEmpty()) inviteFriends(selectedFriends)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("ChatRoomFragment", "Failed to load friends: ${error.message}")
            }
        })
    }

    private fun inviteFriends(friendUids: List<String>) {
        val childUpdates = mutableMapOf<String, Any>()
        friendUids.forEach {
            childUpdates["/chat_rooms/$chatRoomId/participants/$it"] = true
            childUpdates["/user-chats/$it/$chatRoomId"] = true
        }

        Firebase.database.reference.updateChildren(childUpdates)
            .addOnSuccessListener { Toast.makeText(requireContext(), "Invitation sent!", Toast.LENGTH_SHORT).show() }
            .addOnFailureListener { Toast.makeText(requireContext(), "Failed to send invitation.", Toast.LENGTH_SHORT).show() }
    }

    private fun showParticipantsDialog() {
        chatRoomRef.child("participants").addListenerForSingleValueEvent(object: ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val participantUids = snapshot.children.mapNotNull { it.key }
                val usersRef = Firebase.database.reference.child("users")
                val participantNicknames = mutableListOf<String>()

                if (participantUids.isEmpty()) {
                    displayParticipants(emptyList())
                    return
                }

                var participantsToFetch = participantUids.size

                participantUids.forEach { uid ->
                    usersRef.child(uid).child("nickname").addListenerForSingleValueEvent(object: ValueEventListener {
                        override fun onDataChange(nicknameSnapshot: DataSnapshot) {
                            val nickname = nicknameSnapshot.getValue(String::class.java)
                            if(nickname != null) {
                                participantNicknames.add(nickname)
                            } else {
                                Log.w("ChatRoomFragment", "Nickname not found for user: $uid. This could be a data issue or a permissions problem.")
                                participantNicknames.add("$uid (Unknown)") // Add a placeholder
                            }

                            participantsToFetch--
                            if (participantsToFetch == 0) {
                                displayParticipants(participantNicknames)
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {
                            Log.e("ChatRoomFragment", "Error fetching nickname for $uid: ${error.message}")
                            participantNicknames.add("$uid (Permission Denied)") // Add a placeholder to show which user failed

                            participantsToFetch--
                            if (participantsToFetch == 0) {
                                displayParticipants(participantNicknames)
                            }
                        }
                    })
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("ChatRoomFragment", "Failed to load participants list: ${error.message}")
                if (context != null) {
                    Toast.makeText(requireContext(), "Failed to load participants.", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun displayParticipants(nicknames: List<String>) {
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, nicknames)
        AlertDialog.Builder(requireContext())
            .setTitle("Participants")
            .setAdapter(adapter, null)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showLeaveRoomConfirmationDialog(){
        AlertDialog.Builder(requireContext())
            .setTitle("Leave Chat Room")
            .setMessage("Are you sure you want to leave this room?")
            .setPositiveButton("Leave") { _, _ -> leaveChatRoom() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun leaveChatRoom(){
        val user = currentUser ?: return
        val currentUid = user.uid

        val childUpdates = mutableMapOf<String, Any?>()
        childUpdates["/chat_rooms/$chatRoomId/participants/$currentUid"] = null
        childUpdates["/user-chats/$currentUid/$chatRoomId"] = null

        Firebase.database.reference.updateChildren(childUpdates)
            .addOnSuccessListener { 
                if (context != null) {
                    Toast.makeText(requireContext(), "You have left the room.", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
            }
            .addOnFailureListener { 
                 if (context != null) {
                    Toast.makeText(requireContext(), "Failed to leave the room.", Toast.LENGTH_SHORT).show()
                 } 
            }
    }
    
    private fun showAddChatTaskDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_chat_task, null)
        val taskNameInput = dialogView.findViewById<EditText>(R.id.task_name_input)

        AlertDialog.Builder(requireContext())
            .setTitle("Add New Task")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val taskName = taskNameInput.text.toString()
                if (taskName.isNotBlank()) {
                    createChatTask(taskName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createChatTask(taskName: String) {
        val user = currentUser ?: return
        val newTask = ChatTask(
            name = taskName,
            createdBy = user.uid
        )

        chatTasksRef.push().setValue(newTask)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Task added successfully.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to add task.", Toast.LENGTH_SHORT).show()
            }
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
