package com.example.tornadopotato

import android.os.Bundle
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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.models.Friend
import com.example.tornadopotato.models.UserInfo
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class FriendFragment : Fragment() {

    private lateinit var friendAdapter: FriendAdapter
    private lateinit var usersRef: DatabaseReference
    private lateinit var friendsRef: DatabaseReference
    private var friendsListener: ValueEventListener? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        usersRef = Firebase.database.reference.child("users")
        return inflater.inflate(R.layout.fragment_friend, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMenu()
        setupRecyclerView(view)

        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "Please log in to see friends", Toast.LENGTH_SHORT).show()
            return
        }
        friendsRef = Firebase.database.reference.child("friends").child(currentUser.uid)
        observeFriends()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        friendsListener?.let {
            friendsRef.removeEventListener(it)
        }
    }

    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.friend_fragment_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_add_friend -> {
                        showAddFriendDialog()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun setupRecyclerView(view: View) {
        val recyclerView: RecyclerView = view.findViewById(R.id.friend_recycler_view)
        friendAdapter = FriendAdapter()
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = friendAdapter
        }
    }

    private fun showAddFriendDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.add_friend, null)
        val emailInput = dialogView.findViewById<EditText>(R.id.friend_email_input)

        AlertDialog.Builder(requireContext())
            .setTitle("Add Friend")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val email = emailInput.text.toString()
                if (email.isNotBlank()) {
                    findUserAndAddFriend(email)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun findUserAndAddFriend(email: String) {
        usersRef.orderByChild("email").equalTo(email).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    for (userSnapshot in snapshot.children) {
                        val friendUid = userSnapshot.key
                        val friendInfo = userSnapshot.getValue(UserInfo::class.java)
                        if (friendUid != null && friendInfo != null) {
                            friendsRef.child(friendUid).setValue(friendInfo.nickname) // Store nickname for easy access
                                .addOnSuccessListener {
                                    if (isAdded) { // Check if fragment is still added
                                        Toast.makeText(requireContext(), "${friendInfo.nickname} added as a friend.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        }
                    }
                } else {
                    if (isAdded) {
                        Toast.makeText(requireContext(), "User not found.", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Failed to find user.", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun observeFriends() {
        friendsListener = friendsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val friendList = mutableListOf<Friend>()
                for (friendSnapshot in snapshot.children) {
                    val friendUid = friendSnapshot.key
                    val friendNickname = friendSnapshot.getValue(String::class.java)
                    if (friendUid != null && friendNickname != null) {
                        val friend = Friend(friendNickname).apply { uid = friendUid }
                        friendList.add(friend)
                    }
                }
                friendAdapter.submitList(friendList)
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Failed to load friends.", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}