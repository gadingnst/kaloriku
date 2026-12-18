package dev.gading.kaloriku.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.data.Meal
import dev.gading.kaloriku.data.Nickname
import dev.gading.kaloriku.databinding.ActivityMainBinding
import dev.gading.kaloriku.databinding.ItemMealBinding
import dev.gading.kaloriku.databinding.ViewMacroBarBinding
import dev.gading.kaloriku.util.DaySummary
import dev.gading.kaloriku.util.Days
import dev.gading.kaloriku.util.Format
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.ZoneId
import kotlin.math.roundToInt

/** Today: the kcal ring against the target, the macro bars and the meals logged today. */
class MainActivity : BaseActivity() {
  private lateinit var binding: ActivityMainBinding
  private lateinit var adapter: MealAdapter

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root, bottoms = listOf(binding.nav.navBar, binding.scroll))

    adapter = MealAdapter(ServiceLocator.clock.zone) { startActivity(DetailActivity.intent(this, it.id)) }
    binding.meals.adapter = adapter
    binding.meals.itemAnimator = null
    binding.settings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
    binding.scan.setOnClickListener { startActivity(Intent(this, CaptureActivity::class.java)) }
    BottomNav.bind(binding.nav, this, BottomNav.Tab.TODAY)

    // Started again on every return to this screen: the name or target may have changed in Settings, or the day rolled over.
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        val log = ServiceLocator.mealLog(this@MainActivity)
        val today = log.today()
        val settings = ServiceLocator.settings(this@MainActivity)
        val target = settings.dailyTargetKcal
        binding.date.text = Days.pretty(today)
        binding.greeting.text = Nickname.greeting(settings.nickname)
        log.observeDay(today).collect { meals -> render(meals, target) }
      }
    }
  }

  private fun render(meals: List<Meal>, targetKcal: Int) {
    val summary = DaySummary.of(meals, targetKcal)
    Timber.d("Today: %d meals, %d of %d kcal", meals.size, summary.totalKcal, targetKcal)

    binding.totalKcal.text = Format.int(summary.totalKcal)
    binding.ofTarget.text = getString(R.string.of_target, Format.int(targetKcal))
    binding.ring.contentDescription = getString(R.string.ring_description, Format.int(summary.totalKcal), Format.int(targetKcal))
    binding.ringProgress.setIndicatorColor(color(if (summary.overTarget) R.color.accent else R.color.primary))
    binding.ringProgress.setProgressCompat(summary.percent, true)

    val targets = summary.macroTargets
    binding.protein.bind(R.string.macro_protein, R.color.protein, summary.proteinG, targets.proteinG)
    binding.carbs.bind(R.string.macro_carbs, R.color.carbs, summary.carbsG, targets.carbsG)
    binding.fat.bind(R.string.macro_fat, R.color.fat, summary.fatG, targets.fatG)

    binding.remaining.text = when {
      summary.overTarget -> styled(getString(R.string.over_target, Format.int(summary.differenceKcal)), R.color.accent_ink)
      summary.differenceKcal == 0 -> styled(getString(R.string.remaining_none), R.color.primary)
      else -> styled(getString(R.string.remaining, Format.int(summary.differenceKcal)), R.color.primary)
    }

    binding.mealCount.isVisible = meals.isNotEmpty()
    binding.mealCount.text = getString(R.string.meal_count, meals.size)
    binding.empty.isVisible = meals.isEmpty()
    binding.meals.isVisible = meals.isNotEmpty()
    adapter.submitList(meals)
  }

  private fun ViewMacroBarBinding.bind(labelRes: Int, @ColorRes colorRes: Int, grams: Double, targetG: Int) {
    label.setText(labelRes)
    value.text = getString(R.string.macro_progress, Format.int(grams.roundToInt()), Format.int(targetG))
    bar.setIndicatorColor(color(colorRes))
    bar.setProgressCompat(DaySummary.percentOf(grams, targetG), true)
  }

  private fun color(@ColorRes res: Int) = ContextCompat.getColor(this, res)

  companion object {
    /** Back to Today from anywhere, dropping the screens above it. */
    fun home(context: Context): Intent =
      Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
  }
}

class MealAdapter(private val zone: ZoneId, private val onClick: (Meal) -> Unit) : ListAdapter<Meal, MealAdapter.Holder>(Diff) {
  class Holder(val row: ItemMealBinding) : RecyclerView.ViewHolder(row.root)

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
    Holder(ItemMealBinding.inflate(LayoutInflater.from(parent.context), parent, false))

  override fun onBindViewHolder(holder: Holder, position: Int) =
    MealRow.bind(holder.row, getItem(position), zone, showDivider = position > 0, showMacros = false, onClick = onClick)

  private object Diff : DiffUtil.ItemCallback<Meal>() {
    override fun areItemsTheSame(oldItem: Meal, newItem: Meal) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Meal, newItem: Meal) = oldItem == newItem
  }
}
