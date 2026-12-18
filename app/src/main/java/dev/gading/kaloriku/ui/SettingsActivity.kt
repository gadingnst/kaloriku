package dev.gading.kaloriku.ui

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.data.DailyTarget
import dev.gading.kaloriku.data.Goal
import dev.gading.kaloriku.databinding.ActivitySettingsBinding
import timber.log.Timber

/** Settings: the name for the greeting, and the daily kcal target, typed or filled by choosing a goal. */
class SettingsActivity : BaseActivity() {
  private lateinit var binding: ActivitySettingsBinding

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivitySettingsBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root)
    binding.bar.title.setText(R.string.title_settings)
    binding.bar.back.setOnClickListener { finish() }

    val goals = mapOf(Goal.LOSE to binding.goalLose, Goal.KEEP to binding.goalKeep, Goal.GAIN to binding.goalGain)
    goals.forEach { (goal, button) ->
      button.setOnClickListener {
        binding.kcal.setText(goal.kcal.toString())
        binding.kcal.setSelection(binding.kcal.length())
      }
    }
    binding.kcal.doAfterTextChanged { text ->
      binding.kcalError.isVisible = false
      val selected = Goal.forTarget(DailyTarget.parse(text?.toString().orEmpty()))
      goals.forEach { (goal, button) -> button.isSelected = goal == selected }
    }
    if (savedInstanceState == null) {
      val settings = ServiceLocator.settings(this)
      binding.name.setText(settings.nickname)
      binding.kcal.setText(settings.dailyTargetKcal.toString())
    }

    binding.save.setOnClickListener { save() }
    binding.kcal.setOnEditorActionListener { _, action, _ -> (action == EditorInfo.IME_ACTION_DONE).also { if (it) save() } }
  }

  private fun save() {
    val target = DailyTarget.parse(binding.kcal.text.toString())
    if (target == null) {
      Timber.d("Rejected target input \"%s\"", binding.kcal.text)
      binding.kcalError.isVisible = true
      binding.kcal.requestFocus()
      return
    }
    val settings = ServiceLocator.settings(this)
    settings.nickname = binding.name.text.toString()
    settings.dailyTargetKcal = target
    Timber.i("Settings saved: target %d kcal, nickname %s", target, if (settings.nickname.isEmpty()) "empty" else "set")
    Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
    finish()
  }
}
