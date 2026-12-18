package dev.gading.kaloriku.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.data.MealWithItems
import dev.gading.kaloriku.databinding.ActivityDetailBinding
import dev.gading.kaloriku.databinding.ItemDetectedBinding
import dev.gading.kaloriku.llm.Confidence
import dev.gading.kaloriku.util.Days
import dev.gading.kaloriku.util.Format
import dev.gading.kaloriku.util.MealType
import dev.gading.kaloriku.util.Totals
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.time.LocalDate

/** One logged meal: its photo, totals and foods. It can be shared as text (an implicit intent) or deleted. */
class DetailActivity : BaseActivity() {
  private lateinit var binding: ActivityDetailBinding
  private var shown: MealWithItems? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityDetailBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root)
    binding.bar.title.setText(R.string.title_detail)
    binding.bar.back.setOnClickListener { finish() }
    binding.bar.action.isVisible = true
    binding.bar.action.setImageResource(R.drawable.ic_share)
    binding.bar.action.contentDescription = getString(R.string.action_share)
    binding.bar.action.setOnClickListener { shown?.let(::share) }
    binding.totals.totalLabel.isVisible = false
    binding.delete.setOnClickListener { shown?.let(::confirmDelete) }

    val id = intent.getLongExtra(EXTRA_MEAL_ID, -1)
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        ServiceLocator.mealLog(this@DetailActivity).observeMeal(id).collect { meal ->
          if (meal == null) {
            // Deleted here a moment ago, or an id that never existed.
            Timber.d("Meal %d is gone, closing its detail", id)
            finish()
          } else {
            render(meal)
          }
        }
      }
    }
  }

  private fun render(entry: MealWithItems) {
    shown = entry
    val meal = entry.meal
    val zone = ServiceLocator.clock.zone
    binding.content.isInvisible = false
    val photo = meal.photoPath?.let(::File)?.takeIf(File::exists)
    binding.photo.isVisible = photo != null
    if (photo != null) binding.photo.load(photo) { crossfade(true) }
    binding.mealTitle.text = meal.title
    binding.mealSub.text = subtitle(entry)
    TotalsCard.bind(binding.totals, Totals(meal.kcal, meal.proteinG, meal.carbsG, meal.fatG), Confidence.of(meal.confidence))

    binding.items.removeAllViews()
    entry.items.forEachIndexed { index, item ->
      val row = ItemDetectedBinding.inflate(LayoutInflater.from(this), binding.items, true)
      val portion = if (item.multiplier == 1.0) item.portion
      else getString(R.string.detail_portion, Format.multiplier(item.multiplier), item.portion.ifBlank { getString(R.string.portion_unknown) })
      ItemRow.bind(row, item.name, item.description, item.tags, portion, item.kcal, item.proteinG, item.carbsG, item.fatG, showDivider = index > 0)
      row.stepper.isVisible = false
    }
    Timber.d("Showing meal %d with %d items, zone %s", meal.id, entry.items.size, zone)
  }

  /** "Makan siang · 12.40 · Jumat, 18 Desember" */
  private fun subtitle(entry: MealWithItems): String {
    val zone = ServiceLocator.clock.zone
    val meal = entry.meal
    val time = getString(R.string.meal_sub, MealType.at(meal.createdAt, zone).label, Days.time(meal.createdAt, zone))
    return getString(R.string.meal_sub, time, Days.pretty(LocalDate.parse(meal.day)))
  }

  private fun share(entry: MealWithItems) {
    val send = Intent(Intent.ACTION_SEND)
      .setType("text/plain")
      .putExtra(Intent.EXTRA_TEXT, shareText(this, entry, subtitle(entry)))
    startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
  }

  private fun confirmDelete(entry: MealWithItems) {
    MaterialAlertDialogBuilder(this)
      .setTitle(R.string.delete_title)
      .setMessage(getString(R.string.delete_body, entry.meal.title, Days.pretty(LocalDate.parse(entry.meal.day))))
      .setNegativeButton(R.string.action_cancel, null)
      .setPositiveButton(R.string.delete_confirm) { _, _ -> delete(entry) }
      .show()
  }

  private fun delete(entry: MealWithItems) {
    lifecycleScope.launch {
      ServiceLocator.mealLog(this@DetailActivity).delete(entry.meal.id)
      entry.meal.photoPath?.let { File(it).delete() }
      Timber.i("Deleted meal %d", entry.meal.id)
      Toast.makeText(this@DetailActivity, R.string.deleted, Toast.LENGTH_SHORT).show()
      // The observer above closes the screen once the row is gone.
    }
  }

  companion object {
    const val EXTRA_MEAL_ID = "meal_id"

    fun intent(context: Context, mealId: Long): Intent =
      Intent(context, DetailActivity::class.java).putExtra(EXTRA_MEAL_ID, mealId)

    /** The meal as plain text, for a chat or a note. */
    fun shareText(context: Context, entry: MealWithItems, subtitle: String): String = buildString {
      val meal = entry.meal
      appendLine(meal.title)
      appendLine(subtitle)
      appendLine(
        context.getString(
          R.string.share_total, Format.int(meal.kcal),
          Format.decimal(meal.proteinG), Format.decimal(meal.carbsG), Format.decimal(meal.fatG),
        )
      )
      entry.items.forEach { appendLine(context.getString(R.string.share_item, it.name, Format.int(it.kcal))) }
      append(context.getString(R.string.share_footer))
    }
  }
}
