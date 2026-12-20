package com.example.taskplanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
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

    private val editor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            PlannerDates.parse(result.data?.getStringExtra("date"))?.let(model::select)
        }
    }

    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (!allowed) Toast.makeText(this, R.string.notifications_off, Toast.LENGTH_LONG).show()
    }

    private fun requestAlerts() {
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences("planner", MODE_PRIVATE)
        if (!prefs.getBoolean("notification_prompt", false)) {
            prefs.edit().putBoolean("notification_prompt", true).apply()
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openReminder(intent)
    }

    private fun openReminder(intent: Intent) {
        PlannerDates.parse(intent.getStringExtra("date"))?.let {
            model.select(it)
            findViewById<RecyclerView>(R.id.tasksRecyclerView).scrollToPosition(0)
        }
    }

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
        val calendar = MonthAdapter(model::select, model::shiftMonth)
        val overview = OverviewAdapter()
        val rows = TaskAdapter({ openEditor(it.id) }, model::updateTask)
        val list = findViewById<RecyclerView>(R.id.tasksRecyclerView)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = ConcatAdapter(calendar, overview, rows)
        list.itemAnimator = null
        findViewById<View>(R.id.today).setOnClickListener {
            model.select(LocalDate.now())
            list.scrollToPosition(0)
        }
        ItemTouchHelper(SwipeToDelete(rows, model::deleteTask)).attachToRecyclerView(list)
        findViewById<View>(R.id.addTaskButton).setOnClickListener { openEditor() }

        if (savedInstanceState == null) {
            openReminder(intent)
            requestAlerts()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    model.agenda.collect { page ->
                        calendar.show(page.date, page.marks)
                        val date = page.date.format(PlannerDates.day)
                        val heading = if (page.date == LocalDate.now()) getString(R.string.today_label, date) else date
                        overview.show(heading, page.tasks)
                        rows.submitList(page.tasks)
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
        editor.launch(AddEditTaskActivity.intent(this, model.selected, id))
    }
}
