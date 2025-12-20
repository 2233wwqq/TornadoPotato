package com.example.tornadopotato

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.ChatMessage

class ChatMessageAdapter(private val currentUserId: String) :
    ListAdapter<ChatMessage, ChatMessageAdapter.ChatMessageViewHolder>(ChatMessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatMessageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message, parent, false)
        return ChatMessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatMessageViewHolder, position: Int) {
        val message = getItem(position)
        holder.bind(message, currentUserId)
    }

    class ChatMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val myMessageTextView: TextView = itemView.findViewById(R.id.myMessageTextView)
        private val otherMessageLayout: LinearLayout = itemView.findViewById(R.id.otherMessageLayout)
        private val senderNameTextView: TextView = itemView.findViewById(R.id.senderNameTextView)
        private val otherMessageTextView: TextView = itemView.findViewById(R.id.otherMessageTextView)

        fun bind(message: ChatMessage, currentUserId: String) {
            if (message.senderId == currentUserId) {
                myMessageTextView.visibility = View.VISIBLE
                myMessageTextView.text = message.content
                otherMessageLayout.visibility = View.GONE
            } else {
                otherMessageLayout.visibility = View.VISIBLE
                senderNameTextView.text = message.senderName
                otherMessageTextView.text = message.content
                myMessageTextView.visibility = View.GONE
            }
        }
    }

    class ChatMessageDiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem.timestamp == newItem.timestamp && oldItem.senderId == newItem.senderId
        }

        override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem == newItem
        }
    }
}
