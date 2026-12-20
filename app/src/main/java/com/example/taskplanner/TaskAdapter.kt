package com.example.taskplanner

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onStatus: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(Changes) {

    var showDate = false
        set(value) {
            if (value == field) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    private object Changes : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }

    class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.textTaskTitle)
        val details: TextView = view.findViewById(R.id.textTaskDate)
        val status: CheckBox = view.findViewById(R.id.textTaskStatus)
        val time: TextView = view.findViewById(R.id.textTaskTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) = with(holder) {
        val task = getItem(position)
        val context = itemView.context
        title.text = task.title
        title.paintFlags = if (task.isDone) title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            else title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        title.setTextColor(context.getColor(if (task.isDone) R.color.muted else R.color.ink))
        details.text = if (showDate) {
            listOf(task.date, task.description).filter { it.isNotBlank() }.joinToString("  ·  ")
        } else task.description
        details.isVisible = details.text.isNotBlank()
        time.text = task.time
        status.contentDescription = context.getString(R.string.mark_done, task.title)
        status.isChecked = task.isDone
        status.setOnClickListener {
            val value = status.isChecked
            status.isChecked = task.isDone
            onStatus(task.copy(isDone = value))
        }
        itemView.setOnClickListener { onTaskClick(task) }
    }
}
