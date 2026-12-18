package dev.gading.kaloriku.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.google.android.material.snackbar.Snackbar
import dev.gading.kaloriku.R
import dev.gading.kaloriku.databinding.ActivityResultBinding
import dev.gading.kaloriku.databinding.ItemDetectedBinding
import dev.gading.kaloriku.ui.ResultViewModel.State
import dev.gading.kaloriku.util.Format
import dev.gading.kaloriku.util.Portions
import kotlinx.coroutines.launch
import java.io.File

/**
 * Steps two and three of a scan: the photo is analysed (loading), then the detected foods are listed with their
 * portion steppers, or the failure is shown with a way to try again.
 */
class ResultActivity : BaseActivity() {
  private lateinit var binding: ActivityResultBinding
  private val model: ResultViewModel by viewModels()
  private var rows: List<ItemDetectedBinding> = emptyList()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityResultBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root)
    binding.bar.back.setOnClickListener { finish() }
    binding.photo.load(File(model.photoPath)) { crossfade(true) }

    binding.retry.setOnClickListener { model.analyze() }
    binding.retakeProblem.setOnClickListener { finish() }
    binding.retake.setOnClickListener { finish() }
    binding.save.setOnClickListener { save() }

    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) { model.state.collect(::render) }
    }
  }

  private fun render(state: State) {
    binding.bar.title.setText(if (state is State.Loading) R.string.title_analyzing else R.string.title_result)
    binding.loading.isVisible = state is State.Loading
    binding.problem.isVisible = state is State.Failed || state is State.NoFood
    binding.result.isVisible = state is State.Ready
    when (state) {
      is State.Loading -> Unit
      is State.Failed -> showProblem(getString(R.string.error_title), state.message, canRetry = true)
      is State.NoFood -> showProblem(getString(R.string.no_food_title), getString(R.string.no_food_body), canRetry = false)
      is State.Ready -> showResult(state)
    }
  }

  private fun showProblem(title: String, message: String, canRetry: Boolean) {
    binding.problemTitle.text = title
    binding.problemMessage.text = message
    binding.retry.isVisible = canRetry
  }

  private fun showResult(state: State.Ready) {
    TotalsCard.bind(binding.totals, state.totals, state.confidence)
    if (rows.size != state.items.size) {
      binding.items.removeAllViews()
      rows = state.items.indices.map { index ->
        ItemDetectedBinding.inflate(LayoutInflater.from(this), binding.items, true).also { row ->
          row.minus.setOnClickListener { model.decrease(index) }
          row.plus.setOnClickListener { model.increase(index) }
        }
      }
    }
    state.items.forEachIndexed { index, portioned ->
      val row = rows[index]
      val item = portioned.item
      ItemRow.bind(
        row, item.name, item.description, item.tags, item.portion,
        portioned.kcal, portioned.proteinG, portioned.carbsG, portioned.fatG,
        showDivider = index > 0,
      )
      row.multiplier.text = Format.multiplier(portioned.multiplier)
      row.minus.isEnabled = portioned.multiplier > Portions.MIN
      row.plus.isEnabled = portioned.multiplier < Portions.MAX
      row.minus.contentDescription = getString(R.string.portion_decrease, item.name)
      row.plus.contentDescription = getString(R.string.portion_increase, item.name)
    }
  }

  private fun save() {
    binding.save.isEnabled = false
    lifecycleScope.launch {
      val id = model.save()
      if (id == null) {
        binding.save.isEnabled = true
        Snackbar.make(binding.root, R.string.nothing_to_save, Snackbar.LENGTH_LONG).show()
      } else {
        Toast.makeText(this@ResultActivity, R.string.saved, Toast.LENGTH_SHORT).show()
        startActivity(MainActivity.home(this@ResultActivity))
      }
    }
  }

  companion object {
    const val EXTRA_PHOTO = "photo"

    fun intent(context: Context, photoPath: String): Intent =
      Intent(context, ResultActivity::class.java).putExtra(EXTRA_PHOTO, photoPath)
  }
}
