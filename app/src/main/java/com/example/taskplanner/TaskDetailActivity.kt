package com.example.taskplanner

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class TaskDetailActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ID = "task_id"
        const val EXTRA_DONE = "completed"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_detail)

        val id = intent.getIntExtra(EXTRA_ID, -1)
        val task = demoTasks.byId(id)
        if (task == null) {
            finish()
            return
        }

        findViewById<TextView>(R.id.detailTitle).text = task.title
        findViewById<TextView>(R.id.detailDate).text = getString(R.string.date_prefix, task.dateAndTime)
        findViewById<TextView>(R.id.detailDescription).text = task.description
        findViewById<TextView>(R.id.detailStatus).setText(
            if (task.isDone) R.string.task_done else R.string.task_not_done
        )

        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
        val completeButton = findViewById<Button>(R.id.completeButton)
        completeButton.setText(if (task.isDone) R.string.mark_not_done else R.string.mark_done)
        completeButton.setOnClickListener {
            val result = Intent()
            result.putExtra(EXTRA_ID, task.id)
            result.putExtra(EXTRA_DONE, !task.isDone)
            setResult(RESULT_OK, result)
            finish()
        }
    }
}
