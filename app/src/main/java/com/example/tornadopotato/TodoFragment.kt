package com.example.tornadopotato

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.CurrentUser
import com.example.tornadopotato.db.Todo
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.tornadopotato.R

class TodoFragment : Fragment(), TodoAdapter.OnTodoItemClickListener {

    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private lateinit var todoAdapter: TodoAdapter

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

        val fab: FloatingActionButton = view.findViewById(R.id.fab_add_todo)
        fab.setOnClickListener {
            if (!CurrentUser.isLoggedIn()) {
                Toast.makeText(requireContext(), "Please log in to add a to-do", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // TODO: Show Add Todo Dialog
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