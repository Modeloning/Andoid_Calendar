package com.example.taskplanner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate
import java.time.YearMonth

class MonthAdapter(
    private val onDay: (LocalDate) -> Unit,
    private val onMonth: (Long) -> Unit
) : RecyclerView.Adapter<MonthAdapter.MonthHolder>() {
    private var selected = LocalDate.now()
    private var marked = emptySet<LocalDate>()

    class MonthHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.monthTitle)
        val days: RecyclerView = view.findViewById(R.id.days)
    }

    override fun getItemCount() = 1

    fun show(day: LocalDate, markers: Set<LocalDate>) {
        selected = day
        marked = markers
        notifyItemChanged(0)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MonthHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_month, parent, false)
        return MonthHolder(view).apply {
            days.layoutManager = object : GridLayoutManager(view.context, 7) {
                override fun canScrollVertically() = false
            }
            days.itemAnimator = null
            view.findViewById<View>(R.id.previousMonth).setOnClickListener { onMonth(-1) }
            view.findViewById<View>(R.id.nextMonth).setOnClickListener { onMonth(1) }
        }
    }

    override fun onBindViewHolder(holder: MonthHolder, position: Int) {
        holder.title.text = selected.format(PlannerDates.heading).replaceFirstChar { it.uppercase() }
        holder.days.adapter = DaysAdapter(selected, marked, onDay)
    }
}

private class DaysAdapter(
    private val selected: LocalDate,
    private val marked: Set<LocalDate>,
    private val onDay: (LocalDate) -> Unit
) : RecyclerView.Adapter<DaysAdapter.Cell>() {
    private val days = PlannerDates.cells(YearMonth.from(selected))
    private val today = LocalDate.now()
    class Cell(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemCount() = days.size + 7
    override fun getItemViewType(position: Int) =
        if (position < 7) R.layout.item_weekday else R.layout.item_day

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Cell(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: Cell, position: Int) {
        val view = holder.itemView
        if (position < 7) {
            (view as TextView).text = view.resources.getStringArray(R.array.short_week)[position]
            return
        }
        val date = days[position - 7]
        view.visibility = if (date == null) View.INVISIBLE else View.VISIBLE
        if (date == null) return
        val number = view.findViewById<TextView>(R.id.dayNumber)
        val dot = view.findViewById<View>(R.id.marker)
        val active = date == selected
        number.text = view.context.getString(R.string.day_number, date.dayOfMonth)
        number.isSelected = active
        number.setTextColor(view.context.getColor(if (active) R.color.on_accent else R.color.board_ink))
        number.setBackgroundResource(when (date) {
            selected -> R.drawable.selected_day
            today -> R.drawable.current_day
            else -> 0
        })
        dot.isVisible = date in marked
        dot.setBackgroundResource(if (active) R.drawable.dot_selected else R.drawable.dot)
        val label = date.format(PlannerDates.full)
        number.contentDescription = if (date in marked) view.context.getString(R.string.day_with_tasks, label) else label
        number.setOnClickListener { onDay(date) }
    }
}
