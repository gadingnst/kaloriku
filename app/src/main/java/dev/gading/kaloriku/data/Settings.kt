package dev.gading.kaloriku.data

import android.content.Context
import dev.gading.kaloriku.BuildConfig

/** What the person sets on the Settings screen, kept in SharedPreferences. */
class Settings(context: Context) {
  private val prefs = context.getSharedPreferences("kaloriku_settings", Context.MODE_PRIVATE)

  var dailyTargetKcal: Int
    get() = prefs.getInt(KEY_TARGET, DEFAULT_TARGET)
    set(value) = prefs.edit().putInt(KEY_TARGET, value).apply()

  var baseUrl: String
    get() = prefs.getString(KEY_BASE_URL, null) ?: BuildConfig.DEFAULT_BASE_URL
    set(value) = prefs.edit().putString(KEY_BASE_URL, value).apply()

  var model: String
    get() = prefs.getString(KEY_MODEL, null) ?: BuildConfig.DEFAULT_MODEL
    set(value) = prefs.edit().putString(KEY_MODEL, value).apply()

  fun clear() = prefs.edit().clear().apply()

  companion object {
    const val DEFAULT_TARGET = 2000
    const val MIN_TARGET = 800
    const val MAX_TARGET = 6000
    private const val KEY_TARGET = "daily_target_kcal"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_MODEL = "model"
  }
}
