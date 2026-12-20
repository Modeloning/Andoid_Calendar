package com.example.taskplanner

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

class AddTaskActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)

        val titleInput = findViewById<EditText>(R.id.taskTitleInput)
        val descriptionInput = findViewById<EditText>(R.id.taskDescriptionInput)
        val dateInput = findViewById<EditText>(R.id.taskDateInput)
        val dateFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)

        findViewById<Button>(R.id.saveTaskButton).setOnClickListener {
            val title = titleInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()
            val date = dateInput.text.toString().trim()

            if (title.isBlank()) {
                titleInput.error = getString(R.string.enter_title)
                titleInput.requestFocus()
                return@setOnClickListener
            }
            try {
                LocalDate.parse(date, dateFormat)
            } catch (_: DateTimeParseException) {
                dateInput.error = getString(R.string.invalid_date)
                dateInput.requestFocus()
                return@setOnClickListener
            }

            val resultIntent = Intent()
            resultIntent.putExtra("title", title)
            resultIntent.putExtra("description", description)
            resultIntent.putExtra("date", date)
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }
}
