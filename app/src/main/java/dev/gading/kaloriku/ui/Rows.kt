package dev.gading.kaloriku.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.isVisible
import coil.load
import dev.gading.kaloriku.R
import dev.gading.kaloriku.data.Meal
import dev.gading.kaloriku.databinding.ItemDetectedBinding
import dev.gading.kaloriku.databinding.ItemMealBinding
import dev.gading.kaloriku.databinding.ViewTagBinding
import dev.gading.kaloriku.databinding.ViewTotalsBinding
import dev.gading.kaloriku.llm.Confidence
import dev.gading.kaloriku.util.Days
import dev.gading.kaloriku.util.Format
import dev.gading.kaloriku.util.MealType
import dev.gading.kaloriku.util.Totals
import java.io.File
import java.time.ZoneId
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** A string resource with `<b>` parts: bold, and in [boldColor] when one is given. */
fun Context.styled(html: String, @ColorRes boldColor: Int? = null): CharSequence {
  val text = SpannableString(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY))
  if (boldColor != null) {
    val color = ContextCompat.getColor(this, boldColor)
    text.getSpans(0, text.length, StyleSpan::class.java).filter { it.style == Typeface.BOLD }.forEach {
      text.setSpan(ForegroundColorSpan(color), text.getSpanStart(it), text.getSpanEnd(it), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
  }
  return text
}

/** A chip in the green or the orange of the mockup's `.chip` and `.chip.warn`. */
fun TextView.chipStyle(warn: Boolean) {
  backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, if (warn) R.color.accent_soft else R.color.primary_soft))
  setTextColor(ContextCompat.getColor(context, if (warn) R.color.accent_ink else R.color.primary))
}

/** One meal of the log, as Today and the History day cards list it. */
object MealRow {
  private val tileColors = intArrayOf(0xFF8A6114.toInt(), 0xFF9C4223.toInt(), 0xFF7A5236.toInt(), 0xFF86561A.toInt(), 0xFF6E5020.toInt(), 0xFF4F7B3A.toInt())

  fun bind(row: ItemMealBinding, meal: Meal, zone: ZoneId, showDivider: Boolean, showMacros: Boolean, onClick: (Meal) -> Unit) {
    val context = row.root.context
    row.divider.isVisible = showDivider
    row.name.text = meal.title
    row.sub.text = context.getString(R.string.meal_sub, MealType.at(meal.createdAt, zone).label, Days.time(meal.createdAt, zone))
    row.macros.isVisible = showMacros
    row.macros.text = context.getString(
      R.string.macros_short,
      Format.int(meal.proteinG.roundToInt()), Format.int(meal.carbsG.roundToInt()), Format.int(meal.fatG.roundToInt()),
    )
    row.kcal.text = context.getString(R.string.kcal_value, Format.int(meal.kcal))
    // The tile with the food's name stands behind the photo: it is what shows for a meal that has none.
    row.thumbLabel.text = tileLabel(meal.title)
    row.thumbLabel.backgroundTintList = ColorStateList.valueOf(tileColors[meal.title.hashCode().absoluteValue % tileColors.size])
    val photo = meal.photoPath?.let(::File)?.takeIf(File::exists)
    row.thumb.isVisible = photo != null
    if (photo != null) row.thumb.load(photo) { crossfade(true) }
    row.root.setOnClickListener { onClick(meal) }
  }

  /** The first two words of the title, one per line: "Bubur\nayam", and "Gado-\ngado" for a hyphenated one. */
  fun tileLabel(title: String): String =
    title.replace("-", "- ").split(' ', '+').filter { it.isNotBlank() }.take(2).joinToString("\n")
}

/** One detected food: name, kcal, description, P/K/L chips, tags and its portion. */
object ItemRow {
  fun bind(
    row: ItemDetectedBinding,
    name: String,
    description: String,
    tags: List<String>,
    portion: String,
    kcal: Int,
    proteinG: Double,
    carbsG: Double,
    fatG: Double,
    showDivider: Boolean,
  ) {
    val context = row.root.context
    row.divider.isVisible = showDivider
    row.name.text = name
    row.kcal.text = context.getString(R.string.kcal_value, Format.int(kcal))
    row.description.isVisible = description.isNotBlank()
    row.description.text = description
    row.protein.text = context.getString(R.string.chip_protein, Format.decimal(proteinG))
    row.carbs.text = context.getString(R.string.chip_carbs, Format.decimal(carbsG))
    row.fat.text = context.getString(R.string.chip_fat, Format.decimal(fatG))
    row.portion.text = portion.ifBlank { context.getString(R.string.portion_unknown) }
    if (row.chips.childCount != MACRO_CHIPS + tags.size) {
      row.chips.removeViews(MACRO_CHIPS, row.chips.childCount - MACRO_CHIPS)
      tags.forEach { tag ->
        ViewTagBinding.inflate(LayoutInflater.from(context), row.chips, true).root.text = tag
      }
    }
  }

  private const val MACRO_CHIPS = 3
}

/** The total card of Result and Detail. */
object TotalsCard {
  fun bind(card: ViewTotalsBinding, totals: Totals, confidence: Confidence) {
    val context = card.root.context
    card.total.text = context.getString(R.string.kcal_value, Format.int(totals.kcal))
    card.confidence.text = context.getString(R.string.confidence, confidence.label)
    card.confidence.chipStyle(warn = confidence != Confidence.HIGH)
    card.totalMacros.text = context.styled(
      context.getString(R.string.totals_macros, Format.decimal(totals.proteinG), Format.decimal(totals.carbsG), Format.decimal(totals.fatG))
    )
  }
}

fun View.show(visible: Boolean) {
  isVisible = visible
}
