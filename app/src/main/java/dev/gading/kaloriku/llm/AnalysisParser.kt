package dev.gading.kaloriku.llm

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToInt

/**
 * Reads the model's answer defensively: it may wrap the JSON in a code fence or add words around it, give numbers
 * as strings ("250 kcal"), leave fields out, or leave a trailing comma.
 */
object AnalysisParser {
  // A trailing comma after the last item or field has come back from the real model.
  @OptIn(ExperimentalSerializationApi::class)
  private val json = Json { ignoreUnknownKeys = true; isLenient = true; allowTrailingComma = true }
  private const val MAX_TAGS = 4

  fun parse(text: String?): Analysis {
    if (text.isNullOrBlank()) throw AnalysisException("Model tidak memberi jawaban")
    val body = extractJsonObject(text) ?: throw AnalysisException("Jawaban model bukan JSON")
    val root = try {
      json.parseToJsonElement(body) as? JsonObject
    } catch (e: Exception) {
      throw AnalysisException("Jawaban model bukan JSON yang valid", e)
    } ?: throw AnalysisException("Jawaban model bukan JSON yang valid")

    val items = (root["items"] as? JsonArray).orEmpty()
      .mapNotNull { it as? JsonObject }
      .mapNotNull { item ->
        val name = item.string("name")?.trim().orEmpty()
        if (name.isEmpty()) return@mapNotNull null
        FoodItem(
          name = name,
          description = item.string("description")?.trim().orEmpty(),
          tags = (item["tags"] as? JsonArray).orEmpty()
            .mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }
            .distinct()
            .take(MAX_TAGS),
          portion = item.string("portion")?.trim().orEmpty(),
          kcal = item.number("kcal")?.roundToInt()?.coerceAtLeast(0) ?: 0,
          proteinG = item.number("protein_g")?.coerceAtLeast(0.0) ?: 0.0,
          carbsG = item.number("carbs_g")?.coerceAtLeast(0.0) ?: 0.0,
          fatG = item.number("fat_g")?.coerceAtLeast(0.0) ?: 0.0,
        )
      }
    // The items are what the screen shows and sums; the model's own total only stands in when it gave no numbers.
    val total = items.sumOf { it.kcal }.takeIf { it > 0 } ?: root.number("total_kcal")?.roundToInt()?.coerceAtLeast(0) ?: 0
    return Analysis(items, total, Confidence.of(root.string("confidence")))
  }

  /** The text between the first `{` and the last `}`, after any ``` fence is removed. */
  internal fun extractJsonObject(text: String): String? {
    val unfenced = text.replace(Regex("```[a-zA-Z]*"), "")
    val start = unfenced.indexOf('{')
    val end = unfenced.lastIndexOf('}')
    return if (start >= 0 && end > start) unfenced.substring(start, end + 1) else null
  }

  private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

  private fun JsonObject.number(key: String): Double? = this[key].asNumber()

  private fun JsonElement?.asNumber(): Double? {
    val primitive = this as? JsonPrimitive ?: return null
    val raw = primitive.contentOrNull ?: return null
    raw.toDoubleOrNull()?.let { return it }
    // "250 kcal", "12,5 g": take the first number in the text.
    return Regex("""\d+(?:[.,]\d+)?""").find(raw)?.value?.replace(',', '.')?.toDoubleOrNull()
  }
}
