package dev.gading.kaloriku.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.llm.AnalysisException
import dev.gading.kaloriku.llm.Confidence
import dev.gading.kaloriku.util.PortionedItem
import dev.gading.kaloriku.util.Portions
import dev.gading.kaloriku.util.Totals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException

/**
 * The analysis of one photo and the portions chosen for it. It outlives a rotation, so the photo is sent to the
 * model once, not once per configuration change.
 */
class ResultViewModel(application: Application, handle: SavedStateHandle) : AndroidViewModel(application) {
  sealed interface State {
    data object Loading : State
    data class Failed(val message: String) : State
    data object NoFood : State
    data class Ready(val items: List<PortionedItem>, val confidence: Confidence) : State {
      val totals: Totals get() = Portions.totals(items)
    }
  }

  val photoPath: String = requireNotNull(handle[ResultActivity.EXTRA_PHOTO]) { "ResultActivity needs a photo path" }
  private val _state = MutableStateFlow<State>(State.Loading)
  val state: StateFlow<State> = _state.asStateFlow()
  private var saved = false

  init {
    analyze()
  }

  fun analyze() {
    _state.value = State.Loading
    viewModelScope.launch {
      _state.value = try {
        val jpeg = withContext(Dispatchers.IO) { File(photoPath).readBytes() }
        val analysis = ServiceLocator.analyzer().analyze(jpeg)
        if (analysis.items.isEmpty()) State.NoFood
        else State.Ready(analysis.items.map { PortionedItem(it) }, analysis.confidence)
      } catch (e: AnalysisException) {
        Timber.w(e, "Analysis failed")
        State.Failed(e.message.orEmpty())
      } catch (e: IOException) {
        Timber.e(e, "Photo could not be read")
        State.Failed("Foto tidak bisa dibaca dari penyimpanan.")
      }
    }
  }

  fun increase(index: Int) = step(index, Portions::increase)

  fun decrease(index: Int) = step(index, Portions::decrease)

  private fun step(index: Int, change: (Double) -> Double) = _state.update { state ->
    if (state !is State.Ready) return@update state
    state.copy(items = state.items.mapIndexed { i, item -> if (i == index) item.copy(multiplier = change(item.multiplier)) else item })
  }

  /** Saves the plate to today's log. Returns the meal's id, or null when every portion is zero. */
  suspend fun save(): Long? {
    val ready = _state.value as? State.Ready ?: return null
    return ServiceLocator.mealLog(getApplication()).save(ready.items, ready.confidence, photoPath)?.also { saved = true }
  }

  /** A photo that did not end up in the log is not kept. */
  override fun onCleared() {
    if (!saved && File(photoPath).delete()) Timber.d("Dropped the unsaved photo")
  }
}
