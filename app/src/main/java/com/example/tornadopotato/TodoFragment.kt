package com.example.tornadopotato

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.CurrentUser
import com.example.tornadopotato.db.Todo
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TodoFragment : Fragment(), TodoAdapter.OnTodoItemClickListener {

    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private lateinit var todoAdapter: TodoAdapter
    private lateinit var calendarView: CalendarView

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
                observeTodos(user.userid)
            } else {
                todoAdapter.submitList(emptyList())
            }
        }
    }

    private fun observeTodos(userId: Int) {
        database.todoDao().getAllTodos(userId).observe(viewLifecycleOwner) { todos ->
            val groupedTodos = groupTodos(todos)
            todoAdapter.submitList(groupedTodos)
        }
    }

    private fun showAddTodoDialog() {
        val editText = EditText(requireContext())
        editText.hint = "Enter to-do title"

        AlertDialog.Builder(requireContext())
            .setTitle("Add New To-do")
            .setView(editText)
            .setPositiveButton("Add") { _, _ ->
                val title = editText.text.toString()
                if (title.isNotBlank()) {
                    addTodo(title)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addTodo(title: String) {
        lifecycleScope.launch {
            CurrentUser.user.value?.let {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val currentDate = sdf.format(Date())
                val newTodo = Todo(title = title, content = "", date = currentDate, isCompleted = false, userId = it.userid)
                database.todoDao().insert(newTodo)
            }
        }
    }

    private fun groupTodos(todos: List<Todo>): List<TodoListItem> {
        val list = mutableListOf<TodoListItem>()
        val today = Calendar.getInstance()
        val week = Calendar.getInstance()
        week.add(Calendar.DAY_OF_YEAR, 7)

        val todayTodos = todos.filter { isSameDay(parseDate(it.date), today) && !it.isCompleted }
        val weekTodos = todos.filter { parseDate(it.date).before(week) && !isSameDay(parseDate(it.date), today) && !it.isCompleted }
        val otherTodos = todos.filter { parseDate(it.date).after(week) && !it.isCompleted }
        val completedTodos = todos.filter { it.isCompleted }

        if (todayTodos.isNotEmpty()) {
            list.add(TodoListItem.HeaderItem("오늘 할 일"))
            todayTodos.forEach { list.add(TodoListItem.TodoItem(it)) }
        }
        if (weekTodos.isNotEmpty()) {
            list.add(TodoListItem.HeaderItem("이번 주 할 일"))
            weekTodos.forEach { list.add(TodoListItem.TodoItem(it)) }
        }
        if (otherTodos.isNotEmpty()) {
            list.add(TodoListItem.HeaderItem("전체 할 일"))
            otherTodos.forEach { list.add(TodoListItem.TodoItem(it)) }
        }
        if (completedTodos.isNotEmpty()) {
            list.add(TodoListItem.HeaderItem("완료된 할 일"))
            completedTodos.forEach { list.add(TodoListItem.TodoItem(it)) }
        }

        return list
    }

    private fun parseDate(dateString: String): Calendar {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        try {
            cal.time = sdf.parse(dateString)!!
        } catch (e: Exception) {
            // Handle exception
        }
        return cal
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    override fun onTodoItemClicked(todo: Todo) {
        // TODO: Implement todo item click
    }
}