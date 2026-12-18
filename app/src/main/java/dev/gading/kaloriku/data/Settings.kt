package dev.gading.kaloriku.data

import android.content.Context

/** What the person sets on the Settings screen, kept in SharedPreferences. */
class Settings(context: Context) {
  private val prefs = context.getSharedPreferences("kaloriku_settings", Context.MODE_PRIVATE)

  var dailyTargetKcal: Int
    get() = prefs.getInt(KEY_TARGET, DailyTarget.DEFAULT)
    set(value) = prefs.edit().putInt(KEY_TARGET, value).apply()

  /** What the Today screen calls the person; empty when they gave no name. */
  var nickname: String
    get() = prefs.getString(KEY_NICKNAME, null).orEmpty()
    set(value) = prefs.edit().putString(KEY_NICKNAME, Nickname.clean(value)).apply()

  fun clear() = prefs.edit().clear().apply()

  private companion object {
    const val KEY_TARGET = "daily_target_kcal"
    const val KEY_NICKNAME = "nickname"
  }
}

/** The name on the Settings form and the Today screen's greeting made from it. */
object Nickname {
  const val MAX_LENGTH = 20

  /** Trimmed, inner runs of spaces made one, cut to [MAX_LENGTH] characters without splitting an emoji. */
  fun clean(input: String): String {
    val text = input.trim().replace(Regex("\\s+"), " ")
    if (text.length <= MAX_LENGTH) return text
    val end = if (Character.isHighSurrogate(text[MAX_LENGTH - 1])) MAX_LENGTH - 1 else MAX_LENGTH
    return text.substring(0, end).trimEnd()
  }

  /** "Halo, Rina 👋", or "Halo 👋" when there is no name. */
  fun greeting(name: String): String = clean(name).let { if (it.isEmpty()) "Halo 👋" else "Halo, $it 👋" }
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
