package com.example.taskplanner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView

class OverviewAdapter : RecyclerView.Adapter<OverviewAdapter.Header>() {
    class Header(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.listTitle)
        val count: TextView = view.findViewById(R.id.count)
        val empty: TextView = view.findViewById(R.id.empty)
    }

    private var title = ""
    private var total = 0
    private var done = 0

    fun show(label: String, tasks: List<Task>) {
        title = label
        total = tasks.size
        done = tasks.count { it.isDone }
        notifyItemChanged(0)
    }

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Header(LayoutInflater.from(parent.context).inflate(R.layout.item_overview, parent, false))

    override fun onBindViewHolder(holder: Header, position: Int) = with(holder) {
        name.text = title
        count.isVisible = total > 0
        count.text = itemView.context.getString(R.string.progress_label, done, total)
        empty.isVisible = total == 0
    }
}
