package com.example.tornadopotato

import android.app.Dialog
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CalendarView
import android.widget.CheckBox
import android.widget.DatePicker
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.constraintlayout.widget.ConstraintLayout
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
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
            R.id.nav_view_tasks -> showTasksDialog()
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

    private fun showTasksDialog() {
        chatTasksRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tasks = snapshot.children.mapNotNull { it.getValue(ChatTask::class.java) }
                if (tasks.isEmpty()) {
                    Toast.makeText(requireContext(), "No tasks in this room yet.", Toast.LENGTH_SHORT).show()
                    return
                }

                val taskInfo = tasks.map { it.name }
                val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, taskInfo)

                AlertDialog.Builder(requireContext())
                    .setTitle("이 방의 작업 목록")
                    .setAdapter(adapter) { _, which ->
                        showTaskDetailDialog(tasks[which])
                    }
                    .setPositiveButton("닫기", null)
                    .show()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("ChatRoomFragment", "Failed to load tasks: ${error.message}")
            }
        })
    }

    private fun showTaskDetailDialog(task: ChatTask) {
        val deadlineText = if (task.deadline != null) {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            sdf.format(task.deadline)
        } else {
            "지정되지 않음"
        }

        val message = "완료 일/시간: $deadlineText\n"
            .plus("세부사항: ${task.details}\n")
            .plus("담당자: ${task.assignedToName}")

        AlertDialog.Builder(requireContext())
            .setTitle(task.name)
            .setMessage(message)
            .setPositiveButton("닫기", null)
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
        val user = currentUser ?: return

        chatRoomRef.child("participants").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val participantUids = snapshot.children.mapNotNull { it.key }
                val usersRef = Firebase.database.reference.child("users")

                val participantsMap = mutableMapOf<String, String>()
                participantsMap[""] = "담당자 없음"

                if (participantUids.isEmpty()) {
                    showTaskCreationDialog(user, participantsMap)
                    return
                }

                var participantsToFetch = participantUids.size
                participantUids.forEach { uid ->
                    usersRef.child(uid).child("nickname").addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(nicknameSnapshot: DataSnapshot) {
                            val nickname = nicknameSnapshot.getValue(String::class.java)
                            if (nickname != null) {
                                participantsMap[uid] = nickname
                            }
                            participantsToFetch--
                            if (participantsToFetch == 0) {
                                showTaskCreationDialog(user, participantsMap)
                            }
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.w("ChatRoomFragment", "Failed to get nickname for $uid", error.toException())
                            participantsToFetch--
                            if (participantsToFetch == 0) {
                                showTaskCreationDialog(user, participantsMap)
                            }
                        }
                    })
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("ChatRoomFragment", "Could not fetch participants for task dialog.", error.toException())
                if (context != null) {
                    Toast.makeText(context, "Could not load participants. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun showTaskCreationDialog(creator: FirebaseUser, participants: Map<String, String>) {
        if (context == null) return

        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_chat_task, null)
        dialog.setContentView(dialogView)

        val windowManager = requireActivity().windowManager
        val width: Int
        val height: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            width = (windowMetrics.bounds.width() * 0.9).toInt()
            height = (windowMetrics.bounds.height() * 0.8).toInt()
        } else {
            val display = windowManager.defaultDisplay
            val size = Point()
            display.getSize(size)
            width = (size.x * 0.9).toInt()
            height = (size.y * 0.8).toInt()
        }
        dialog.window?.setLayout(width, height)

        // --- Find Views ---
        val taskNameInput = dialogView.findViewById<EditText>(R.id.todo_name_input)
        val taskDetailsInput = dialogView.findViewById<EditText>(R.id.todo_details_input)
        val assigneeSpinner = dialogView.findViewById<Spinner>(R.id.assignee_spinner)
        val periodSectionTitle = dialogView.findViewById<TextView>(R.id.period_section_title)
        val periodSectionContent = dialogView.findViewById<ConstraintLayout>(R.id.period_section_content)
        val detailsSectionTitle = dialogView.findViewById<TextView>(R.id.details_section_title)
        val detailsSectionContent = dialogView.findViewById<TextInputLayout>(R.id.details_section_content)
        val noDeadlineRadio = dialogView.findViewById<RadioButton>(R.id.no_deadline_radio)
        val hoursRadio = dialogView.findViewById<RadioButton>(R.id.hours_radio)
        val daysRadio = dialogView.findViewById<RadioButton>(R.id.days_radio)
        val directChoiceRadio = dialogView.findViewById<RadioButton>(R.id.direct_choice_radio)
        val hoursInput = dialogView.findViewById<EditText>(R.id.hours_input)
        val daysInput = dialogView.findViewById<EditText>(R.id.days_input)
        val daysTimePickerButton = dialogView.findViewById<Button>(R.id.days_time_picker_button)
        val deadlineOptionsLayout = dialogView.findViewById<LinearLayout>(R.id.deadline_options_layout)
        val directChoiceDatetimeButton = dialogView.findViewById<Button>(R.id.direct_choice_datetime_button)
        val repeatSwitch = dialogView.findViewById<SwitchMaterial>(R.id.repeat_switch)
        val repeatSummaryText = dialogView.findViewById<TextView>(R.id.repeat_summary_text)
        val closeButton = dialogView.findViewById<ImageButton>(R.id.close_button)
        val doneButton = dialogView.findViewById<Button>(R.id.done_button)

        // --- Section Toggles ---
        periodSectionTitle.setOnClickListener {
            val isVisible = periodSectionContent.visibility == View.VISIBLE
            periodSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            periodSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0, if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        detailsSectionTitle.setOnClickListener {
            val isVisible = detailsSectionContent.visibility == View.VISIBLE
            detailsSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            detailsSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0, if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        // --- Deadline Radio Logic ---
        val radioButtons = listOf(noDeadlineRadio, hoursRadio, daysRadio, directChoiceRadio)
        fun updateRadioButtons(selected: RadioButton) {
            radioButtons.forEach { it.isChecked = it.id == selected.id }
            deadlineOptionsLayout.visibility = if (selected.id == R.id.direct_choice_radio) View.VISIBLE else View.GONE
            hoursInput.isEnabled = selected.id == R.id.hours_radio
            daysInput.isEnabled = selected.id == R.id.days_radio
            daysTimePickerButton.visibility = if (selected.id == R.id.days_radio) View.VISIBLE else View.GONE
            repeatSwitch.isEnabled = selected.id != R.id.direct_choice_radio
            if (selected.id == R.id.direct_choice_radio) {
                repeatSwitch.isChecked = false
            }
        }

        radioButtons.forEach { button -> button.setOnClickListener { updateRadioButtons(button) } }
        hoursInput.setOnClickListener { updateRadioButtons(hoursRadio) }
        daysInput.setOnClickListener { updateRadioButtons(daysRadio) }

        // --- Initial State ---
        noDeadlineRadio.isChecked = true
        updateRadioButtons(noDeadlineRadio)
        daysTimePickerButton.text = "23:59"
        directChoiceDatetimeButton.text = "날짜 및 시간 선택"

        // --- Dialog Launchers ---
        daysTimePickerButton.setOnClickListener { showDayTimeSetDialog(daysTimePickerButton) }
        directChoiceDatetimeButton.setOnClickListener { showTimeSetDialog(directChoiceDatetimeButton) }
        repeatSwitch.setOnCheckedChangeListener { _, isChecked ->
            repeatSummaryText.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked) {
                showRepeatDialog(repeatSwitch, repeatSummaryText)
            }
        }

        // --- Assignee Spinner ---
        val participantList = participants.entries.toList()
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, participantList.map { it.value })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        assigneeSpinner.adapter = adapter

        // --- Button Clicks ---
        closeButton.setOnClickListener { dialog.dismiss() }

        doneButton.setOnClickListener {
            val taskName = taskNameInput.text.toString()
            val taskDetails = taskDetailsInput.text.toString()
            if (taskName.isBlank()) {
                Toast.makeText(requireContext(), "일 이름을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedPosition = assigneeSpinner.selectedItemPosition
            val selectedEntry = participantList[selectedPosition]
            val assignedToId = selectedEntry.key
            val assignedToName = selectedEntry.value
            
            var deadline: Long? = null
            var repeatDays: String? = null
            var repeatTime: String? = null
            val isRepeating = repeatSwitch.isChecked

            when {
                noDeadlineRadio.isChecked -> { /* No deadline */ }
                hoursRadio.isChecked -> {
                    val hours = hoursInput.text.toString().toIntOrNull() ?: 0
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.HOUR_OF_DAY, hours)
                    deadline = calendar.timeInMillis
                }
                daysRadio.isChecked -> {
                    val days = daysInput.text.toString().toIntOrNull() ?: 0
                    val time = daysTimePickerButton.text.toString().split(":")
                    val hour = time[0].toInt()
                    val minute = time[1].toInt()
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.DAY_OF_YEAR, days)
                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)
                    deadline = calendar.timeInMillis
                }
                directChoiceRadio.isChecked -> {
                    if (directChoiceDatetimeButton.text != "날짜 및 시간 선택") {
                        val dateTimeString = directChoiceDatetimeButton.text.toString()
                        val date = dateTimeString.split(" ")[0].split("-")
                        val time = dateTimeString.split(" ")[1].split(":")
                        val year = date[0].toInt()
                        val month = date[1].toInt() - 1
                        val day = date[2].toInt()
                        val hour = time[0].toInt()
                        val minute = time[1].toInt()
                        val calendar = Calendar.getInstance()
                        calendar.set(year, month, day, hour, minute)
                        deadline = calendar.timeInMillis
                    }
                }
            }

            if (isRepeating) {
                val summary = repeatSummaryText.text.toString().split("\n")
                repeatDays = summary.getOrNull(0)
                repeatTime = summary.getOrNull(1)?.replace("마다", "")
            }

            createChatTask(taskName, taskDetails, creator, assignedToId, assignedToName, deadline, isRepeating, repeatDays, repeatTime)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDayTimeSetDialog(button: Button) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_day_timeset, null)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogView)

        val timePicker = dialogView.findViewById<TimePicker>(R.id.day_time_picker)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button_day_timeset)
        val okButton = dialogView.findViewById<Button>(R.id.ok_button_day_timeset)

        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        cancelButton.setOnClickListener { dialog.dismiss() }

        okButton.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute
            button.text = String.format("%02d:%02d", hour, minute)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showTimeSetDialog(button: Button) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_timeset, null)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogView)

        val calendarView = dialogView.findViewById<CalendarView>(R.id.date_picker_timeset)
        val timePicker = dialogView.findViewById<TimePicker>(R.id.time_picker_timeset)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button_timeset)
        val okButton = dialogView.findViewById<Button>(R.id.ok_button_timeset)

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        calendarView.date = calendar.timeInMillis

        var selectedYear = calendar.get(Calendar.YEAR)
        var selectedMonth = calendar.get(Calendar.MONTH)
        var selectedDay = calendar.get(Calendar.DAY_OF_MONTH)

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedYear = year
            selectedMonth = month
            selectedDay = dayOfMonth
        }

        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        cancelButton.setOnClickListener { dialog.dismiss() }

        okButton.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            button.text = "$selectedYear-${selectedMonth + 1}-$selectedDay ${String.format("%02d:%02d", hour, minute)}"
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showRepeatDialog(switch: SwitchMaterial, summaryView: TextView) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_repeat, null)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogView)

        val windowManager = requireActivity().windowManager
        val width: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            width = (windowMetrics.bounds.width() * 0.9).toInt()
        } else {
            val display = windowManager.defaultDisplay
            val size = Point()
            display.getSize(size)
            width = (size.x * 0.9).toInt()
        }
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)

        val timePicker = dialogView.findViewById<TimePicker>(R.id.time_picker_repeat)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button_repeat)
        val okButton = dialogView.findViewById<Button>(R.id.ok_button_repeat)
        val checkMon = dialogView.findViewById<CheckBox>(R.id.check_mon)
        val checkTue = dialogView.findViewById<CheckBox>(R.id.check_tue)
        val checkWed = dialogView.findViewById<CheckBox>(R.id.check_wed)
        val checkThu = dialogView.findViewById<CheckBox>(R.id.check_thu)
        val checkFri = dialogView.findViewById<CheckBox>(R.id.check_fri)
        val checkSat = dialogView.findViewById<CheckBox>(R.id.check_sat)
        val checkSun = dialogView.findViewById<CheckBox>(R.id.check_sun)

        dialog.setOnCancelListener { switch.isChecked = false }
        cancelButton.setOnClickListener { 
            switch.isChecked = false
            dialog.dismiss() 
        }

        okButton.setOnClickListener {
            val days = mutableListOf<String>()
            if (checkMon.isChecked) days.add("월")
            if (checkTue.isChecked) days.add("화")
            if (checkWed.isChecked) days.add("수")
            if (checkThu.isChecked) days.add("목")
            if (checkFri.isChecked) days.add("금")
            if (checkSat.isChecked) days.add("토")
            if (checkSun.isChecked) days.add("일")

            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            val dayString = if (days.size == 7) "매일" else if(days.isEmpty()) "반복 없음" else days.joinToString(", ")
            summaryView.text = "$dayString\n${String.format("%02d:%02d", hour, minute)}마다"

            if(days.isEmpty()){
                switch.isChecked = false
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun createChatTask(name: String, details: String, creator: FirebaseUser, assignedToId: String, assignedToName: String, deadline: Long?, isRepeating: Boolean, repeatDays: String?, repeatTime: String?) {
        val taskId = chatTasksRef.push().key ?: return

        val newTask = ChatTask(
            id = taskId,
            name = name,
            details = details,
            createdBy = creator.uid,
            assignedTo = assignedToId,
            assignedToName = if (assignedToId.isEmpty()) "담당자 없음" else assignedToName,
            timestamp = System.currentTimeMillis(),
            deadline = deadline,
            isRepeating = isRepeating,
            repeatDays = repeatDays,
            repeatTime = repeatTime
        )

        chatTasksRef.child(taskId).setValue(newTask.toMap())
            .addOnSuccessListener {
                if (context != null) {
                    Toast.makeText(requireContext(), "Task added successfully.", Toast.LENGTH_SHORT).show()
                    val taskMessage = "새로운 일이 등록되었습니다: ${name}\n담당자: ${newTask.assignedToName}"
                    sendMessage(taskMessage)
                }
            }
            .addOnFailureListener { e ->
                Log.e("ChatRoomFragment", "Failed to add task.", e)
                if (context != null) {
                    Toast.makeText(requireContext(), "Failed to add task.", Toast.LENGTH_SHORT).show()
                }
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
