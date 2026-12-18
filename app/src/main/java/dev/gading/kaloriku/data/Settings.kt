package dev.gading.kaloriku.data

import android.content.Context

/** What the person sets on the Settings screen, kept in SharedPreferences. */
class Settings(context: Context) {
  private val prefs = context.getSharedPreferences("kaloriku_settings", Context.MODE_PRIVATE)

  var dailyTargetKcal: Int
    get() = prefs.getInt(KEY_TARGET, DailyTarget.DEFAULT)
    set(value) = prefs.edit().putInt(KEY_TARGET, value).apply()

  fun clear() = prefs.edit().clear().apply()

  private companion object {
    const val KEY_TARGET = "daily_target_kcal"
  }
}

/** The daily kcal target: its limits and how the form's text becomes a number. */
object DailyTarget {
  const val DEFAULT = 2000
  const val MIN = 1000
  const val MAX = 5000

  /**
   * The target typed into the form, or null when it is not a whole number between [MIN] and [MAX].
   * Thousands separators ("2.000", "2 000") are accepted; a decimal part or a sign is not.
   */
  fun parse(input: String): Int? {
    val text = input.trim().replace(Regex("""(?<=\d)[. ](?=\d{3}\b)"""), "")
    if (!text.matches(Regex("""\d{1,6}"""))) return null
    return text.toInt().takeIf { it in MIN..MAX }
  }
}

/** The three goals of the Settings screen; choosing one fills the kcal field. */
enum class Goal(val kcal: Int) {
  LOSE(1700),
  KEEP(2000),
  GAIN(2400);

  companion object {
    fun forTarget(kcal: Int?): Goal? = entries.firstOrNull { it.kcal == kcal }
  }
}
