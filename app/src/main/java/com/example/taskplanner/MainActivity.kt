package com.example.taskplanner

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity() {
    private val model by viewModels<TaskViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContentView(R.layout.activity_main)
        val panel = findViewById<View>(R.id.contentPanel)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val mask = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            val bars = insets.getInsets(mask)
            view.setPadding(bars.left, bars.top, bars.right, 0)
            panel.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        val overview = OverviewAdapter()
        val rows = TaskAdapter({ openEditor(it.id) }, model::updateTask)
        val list = findViewById<RecyclerView>(R.id.tasksRecyclerView)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = ConcatAdapter(overview, rows)
        list.itemAnimator = null
        ItemTouchHelper(SwipeToDelete(rows, model::deleteTask)).attachToRecyclerView(list)
        findViewById<View>(R.id.addTaskButton).setOnClickListener { openEditor() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    model.tasks.collect { tasks ->
                        overview.show(getString(R.string.all_tasks), tasks)
                        rows.submitList(tasks)
                    }
                }
                launch {
                    model.saveError.collect { failed ->
                        if (failed) Toast.makeText(this@MainActivity, R.string.write_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun openEditor(id: Int = 0) {
        startActivity(AddEditTaskActivity.intent(this, LocalDate.now(), id))
    }
}
