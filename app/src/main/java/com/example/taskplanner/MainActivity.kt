package com.example.taskplanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val model by viewModels<TaskViewModel>()
    private val add = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) result.data?.let {
            model.addTask(Task(
                title = it.getStringExtra("title").orEmpty(),
                description = it.getStringExtra("description").orEmpty(),
                date = it.getStringExtra("date").orEmpty(),
                time = "15:00"
            ))
        }
    }

    private val details = registerForActivityResult(StartActivityForResult()) { result ->
        val id = result.data?.getIntExtra("task_id", 0)
        if (result.resultCode == RESULT_OK) {
            model.tasks.value.firstOrNull { it.id == id }?.let { model.updateTask(it.copy(isDone = true)) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val rows = TaskAdapter { task ->
            details.launch(Intent(this, TaskDetailActivity::class.java).apply {
                putExtra("task_id", task.id)
                putExtra("title", task.title)
                putExtra("description", task.description)
                putExtra("date", task.date)
                putExtra("completed", task.isDone)
            })
        }
        findViewById<RecyclerView>(R.id.tasksRecyclerView).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = rows
        }
        findViewById<FloatingActionButton>(R.id.addTaskButton).setOnClickListener {
            add.launch(Intent(this, AddTaskActivity::class.java))
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.tasks.collect { rows.submitList(it) }
            }
        }
    }
}
