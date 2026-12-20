package com.example.taskplanner

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.RadioGroup
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsDialog : DialogFragment() {
    private val model get() = ViewModelProvider(requireActivity())[TaskViewModel::class.java]

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val settings = PlannerSettings(requireContext())
        val content = layoutInflater.inflate(R.layout.dialog_settings, null)
        val theme = content.findViewById<MaterialSwitch>(R.id.darkMode)
        val group = content.findViewById<RadioGroup>(R.id.orderGroup)
        theme.isChecked = settings.dark
        group.check(when (settings.order) {
            TaskOrder.TIME -> R.id.byTime
            TaskOrder.TITLE -> R.id.byTitle
            TaskOrder.PENDING -> R.id.pendingFirst
        })
        content.findViewById<View>(R.id.manageNotifications).setOnClickListener {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
            startActivity(intent)
        }
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings)
            .setView(content)
            .setNegativeButton(R.string.cancel_action, null)
            .setPositiveButton(R.string.apply_settings) { _, _ ->
                val choice = when (group.checkedRadioButtonId) {
                    R.id.byTitle -> TaskOrder.TITLE
                    R.id.pendingFirst -> TaskOrder.PENDING
                    else -> TaskOrder.TIME
                }
                model.order.value = choice
                val dark = theme.isChecked
                // Смена темы пересоздаёт Activity. Закрываем диалог до сохранения состояния фрагментов.
                dismissNow()
                settings.save(dark, choice)
            }
            .create()
    }
}
