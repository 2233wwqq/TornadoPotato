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
import java.util.concurrent.TimeUnit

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

            itemView.setOnClickListener {
                listener.onTodoItemClicked(todo)
            }

            // Set status icon
            when {
                todo.isCompleted -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_check_circle)
                }
                todo.deadline != null && todo.deadline < System.currentTimeMillis() -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_cancel)
                }
                else -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_play_circle)
                }
            }

            // Set deadline text and color
            if (todo.deadline != null) {
                val diff = todo.deadline - System.currentTimeMillis()
                val days = TimeUnit.MILLISECONDS.toDays(diff)

                if (days >= 7) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    binding.deadlineText.text = sdf.format(todo.deadline)
                    binding.deadlineText.setTextColor(Color.BLACK)
                } else {
                    val hours = TimeUnit.MILLISECONDS.toHours(diff)
                    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)

                    when {
                        days > 0 -> {
                            binding.deadlineText.text = "마감까지 ${days}일"
                            binding.deadlineText.setTextColor(Color.BLACK)
                        }
                        hours > 0 -> {
                            binding.deadlineText.text = "마감까지 ${hours}시간"
                            if (hours <= 6) {
                                binding.deadlineText.setTextColor(Color.parseColor("#FFFF00")) // 옅은 노란색
                            } else {
                                binding.deadlineText.setTextColor(Color.BLACK)
                            }
                        }
                        minutes > 0 -> {
                            binding.deadlineText.text = "마감까지 ${minutes}분"
                            binding.deadlineText.setTextColor(Color.parseColor("#FFC0CB")) // 옅은 붉은색
                        }
                        else -> {
                            binding.deadlineText.text = "마감 지남"
                            binding.deadlineText.setTextColor(Color.RED)
                        }
                    }
                }
            } else {
                binding.deadlineText.text = ""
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