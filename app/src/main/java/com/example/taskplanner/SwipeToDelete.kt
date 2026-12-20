package com.example.taskplanner

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SwipeToDelete(
    private val rows: TaskAdapter,
    private val remove: (Task) -> Unit
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

    override fun getSwipeDirs(list: RecyclerView, holder: RecyclerView.ViewHolder): Int =
        if (holder.bindingAdapter === rows) super.getSwipeDirs(list, holder) else 0

    override fun onMove(list: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder) = false

    override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
        // Позиция внутри TaskAdapter не включает заголовки ConcatAdapter.
        val index = holder.bindingAdapterPosition
        val task = rows.currentList.getOrNull(index) ?: return
        // При повторной привязке без анимации RecyclerView может оставить translationX за краем.
        val list = holder.itemView.parent as? RecyclerView ?: return
        clearView(list, holder)
        val context = holder.itemView.context
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.delete_title)
            .setMessage(context.getString(R.string.delete_description, task.title))
            .setNegativeButton(R.string.cancel_action, null)
            .setPositiveButton(R.string.delete) { _, _ -> remove(task) }
            .show()
    }
}
