package com.example.tornadopotato

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tornadopotato.databinding.ItemTodoBinding
import com.example.tornadopotato.databinding.ItemTodoHeaderBinding
import com.example.tornadopotato.db.Todo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.tornadopotato.R

sealed class TodoListItem {
    data class HeaderItem(val title: String) : TodoListItem()
    data class TodoItem(val todo: Todo) : TodoListItem()
}

class TodoAdapter(private val listener: OnTodoItemClickListener) :
    ListAdapter<TodoListItem, RecyclerView.ViewHolder>(TodoDiffCallback()) {

    interface OnTodoItemClickListener {
        fun onTodoItemClicked(todo: Todo)
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_TODO = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is TodoListItem.HeaderItem -> TYPE_HEADER
            is TodoListItem.TodoItem -> TYPE_TODO
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val binding =
                ItemTodoHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            HeaderViewHolder(binding)
        } else {
            val binding =
                ItemTodoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            TodoViewHolder(binding, listener)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is TodoListItem.HeaderItem -> (holder as HeaderViewHolder).bind(item)
            is TodoListItem.TodoItem -> (holder as TodoViewHolder).bind(item)
        }
    }

    class HeaderViewHolder(private val binding: ItemTodoHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(header: TodoListItem.HeaderItem) {
            binding.headerTitle.text = header.title
        }
    }

    class TodoViewHolder(
        private val binding: ItemTodoBinding,
        private val listener: OnTodoItemClickListener
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(todoItem: TodoListItem.TodoItem) {
            val todo = todoItem.todo
            binding.todoText.text = todo.name
            binding.root.setOnClickListener { listener.onTodoItemClicked(todo) }

            binding.deadlineText.text = todo.deadline.toString()

            if (todo.isCompleted) {
                binding.statusIcon.setImageResource(R.drawable.ic_check_circle)
                binding.deadlineText.setTextColor(Color.GRAY)
            } else {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                try {
                    val deadlineDate = sdf.parse(todo.deadline.toString())
                    if (deadlineDate != null && deadlineDate.before(Date())) {
                        binding.statusIcon.setImageResource(R.drawable.ic_cancel)
                        binding.deadlineText.setTextColor(Color.RED)
                    } else {
                        binding.statusIcon.setImageResource(R.drawable.ic_play_circle)
                        binding.deadlineText.setTextColor(Color.BLACK)
                    }
                } catch (e: Exception) {
                    binding.statusIcon.setImageResource(R.drawable.ic_play_circle)
                    binding.deadlineText.setTextColor(Color.BLACK)
                }
            }
        }
    }
}

class TodoDiffCallback : DiffUtil.ItemCallback<TodoListItem>() {
    override fun areItemsTheSame(oldItem: TodoListItem, newItem: TodoListItem): Boolean {
        return when {
            oldItem is TodoListItem.TodoItem && newItem is TodoListItem.TodoItem ->
                oldItem.todo.id == newItem.todo.id
            oldItem is TodoListItem.HeaderItem && newItem is TodoListItem.HeaderItem ->
                oldItem.title == newItem.title
            else -> false
        }
    }

    override fun areContentsTheSame(oldItem: TodoListItem, newItem: TodoListItem): Boolean {
        return oldItem == newItem
    }
}