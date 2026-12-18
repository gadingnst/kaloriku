package dev.gading.kaloriku.llm

/** One food item the model found in a photo. */
data class FoodItem(
  val name: String,
  val portion: String,
  val kcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
)

data class Analysis(
  val items: List<FoodItem>,
  val totalKcal: Int,
  val confidence: String,
)

/** A failure the person can read: [message] is shown on the error state of the Result screen. */
class AnalysisException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Turns a food photo (JPEG bytes) into an [Analysis]. The app uses [NougateAnalyzer]; tests use a fake. */
fun interface FoodAnalyzer {
  suspend fun analyze(jpeg: ByteArray): Analysis
}
