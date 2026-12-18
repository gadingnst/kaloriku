package dev.gading.kaloriku.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import dev.gading.kaloriku.BuildConfig
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.data.Meal
import dev.gading.kaloriku.databinding.ActivityHistoryBinding
import dev.gading.kaloriku.demo.DemoLog
import dev.gading.kaloriku.databinding.ItemDayBinding
import dev.gading.kaloriku.databinding.ItemMealBinding
import dev.gading.kaloriku.databinding.ItemWeekBarBinding
import dev.gading.kaloriku.util.Days
import dev.gading.kaloriku.util.Format
import dev.gading.kaloriku.util.Week
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/** History: the kcal of the last seven days as bars against the target, and a card per earlier day. */
class HistoryActivity : BaseActivity() {
  private lateinit var binding: ActivityHistoryBinding
  private lateinit var bars: List<ItemWeekBarBinding>
  private lateinit var adapter: DayAdapter

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityHistoryBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root, bottoms = listOf(binding.nav.navBar, binding.scroll))
    BottomNav.bind(binding.nav, this, BottomNav.Tab.HISTORY)

    bars = List(Week.DAYS) { ItemWeekBarBinding.inflate(layoutInflater, binding.week, true) }
    adapter = DayAdapter(ServiceLocator.clock.zone) { startActivity(DetailActivity.intent(this, it.id)) }
    binding.days.adapter = adapter
    binding.days.itemAnimator = null

    // The demo week (real photos, real model answers) is a debugging aid for an empty log; the release build has none.
    binding.seedSamples.isVisible = BuildConfig.DEBUG
    binding.seedSamples.setOnClickListener {
      lifecycleScope.launch { DemoLog.replaceLog(this@HistoryActivity, ServiceLocator.database(this@HistoryActivity).mealDao(), ServiceLocator.clock) }
    }

    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        val log = ServiceLocator.mealLog(this@HistoryActivity)
        val today = log.today()
        val target = ServiceLocator.settings(this@HistoryActivity).dailyTargetKcal
        combine(log.observeDayTotals(Week.firstDay(today)), log.observeBefore(today)) { totals, meals ->
          Week.of(today, totals, target) to DayCard.of(meals, target)
        }.collect { (week, days) -> render(week, days, target) }
      }
    }
  }

  private fun render(week: Week, days: List<DayCard>, targetKcal: Int) {
    binding.range.text = Days.range(week.from, week.to)
    binding.average.isVisible = week.averageKcal != null
    binding.average.text = week.averageKcal?.let { getString(R.string.week_average, Format.int(it)) }
    binding.legendUnder.text = getString(R.string.legend_under, Format.int(targetKcal))

    val trackHeight = resources.getDimensionPixelSize(R.dimen.week_track_height)
    val minBar = resources.getDimensionPixelSize(R.dimen.week_bar_min)
    week.bars.forEachIndexed { index, bar ->
      val column = bars[index]
      val color = when {
        bar.kcal == 0 -> R.color.line
        bar.over -> R.color.accent
        else -> R.color.primary
      }
      column.bar.backgroundTintList = ContextCompat.getColorStateList(this, color)
      column.bar.alpha = if (bar.isToday && bar.kcal > 0) 0.55f else 1f
      column.bar.updateLayoutParams { height = (trackHeight * bar.fraction).roundToInt().coerceAtLeast(minBar) }
      column.label.text = Days.shortDayName(bar.date)
      column.label.setTextColor(ContextCompat.getColor(this, if (bar.isToday) R.color.ink else R.color.muted))
      column.label.paint.isFakeBoldText = bar.isToday
      column.root.contentDescription = getString(
        if (bar.isToday) R.string.week_bar_today_description else R.string.week_bar_description,
        Days.dayName(bar.date), Format.int(bar.kcal),
      )
    }

    binding.empty.isVisible = days.isEmpty()
    binding.days.isVisible = days.isNotEmpty()
    adapter.submit(days)
  }
}

/** One earlier day of the log, as its card shows it. */
data class DayCard(val date: LocalDate, val meals: List<Meal>, val targetKcal: Int) {
  val totalKcal: Int get() = meals.sumOf { it.kcal }
  val over: Boolean get() = totalKcal > targetKcal

  companion object {
    /** [meals] come newest day first; the cards keep that order. */
    fun of(meals: List<Meal>, targetKcal: Int): List<DayCard> =
      meals.groupBy { it.day }.map { (day, ofDay) -> DayCard(LocalDate.parse(day), ofDay, targetKcal) }
  }
}

/** The day cards. The newest day starts open, as in the mockup; a tap on a card's header opens or closes it. */
class DayAdapter(private val zone: ZoneId, private val onMealClick: (Meal) -> Unit) : RecyclerView.Adapter<DayAdapter.Holder>() {
  class Holder(val card: ItemDayBinding) : RecyclerView.ViewHolder(card.root)

  private var days: List<DayCard> = emptyList()
  private val toggled = mutableSetOf<LocalDate>()

  fun submit(newDays: List<DayCard>) {
    days = newDays
    @Suppress("NotifyDataSetChanged") // A handful of cards, each rebuilt from its meals anyway.
    notifyDataSetChanged()
  }

  /** Open unless toggled for the newest day, closed unless toggled for the others. */
  private fun isOpen(position: Int) = (position == 0) != (days[position].date in toggled)

  override fun getItemCount() = days.size

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
    Holder(ItemDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

  override fun onBindViewHolder(holder: Holder, position: Int) {
    val day = days[position]
    val card = holder.card
    val context = card.root.context
    val open = isOpen(position)
    card.date.text = Days.pretty(day.date)
    card.total.text = context.getString(R.string.kcal_value, Format.int(day.totalKcal))
    card.total.chipStyle(warn = day.over)
    card.summary.isVisible = !open
    val difference = Format.int(abs(day.targetKcal - day.totalKcal))
    card.summary.text = when {
      day.over -> context.getString(R.string.day_over, day.meals.size, difference)
      day.totalKcal == day.targetKcal -> context.getString(R.string.day_on_target, day.meals.size)
      else -> context.getString(R.string.day_under, day.meals.size, difference)
    }
    card.header.setOnClickListener {
      if (!toggled.add(day.date)) toggled.remove(day.date)
      notifyItemChanged(holder.bindingAdapterPosition)
    }
    card.meals.removeAllViews()
    card.meals.isVisible = open
    if (open) {
      day.meals.forEach { meal ->
        val row = ItemMealBinding.inflate(LayoutInflater.from(context), card.meals, true)
        MealRow.bind(row, meal, zone, showDivider = true, showMacros = true, onClick = onMealClick)
      }
    }
  }
}
