package dev.gading.kaloriku.tools

import dev.gading.kaloriku.BuildConfig
import dev.gading.kaloriku.llm.NougateAnalyzer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Not a test: the tool that made the debug build's demo log. It sends every JPEG of a folder through the app's own
 * [NougateAnalyzer] (same prompt, same parser) to the real Nougate and writes what came back as JSON. Skipped unless
 * asked for, since it needs the network and the key:
 *
 *   ./gradlew :app:testDebugUnitTest --tests '*DemoPhotoAnalysis*' -PdemoPhotos=<folder> -PdemoOut=<file.json>
 */
class DemoPhotoAnalysis {
  @Test
  fun analyzeDemoPhotos() {
    val folder = System.getProperty("kaloriku.demoPhotos")
    val out = System.getProperty("kaloriku.demoOut")
    assumeTrue("not asked for", !folder.isNullOrBlank() && !out.isNullOrBlank())
    val analyzer = NougateAnalyzer(
      client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).build(),
      baseUrl = BuildConfig.NOUGATE_BASE_URL,
      model = BuildConfig.NOUGATE_MODEL,
      apiKey = BuildConfig.NOUGATE_API_KEY,
      encodeBase64 = { Base64.getEncoder().encodeToString(it) },
    )
    val photos = File(folder!!).listFiles { f -> f.extension == "jpg" }.orEmpty().sortedBy { it.name }
    val result = buildJsonObject {
      put("model", BuildConfig.NOUGATE_MODEL)
      putJsonArray("photos") {
        for (photo in photos) {
          val started = System.currentTimeMillis()
          // One retry: a model answer can fail to parse once and come back clean the next time.
          val analysis = runBlocking {
            runCatching { analyzer.analyze(photo.readBytes()) }
              .onFailure { println("${photo.name}: first try failed: ${it.message} / ${it.cause?.message?.take(300)}") }
              .getOrElse { analyzer.analyze(photo.readBytes()) }
          }
          println("${photo.name}: ${analysis.items.size} items, ${analysis.totalKcal} kcal in ${System.currentTimeMillis() - started} ms")
          addJsonObject {
            put("photo", photo.name)
            put("confidence", analysis.confidence.wire)
            putJsonArray("items") {
              for (item in analysis.items) addJsonObject {
                put("name", item.name)
                put("description", item.description)
                putJsonArray("tags") { item.tags.forEach { add(it) } }
                put("portion", item.portion)
                put("kcal", item.kcal)
                put("protein_g", item.proteinG)
                put("carbs_g", item.carbsG)
                put("fat_g", item.fatG)
              }
            }
          }
        }
      }
    }
    File(out!!).writeText(Json { prettyPrint = true }.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), result))
  }
}
