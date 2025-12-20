package com.example.tornadopotato

import android.app.AlertDialog
import android.app.Dialog
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.databinding.DialogAddDayTimesetBinding
import com.example.tornadopotato.databinding.DialogAddRepeatBinding
import com.example.tornadopotato.databinding.DialogAddTimesetBinding
import com.example.tornadopotato.databinding.DialogAddTodoBinding
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.CurrentUser
import com.example.tornadopotato.db.Todo
import com.example.tornadopotato.models.ChatTask
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TodoFragment : Fragment(), TodoAdapter.OnTodoItemClickListener {

    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private lateinit var todoAdapter: TodoAdapter
    private lateinit var calendarView: CalendarView

    private var showNoDeadlineTodos: Boolean = true

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_todo, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView(view)
        observeUser()

        calendarView = view.findViewById(R.id.calendar_view)
        val calendarViewButton: Button = view.findViewById(R.id.calendar_view_button)
        calendarViewButton.setOnClickListener {
            calendarView.visibility = if (calendarView.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }


        val noDeadlineButton: Button = view.findViewById(R.id.no_deadline_button)
        noDeadlineButton.setOnClickListener {
            showNoDeadlineTodos = !showNoDeadlineTodos
            observeUser()
        }

        val fab: FloatingActionButton = view.findViewById(R.id.fab_add_todo)
        fab.setOnClickListener {
            if (!CurrentUser.isLoggedIn()) {
                Toast.makeText(requireContext(), "Please log in to add a to-do", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showAddTodoDialog()
        }
    }

    private fun setupRecyclerView(view: View) {
        val recyclerView: RecyclerView = view.findViewById(R.id.todo_recycler_view)
        todoAdapter = TodoAdapter(this)
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = todoAdapter
        }
    }

    private fun observeUser() {
        CurrentUser.user.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                observeTodos(user.uid)
            } else {
                todoAdapter.submitList(emptyList())
            }
        }
    }

    private fun observeTodos(userId: String) {
        database.todoDao().getAllTodos(userId).observe(viewLifecycleOwner) { localTodos ->
            val userChatsRef = Firebase.database.reference.child("user-chats").child(userId)
            userChatsRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val chatRoomIds = snapshot.children.mapNotNull { it.key }
                    val chatTodos = mutableListOf<Todo>()

                    if (chatRoomIds.isEmpty()) {
                        val combinedTodos = localTodos + chatTodos
                        val groupedTodos = processTodos(combinedTodos)
                        todoAdapter.submitList(groupedTodos)
                        return
                    }

                    var roomsToProcess = chatRoomIds.size
                    for (roomId in chatRoomIds) {
                        val chatRoomRef = Firebase.database.reference.child("chat_rooms").child(roomId)
                        chatRoomRef.addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(chatRoomSnapshot: DataSnapshot) {
                                val chatRoomName = chatRoomSnapshot.child("name").getValue(String::class.java) ?: "Unknown Room"
                                val chatTasksRef = Firebase.database.reference.child("chat-tasks").child(roomId)
                                chatTasksRef.orderByChild("assignedTo").equalTo(userId).addValueEventListener(object : ValueEventListener {
                                    override fun onDataChange(taskSnapshot: DataSnapshot) {
                                        for (taskData in taskSnapshot.children) {
                                            val chatTask = taskData.getValue(ChatTask::class.java)
                                            if (chatTask != null) {
                                                chatTodos.add(chatTask.toTodo(roomId, chatRoomName))
                                            }
                                        }
                                        roomsToProcess--
                                        if (roomsToProcess == 0) {
                                            val combinedTodos = localTodos + chatTodos
                                            val groupedTodos = processTodos(combinedTodos)
                                            todoAdapter.submitList(groupedTodos)
                                        }
                                    }

                                    override fun onCancelled(error: DatabaseError) {
                                        Log.w("TodoFragment", "Failed to read chat tasks for room: $roomId", error.toException())
                                    }
                                })
                            }

                            override fun onCancelled(error: DatabaseError) {
                                Log.w("TodoFragment", "Failed to read chat room name for room: $roomId", error.toException())
                                roomsToProcess--
                                if (roomsToProcess == 0) {
                                    val combinedTodos = localTodos + chatTodos
                                    val groupedTodos = processTodos(combinedTodos)
                                    todoAdapter.submitList(groupedTodos)
                                }
                            }
                        })
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("TodoFragment", "Failed to read user chats.", error.toException())
                }
            })
        }
    }

    override fun onTodoItemClicked(todo: Todo) {
        val deadlineText = if (todo.deadline != null) {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            sdf.format(todo.deadline)
        } else {
            "지정되지 않음"
        }

        var message = "완료 일/시간: $deadlineText\n"
            .plus("세부사항: ${todo.details}\n")

        if (todo.isFromChat) {
            message += "From: ${todo.chatRoomName}"
        }

        AlertDialog.Builder(requireContext())
            .setTitle(todo.name)
            .setMessage(message)
            .setPositiveButton("닫기", null)
            .show()
    }

    private fun showAddTodoDialog() {
        val dialogBinding = DialogAddTodoBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        // Set dialog width and height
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

        // Section visibility toggle with arrow rotation
        dialogBinding.periodSectionTitle.setOnClickListener {
//            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.periodSectionContent.visibility == View.VISIBLE
            dialogBinding.periodSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.periodSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        dialogBinding.detailsSectionTitle.setOnClickListener {
//            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.detailsSectionContent.visibility == View.VISIBLE
            dialogBinding.detailsSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.detailsSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        val radioButtons = listOf<RadioButton>(dialogBinding.noDeadlineRadio, dialogBinding.hoursRadio, dialogBinding.daysRadio, dialogBinding.directChoiceRadio)

        fun updateRadioButtons(selected: RadioButton) {
            radioButtons.forEach { it.isChecked = it.id == selected.id }
            dialogBinding.deadlineOptionsLayout.visibility = if (selected.id == R.id.direct_choice_radio) View.VISIBLE else View.GONE
            dialogBinding.hoursInput.isEnabled = selected.id == R.id.hours_radio
            dialogBinding.daysInput.isEnabled = selected.id == R.id.days_radio
            dialogBinding.daysTimePickerButton.visibility = if (selected.id == R.id.days_radio) View.VISIBLE else View.GONE

            // 반복 기능 활성화/비활성화
            dialogBinding.repeatSwitch.isEnabled = selected.id != R.id.direct_choice_radio
            if (selected.id == R.id.direct_choice_radio) {
                dialogBinding.repeatSwitch.isChecked = false
            }
        }

        radioButtons.forEach { button ->
            button.setOnClickListener {
                updateRadioButtons(button)
            }
        }

        dialogBinding.hoursInput.setOnClickListener {
            updateRadioButtons(dialogBinding.hoursRadio)
        }

        dialogBinding.daysInput.setOnClickListener {
            updateRadioButtons(dialogBinding.daysRadio)
        }

        dialogBinding.daysTimePickerButton.setOnClickListener {
            showDayTimeSetDialog(dialogBinding)
        }

        dialogBinding.repeatSwitch.setOnCheckedChangeListener { _, isChecked ->
            dialogBinding.repeatSummaryText.visibility = if (isChecked) View.VISIBLE else View.GONE
            if(isChecked) {
                showRepeatDialog(dialogBinding)
            }
        }

        dialogBinding.directChoiceDatetimeButton.setOnClickListener {
            showTimeSetDialog(dialogBinding)
        }

        // Set initial state
        dialogBinding.noDeadlineRadio.isChecked = true
        updateRadioButtons(dialogBinding.noDeadlineRadio)
        dialogBinding.daysTimePickerButton.text = "23:59"


        dialogBinding.closeButton.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.doneButton.setOnClickListener {
            val name = dialogBinding.todoNameInput.text.toString()
            val details = dialogBinding.todoDetailsInput.text.toString()
            val isRepeating = dialogBinding.repeatSwitch.isChecked

            var deadline: Long? = null
            var repeatDays: String? = null
            var repeatTime: String? = null

            when {
                dialogBinding.noDeadlineRadio.isChecked -> { /* 마감 기한 없음 */ }
                dialogBinding.hoursRadio.isChecked -> {
                    val hours = dialogBinding.hoursInput.text.toString().toIntOrNull() ?: 0
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.HOUR_OF_DAY, hours)
                    deadline = calendar.timeInMillis
                }
                dialogBinding.daysRadio.isChecked -> {
                    val days = dialogBinding.daysInput.text.toString().toIntOrNull() ?: 0
                    val time = dialogBinding.daysTimePickerButton.text.toString().split(":")
                    val hour = time[0].toInt()
                    val minute = time[1].toInt()
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.DAY_OF_YEAR, days)
                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)
                    deadline = calendar.timeInMillis
                }
                dialogBinding.directChoiceRadio.isChecked -> {
                    val dateTimeString = dialogBinding.directChoiceDatetimeButton.text.toString()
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

            if (isRepeating) {
                val summary = dialogBinding.repeatSummaryText.text.toString().split("\n")
                repeatDays = summary.getOrNull(0)
                repeatTime = summary.getOrNull(1)?.replace("마다", "")
            }

            if (name.isNotBlank()) {
                lifecycleScope.launch {
                    CurrentUser.user.value?.let { user ->
                        val todo = Todo(
                            name = name,
                            details = details,
                            deadline = deadline,
                            isRepeating = isRepeating,
                            repeatDays = repeatDays,
                            repeatTime = repeatTime,
                            userId = user.uid
                        )
                        database.todoDao().insert(todo)
                    }
                }
            }

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDayTimeSetDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddDayTimesetBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        val timePicker = dialogBinding.dayTimePicker
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        dialogBinding.cancelButtonDayTimeset.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.okButtonDayTimeset.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            addTodoBinding.daysTimePickerButton.text = String.format("%02d:%02d", hour, minute)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showTimeSetDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddTimesetBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 1)

        var selectedYear = calendar.get(Calendar.YEAR)
        var selectedMonth = calendar.get(Calendar.MONTH)
        var selectedDay = calendar.get(Calendar.DAY_OF_MONTH)

        dialogBinding.datePickerTimeset.date = calendar.timeInMillis

        dialogBinding.datePickerTimeset.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedYear = year
            selectedMonth = month
            selectedDay = dayOfMonth
        }

        val timePicker = dialogBinding.timePickerTimeset
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        dialogBinding.cancelButtonTimeset.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.okButtonTimeset.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            addTodoBinding.directChoiceDatetimeButton.text = "$selectedYear-${selectedMonth + 1}-$selectedDay ${String.format("%02d:%02d", hour, minute)}"

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showRepeatDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddRepeatBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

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


        val timePicker = dialogBinding.timePickerRepeat
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 0
            timePicker.minute = 0
        } else {
            timePicker.currentHour = 0
            timePicker.currentMinute = 0
        }

        dialog.setOnCancelListener {
            addTodoBinding.repeatSwitch.isChecked = false
        }

        dialogBinding.cancelButtonRepeat.setOnClickListener {
            addTodoBinding.repeatSwitch.isChecked = false
            dialog.dismiss()
        }

        dialogBinding.okButtonRepeat.setOnClickListener {
            val days = mutableListOf<String>()
            if (dialogBinding.checkMon.isChecked) days.add("월")
            if (dialogBinding.checkTue.isChecked) days.add("화")
            if (dialogBinding.checkWed.isChecked) days.add("수")
            if (dialogBinding.checkThu.isChecked) days.add("목")
            if (dialogBinding.checkFri.isChecked) days.add("금")
            if (dialogBinding.checkSat.isChecked) days.add("토")
            if (dialogBinding.checkSun.isChecked) days.add("일")

            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            val dayString = if (days.size == 7) "매일" else if(days.isEmpty()) "반복 없음" else days.joinToString(", ")
            val summary = "$dayString\n${String.format("%02d:%02d", hour, minute)}마다"
            addTodoBinding.repeatSummaryText.text = summary

            if(days.isEmpty()){
                addTodoBinding.repeatSwitch.isChecked = false
            }

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun processTodos(todos: List<Todo>): List<TodoListItem> {
        val nowMillis = System.currentTimeMillis()

        // Define time boundaries based on the start of the day
        val startOfTodayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val result = mutableListOf<TodoListItem>()

        if (showNoDeadlineTodos)
        {
            val sevenDaysAgo = (startOfTodayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }.timeInMillis
            val startOfTomorrow = (startOfTodayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            val startOf2DaysLater = (startOfTodayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 2) }.timeInMillis
            val startOf7DaysLater = (startOfTodayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }.timeInMillis

            // Filter tasks into categories

            val past = todos.filter { it.deadline != null && it.deadline!! < nowMillis && it.deadline >= sevenDaysAgo }
            val today = todos.filter { it.deadline != null && it.deadline >= nowMillis && it.deadline < startOfTomorrow }
            val tomorrow = todos.filter { it.deadline != null && it.deadline >= startOfTomorrow && it.deadline < startOf2DaysLater }
            val withinAWeek = todos.filter { it.deadline != null && it.deadline >= startOf2DaysLater && it.deadline < startOf7DaysLater }
            val moreThanAWeek = todos.filter { it.deadline != null && it.deadline >= startOf7DaysLater }



            if (past.isNotEmpty()) {
                result.add(TodoListItem.HeaderItem("지난 일"))
                result.addAll(past.map { TodoListItem.TodoItem(it) })
            }
            if (today.isNotEmpty()) {
                result.add(TodoListItem.HeaderItem("오늘 할 일"))
                result.addAll(today.map { TodoListItem.TodoItem(it) })
            }
            if (tomorrow.isNotEmpty()) {
                result.add(TodoListItem.HeaderItem("내일 할 일"))
                result.addAll(tomorrow.map { TodoListItem.TodoItem(it) })
            }
            if (withinAWeek.isNotEmpty()) {
                result.add(TodoListItem.HeaderItem("일주일 남음"))
                result.addAll(withinAWeek.map { TodoListItem.TodoItem(it) })
            }
            if (moreThanAWeek.isNotEmpty()) {
                result.add(TodoListItem.HeaderItem("일주일 이상 남음"))
                result.addAll(moreThanAWeek.map { TodoListItem.TodoItem(it) })
            }
        }
        else
        {
            result.addAll(todos.filter { it.deadline == null}.map { TodoListItem.TodoItem(it) })
        }


        return result
    }
}
