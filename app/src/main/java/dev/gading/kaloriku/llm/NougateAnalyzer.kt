package dev.gading.kaloriku.llm

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber
import java.io.IOException

/**
 * Sends the photo to an OpenAI-compatible chat completions endpoint (Nougate on the home LAN) and parses the answer.
 * The model does the recognition and the estimate; this class only builds the request and reads the reply.
 */
class NougateAnalyzer(
  private val client: OkHttpClient,
  private val baseUrl: String,
  private val model: String,
  private val apiKey: String,
  private val encodeBase64: (ByteArray) -> String = { Base64.encodeToString(it, Base64.NO_WRAP) },
) : FoodAnalyzer {

  override suspend fun analyze(jpeg: ByteArray): Analysis = withContext(Dispatchers.IO) {
    val url = baseUrl.trimEnd('/') + "/chat/completions"
    val body = requestBody(encodeBase64(jpeg)).toString()
    Timber.d("POST %s model=%s image=%d bytes", url, model, jpeg.size)
    val request = Request.Builder()
      .url(url)
      .header("Authorization", "Bearer $apiKey")
      .post(body.toRequestBody(JSON))
      .build()
    val started = System.currentTimeMillis()
    val text = try {
      client.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        Timber.d("HTTP %d in %d ms", response.code, System.currentTimeMillis() - started)
        if (!response.isSuccessful) {
          Timber.w("Nougate error body: %s", raw.take(500))
          throw AnalysisException(
            when (response.code) {
              401, 403 -> "Kunci API ditolak server (${response.code})"
              else -> "Server membalas ${response.code}"
            }
          )
        }
        contentOf(raw)
      }
    } catch (e: IOException) {
      Timber.e(e, "Network error")
      throw AnalysisException("Tidak bisa menghubungi server. Pastikan HP di jaringan yang sama.", e)
    }
    AnalysisParser.parse(text).also { Timber.i("Detected %d items, %d kcal", it.items.size, it.totalKcal) }
  }

  internal fun requestBody(base64Jpeg: String): JsonObject = buildJsonObject {
    put("model", model)
    // Hidden reasoning counts against max_tokens: below ~2000 the visible answer can come back empty.
    put("max_tokens", MAX_TOKENS)
    putJsonArray("messages") {
      addJsonObject {
        put("role", "user")
        putJsonArray("content") {
          addJsonObject {
            put("type", "image_url")
            putJsonObject("image_url") { put("url", "data:image/jpeg;base64,$base64Jpeg") }
          }
          addJsonObject {
            put("type", "text")
            put("text", PROMPT)
          }
        }
      }
    }
  }

  companion object {
    private val JSON = "application/json".toMediaType()
    private val parser = Json { ignoreUnknownKeys = true }
    const val MAX_TOKENS = 2500
    const val PROMPT = "Identify each food item in this photo and estimate its portion, calories and macronutrients. " +
      "Answer ONLY JSON, no other text: {\"items\":[{\"name\":\"(Indonesian)\"," +
      "\"description\":\"1-2 sentences in Indonesian: what it is and where its calories come from\"," +
      "\"tags\":[\"1 to 3 short Indonesian tags, e.g. Digoreng, Sumber protein, Serat, Karbo tinggi\"]," +
      "\"portion\":\"(Indonesian, e.g. 1 piring, 2 potong, ±150 g)\",\"kcal\":0,\"protein_g\":0,\"carbs_g\":0,\"fat_g\":0}]," +
      "\"total_kcal\":0,\"confidence\":\"low|medium|high\"}. " +
      // Without this line the model has added a "Total" or "whole plate" row beside the foods it counted, and a row
      // for something it could not see; the app sums the items, so such a row counted the plate twice.
      "List each food you can see once. Never add a row for the whole plate, a total or a combined portion. " +
      "If there is no food in the photo, answer {\"items\":[],\"total_kcal\":0,\"confidence\":\"low\"}."

    /** choices[0].message.content of a chat completion; content may be a string or a list of text parts. */
    internal fun contentOf(raw: String): String {
      val root = try {
        parser.parseToJsonElement(raw) as? JsonObject
      } catch (e: Exception) {
        null
      } ?: throw AnalysisException("Balasan server tidak bisa dibaca")
      val choice = (root["choices"] as? JsonArray)?.firstOrNull() as? JsonObject
        ?: throw AnalysisException("Balasan server tanpa jawaban")
      val finish = (choice["finish_reason"] as? JsonPrimitive)?.contentOrNull
      val content = (choice["message"] as? JsonObject)?.get("content")
      val text = when (content) {
        is JsonPrimitive -> content.contentOrNull
        is JsonArray -> content.mapNotNull { ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull }
          .joinToString("")
        else -> null
      }
      if (text.isNullOrBlank()) {
        throw AnalysisException(
          if (finish == "length") "Jawaban model terpotong (max_tokens terlalu kecil)" else "Model tidak memberi jawaban"
        )
      }
      return text
    }
  }
}
