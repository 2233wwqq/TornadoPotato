package com.example.tornadopotato

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment

class ChatRoomFragment : Fragment() {

    private var chatRoomId: Int = 0
    private var chatRoomName: String = ""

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
        
        // 상단 타이틀을 채팅방 이름으로 변경
        (activity as? MainActivity)?.changeToolbarTitle(chatRoomName)
        
        // TODO: 채팅 메시지 RecyclerView 및 전송 로직 구현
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