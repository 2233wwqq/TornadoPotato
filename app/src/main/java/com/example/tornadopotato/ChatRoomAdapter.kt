package com.example.tornadopotato

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.ChatRoom

class ChatRoomAdapter(private val onItemClick: (ChatRoom) -> Unit) :
    ListAdapter<ChatRoom, ChatRoomAdapter.ChatRoomViewHolder>(ChatRoomDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatRoomViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_room, parent, false)
        return ChatRoomViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ChatRoomViewHolder, position: Int) {
        val chatRoom = getItem(position)
        holder.bind(chatRoom)
    }

    class ChatRoomViewHolder(itemView: View, val onItemClick: (ChatRoom) -> Unit) :
        RecyclerView.ViewHolder(itemView) {
        private val roomNameTextView: TextView = itemView.findViewById(R.id.roomNameTextView)
        private val lastMessageTextView: TextView = itemView.findViewById(R.id.lastMessageTextView)
        private var currentChatRoom: ChatRoom? = null

        init {
            itemView.setOnClickListener {
                currentChatRoom?.let {
                    onItemClick(it)
                }
            }
        }

        fun bind(chatRoom: ChatRoom) {
            currentChatRoom = chatRoom
            roomNameTextView.text = chatRoom.name

            if (chatRoom.lastMessage.isEmpty()) {
                lastMessageTextView.text = itemView.context.getString(R.string.no_message_content)
            } else {
                lastMessageTextView.text = chatRoom.lastMessage
            }
        }
    }

    class ChatRoomDiffCallback : DiffUtil.ItemCallback<ChatRoom>() {
        override fun areItemsTheSame(oldItem: ChatRoom, newItem: ChatRoom): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ChatRoom, newItem: ChatRoom): Boolean {
            return oldItem == newItem
        }
    }
}