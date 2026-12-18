package dev.gading.kaloriku.llm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToInt

/**
 * Reads the model's answer defensively: it may wrap the JSON in a code fence or add words around it, give numbers
 * as strings ("250 kcal"), or leave fields out.
 */
object AnalysisParser {
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }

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
          portion = item.string("portion")?.trim().orEmpty(),
          kcal = item.number("kcal")?.roundToInt()?.coerceAtLeast(0) ?: 0,
          proteinG = item.number("protein_g")?.coerceAtLeast(0.0) ?: 0.0,
          carbsG = item.number("carbs_g")?.coerceAtLeast(0.0) ?: 0.0,
          fatG = item.number("fat_g")?.coerceAtLeast(0.0) ?: 0.0,
        )
      }
    val total = root.number("total_kcal")?.roundToInt()?.takeIf { it > 0 } ?: items.sumOf { it.kcal }
    val confidence = root.string("confidence")?.lowercase()?.takeIf { it in setOf("low", "medium", "high") } ?: "low"
    return Analysis(items, total, confidence)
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
