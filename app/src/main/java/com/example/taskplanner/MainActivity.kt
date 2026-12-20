package com.example.taskplanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter

    private val details = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            val id = data.getIntExtra(TaskDetailActivity.EXTRA_ID, -1)
            val done = data.getBooleanExtra(TaskDetailActivity.EXTRA_DONE, false)
            demoTasks.setDone(id, done)?.let { index -> adapter.notifyItemChanged(index) }
        }
    }

    private val addTask = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            val index = demoTasks.add(
                data.getStringExtra("title").orEmpty(),
                data.getStringExtra("description").orEmpty(),
                data.getStringExtra("date").orEmpty()
            )
            adapter.notifyItemInserted(index)
            recyclerView.scrollToPosition(index)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.tasksRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TaskAdapter(demoTasks.items) { task ->
            val intent = Intent(this, TaskDetailActivity::class.java)
            intent.putExtra(TaskDetailActivity.EXTRA_ID, task.id)
            details.launch(intent)
        }
        recyclerView.adapter = adapter

        findViewById<FloatingActionButton>(R.id.addTaskButton).setOnClickListener {
            addTask.launch(Intent(this, AddTaskActivity::class.java))
        }
    }
}
