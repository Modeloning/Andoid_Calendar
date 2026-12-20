package com.example.taskplanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val model by viewModels<TaskViewModel>()
    private lateinit var list: RecyclerView
    private lateinit var box: SearchView

    private val closeSearch = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = search(false)
    }

    private fun search(enabled: Boolean, focus: Boolean = false) {
        val changed = model.search.value != enabled
        model.setSearch(enabled)
        closeSearch.isEnabled = enabled
        findViewById<View>(R.id.topBar).isVisible = !enabled
        findViewById<View>(R.id.searchBar).isVisible = enabled
        findViewById<View>(R.id.addTaskButton).isVisible = !enabled
        if (changed) list.scrollToPosition(0)
        if (!enabled || !focus) box.clearFocus()
        if (box.query.toString() != model.query.value) box.setQuery(model.query.value, false)
        if (focus) {
            box.requestFocus()
            box.post {
                val input = box.findViewById<View>(androidx.appcompat.R.id.search_src_text)
                getSystemService(InputMethodManager::class.java)?.showSoftInput(input, 0)
            }
        }
    }

    private fun positionAddButton() {
        val config = resources.configuration
        if (config.screenHeightDp >= 720) return
        // На низком экране плавающая кнопка могла перекрыть воскресенье или время задачи.
        val button = findViewById<FloatingActionButton>(R.id.addTaskButton)
        val bar = findViewById<LinearLayout>(R.id.topBar)
        (button.parent as ViewGroup).removeView(button)
        button.size = FloatingActionButton.SIZE_MINI
        button.backgroundTintList = getColorStateList(R.color.accent)
        button.imageTintList = getColorStateList(R.color.on_accent)
        val side = (48 * resources.displayMetrics.density).toInt()
        bar.addView(button, LinearLayout.LayoutParams(side, side))
        if (config.screenWidthDp < 420) findViewById<TextView>(R.id.titleText).setText(R.string.short_title)
        list.setPadding(0, 0, 0, side / 3)
    }

    private fun setupActions() {
        positionAddButton()
        box = findViewById(R.id.searchBox)
        onBackPressedDispatcher.addCallback(this, closeSearch)
        findViewById<View>(R.id.openSearch).setOnClickListener { search(true, focus = true) }
        findViewById<View>(R.id.closeSearch).setOnClickListener { search(false) }
        for (id in listOf(R.id.settings, R.id.searchSettings)) {
            findViewById<View>(id).setOnClickListener {
                box.clearFocus()
                SettingsDialog().show(supportFragmentManager, "settings")
            }
        }
        search(model.search.value)
        box.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextChange(newText: String): Boolean {
                model.setQuery(newText)
                list.scrollToPosition(0)
                return true
            }
            override fun onQueryTextSubmit(query: String): Boolean {
                box.clearFocus()
                return true
            }
        })
    }

    private val editor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            search(false)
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
            prefs.edit { putBoolean("notification_prompt", true) }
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
            search(false)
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
            panel.setPadding(0, 0, 0, maxOf(bars.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom))
            insets
        }
        val calendar = MonthAdapter(model::select, model::shiftMonth)
        val overview = OverviewAdapter()
        val rows = TaskAdapter({ openEditor(it.id) }, model::updateTask)
        list = findViewById(R.id.tasksRecyclerView)
        list.layoutManager = LinearLayoutManager(this)
        val sections = ConcatAdapter(calendar, overview, rows)
        list.adapter = sections
        setupActions()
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
                        val heading = if (page.search) {
                            sections.removeAdapter(calendar)
                            getString(if (page.query.isBlank()) R.string.all_tasks else R.string.matches)
                        } else {
                            if (calendar !in sections.adapters) sections.addAdapter(0, calendar)
                            calendar.show(page.date, page.marks)
                            val date = page.date.format(PlannerDates.day)
                            if (page.date == LocalDate.now()) getString(R.string.today_label, date) else date
                        }
                        rows.showDate = page.search
                        overview.show(heading, page)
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
