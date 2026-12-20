package com.example.taskplanner

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.NestedScrollView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

class AddEditTaskActivity : AppCompatActivity() {
    private val model by viewModels<TaskViewModel>()
    private val recordId by lazy { intent.getIntExtra(EXTRA_ID, 0) }
    private lateinit var titleLayout: TextInputLayout
    private lateinit var titleInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var dateButton: MaterialButton
    private lateinit var timeButton: MaterialButton
    private lateinit var saveButton: MaterialButton

    private var day: LocalDate? = null
    private var time: LocalTime? = null
    private var isDone = false
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_edit_task)
        setupForm()
        when {
            savedInstanceState?.getBoolean("ready") == true -> {
                // Текст и позицию курсора EditText восстанавливает по android:id.
                day = readDate(savedInstanceState.getString(EXTRA_DATE))
                time = readTime(savedInstanceState.getString("time"))
                isDone = savedInstanceState.getBoolean("done")
                ready = true
            }
            recordId == 0 -> {
                day = readDate(intent.getStringExtra(EXTRA_DATE))
                time = defaultTime()
                ready = true
            }
            else -> loadTask()
        }
        showSchedule()
        updateControls()
        observeSave()
    }

    private fun setupForm() {
        val root = findViewById<View>(R.id.editorRoot)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val mask = WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            val space = insets.getInsets(mask)
            view.setPadding(space.left, space.top, space.right, space.bottom)
            insets
        }
        titleLayout = findViewById(R.id.editorTitleLayout)
        titleInput = findViewById(R.id.taskTitleInput)
        descriptionInput = findViewById(R.id.taskDescriptionInput)
        dateButton = findViewById(R.id.taskDateInput)
        timeButton = findViewById(R.id.taskTimeInput)
        saveButton = findViewById(R.id.saveTaskButton)

        if (recordId != 0) findViewById<TextView>(R.id.editorHeading).setText(R.string.editor_edit_task)
        findViewById<View>(R.id.editorBack).setOnClickListener { finish() }
        titleInput.doAfterTextChanged { if (!it.isNullOrBlank()) titleLayout.error = null }
        dateButton.setOnClickListener { DateDialog().show(supportFragmentManager, "date") }
        timeButton.setOnClickListener { TimeDialog().show(supportFragmentManager, "time") }
        saveButton.setOnClickListener { saveTask() }

        // При крупном шрифте или узком окне оставляем каждому полю целую строку.
        val config = resources.configuration
        if (minOf(620, config.screenWidthDp) < 190 + 160 * config.fontScale) {
            findViewById<LinearLayout>(R.id.editorPickers).orientation = LinearLayout.VERTICAL
            for (button in listOf(dateButton, timeButton)) {
                button.updateLayoutParams<LinearLayout.LayoutParams> {
                    width = LinearLayout.LayoutParams.MATCH_PARENT
                    weight = 0f
                }
            }
        }
    }

    private fun loadTask() = lifecycleScope.launch {
        val task = try {
            model.findTask(recordId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Toast.makeText(this@AddEditTaskActivity, R.string.editor_load_error, Toast.LENGTH_LONG).show()
            finish()
            return@launch
        }
        if (task == null) {
            Toast.makeText(this@AddEditTaskActivity, R.string.editor_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return@launch
        }
        titleInput.setText(task.title)
        descriptionInput.setText(task.description)
        day = readDate(task.date)
        time = readTime(task.time)
        isDone = task.isDone
        ready = true
        showSchedule()
        updateControls()
    }

    private fun showSchedule() {
        dateButton.text = day?.format(DATE) ?: getString(R.string.editor_pick_date)
        timeButton.text = time?.format(TIME) ?: getString(R.string.editor_pick_time)
        dateButton.contentDescription = getString(R.string.editor_date, dateButton.text)
        timeButton.contentDescription = getString(R.string.editor_time, timeButton.text)
        findViewById<View>(R.id.editorScheduleError).isVisible = ready && (day == null || time == null)
    }

    private fun saveTask() {
        if (!ready || model.saving.value || model.saved.value) return
        val title = titleInput.text.toString().trim()
        if (title.isBlank()) {
            titleLayout.error = getString(R.string.editor_missing_title)
            titleInput.requestFocus()
            findViewById<NestedScrollView>(R.id.editorScroll).smoothScrollTo(0, 0)
            return
        }
        val date = day ?: return
        val clock = time ?: return
        val task = Task(
            id = recordId,
            title = title,
            description = descriptionInput.text.toString().trim(),
            date = date.format(DATE),
            time = clock.format(TIME),
            isDone = isDone
        )
        if (recordId == 0) model.addTask(task) else model.updateTask(task)
    }

    private fun observeSave() = lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { model.saving.collect { updateControls() } }
            launch {
                model.saveError.collect { failed ->
                    findViewById<View>(R.id.editorSaveError).isVisible = failed
                }
            }
            launch {
                model.saved.collect { saved ->
                    if (saved) {
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_DATE, day?.format(DATE)))
                        finish()
                    }
                }
            }
        }
    }

    private fun updateControls() {
        val saving = model.saving.value
        val enabled = ready && !saving && !model.saved.value
        titleInput.isEnabled = enabled
        descriptionInput.isEnabled = enabled
        dateButton.isEnabled = enabled
        timeButton.isEnabled = enabled
        saveButton.isEnabled = enabled
        saveButton.setText(if (saving) R.string.editor_saving else R.string.editor_save)
        findViewById<View>(R.id.editorBack).isEnabled = !saving
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("ready", ready)
        outState.putString(EXTRA_DATE, day?.format(DATE))
        outState.putString("time", time?.format(TIME))
        outState.putBoolean("done", isDone)
        super.onSaveInstanceState(outState)
    }

    private fun defaultTime(): LocalTime {
        if (day != LocalDate.now()) return LocalTime.of(9, 0)
        val hour = LocalTime.now().hour
        return if (hour < 23) LocalTime.of(hour + 1, 0) else LocalTime.of(23, 59)
    }

    // DialogFragment восстанавливает открытый диалог вместе с выбранным значением.
    class DateDialog : DialogFragment() {
        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
            val editor = requireActivity() as AddEditTaskActivity
            val date = editor.day ?: LocalDate.now()
            return DatePickerDialog(editor, { _, year, month, dayOfMonth ->
                editor.day = LocalDate.of(year, month + 1, dayOfMonth)
                editor.showSchedule()
            }, date.year, date.monthValue - 1, date.dayOfMonth)
        }
    }

    class TimeDialog : DialogFragment() {
        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
            val editor = requireActivity() as AddEditTaskActivity
            val clock = editor.time ?: editor.defaultTime()
            return TimePickerDialog(editor, { _, hour, minute ->
                editor.time = LocalTime.of(hour, minute)
                editor.showSchedule()
            }, clock.hour, clock.minute, true)
        }
    }

    companion object {
        private const val EXTRA_ID = "task_id"
        private const val EXTRA_DATE = "date"
        private val DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT)
        private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT)

        private fun readDate(text: String?) = text?.let { runCatching { LocalDate.parse(it, DATE) }.getOrNull() }
        private fun readTime(text: String?) = text?.let { runCatching { LocalTime.parse(it, TIME) }.getOrNull() }

        fun intent(context: Context, day: LocalDate, id: Int = 0): Intent =
            Intent(context, AddEditTaskActivity::class.java)
                .putExtra(EXTRA_DATE, day.format(DATE))
                .putExtra(EXTRA_ID, id)
    }
}
