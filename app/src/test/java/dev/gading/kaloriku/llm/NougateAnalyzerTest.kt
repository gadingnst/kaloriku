package dev.gading.kaloriku.llm

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64
import java.util.concurrent.TimeUnit

/** The analyzer against a local HTTP server standing in for Nougate: what it sends, and how it reads each reply. */
class NougateAnalyzerTest {
  private val server = MockWebServer()
  private lateinit var analyzer: NougateAnalyzer
  private val jpeg = byteArrayOf(1, 2, 3, 4)

  @Before
  fun setUp() {
    server.start()
    analyzer = analyzerAt(server.url("/openai/v1/").toString())
  }

  @After
  fun tearDown() {
    server.shutdown()
  }

  private fun analyzerAt(baseUrl: String) = NougateAnalyzer(
    client = OkHttpClient.Builder().connectTimeout(2, TimeUnit.SECONDS).build(),
    baseUrl = baseUrl,
    model = "claudecode:claude-haiku-5-5",
    apiKey = "test-key",
    encodeBase64 = { Base64.getEncoder().encodeToString(it) },
  )

  private fun completion(content: String, finish: String = "stop") =
    """{"choices":[{"finish_reason":"$finish","message":{"role":"assistant","content":$content}}]}"""

  private fun quoted(text: String) = Json.encodeToString(kotlinx.serialization.serializer<String>(), text)

  @Test
  fun `sends the photo and the prompt as an OpenAI vision request`() = runBlocking<Unit> {
    server.enqueue(MockResponse().setBody(completion(quoted("""{"items":[]}"""))))

    analyzer.analyze(jpeg)

    val request = server.takeRequest()
    assertEquals("POST", request.method)
    assertEquals("/openai/v1/chat/completions", request.path)
    assertEquals("Bearer test-key", request.getHeader("Authorization"))
    val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
    assertEquals("claudecode:claude-haiku-5-5", body.getValue("model").jsonPrimitive.content)
    // Below about 2000 the model's hidden reasoning leaves no room for the answer.
    assertTrue(body.getValue("max_tokens").jsonPrimitive.int >= 2000)
    val parts = body.getValue("messages").jsonArray.single().jsonObject.getValue("content").jsonArray
    assertEquals("image_url", parts[0].jsonObject.getValue("type").jsonPrimitive.content)
    assertEquals(
      "data:image/jpeg;base64,AQIDBA==",
      parts[0].jsonObject.getValue("image_url").jsonObject.getValue("url").jsonPrimitive.content,
    )
    assertEquals("text", parts[1].jsonObject.getValue("type").jsonPrimitive.content)
    val prompt = parts[1].jsonObject.getValue("text").jsonPrimitive.content
    listOf("description", "tags", "portion", "kcal", "protein_g", "carbs_g", "fat_g", "confidence").forEach {
      assertTrue("the prompt asks for $it", prompt.contains("\"$it\""))
    }
  }

  @Test
  fun `parses the model's answer`() = runBlocking {
    val answer = """```json
{"items":[{"name":"Nasi goreng","description":"Nasi digoreng.","tags":["Digoreng"],"portion":"1 piring","kcal":400,"protein_g":9,"carbs_g":55,"fat_g":15}],"total_kcal":400,"confidence":"high"}
```"""
    server.enqueue(MockResponse().setBody(completion(quoted(answer))))

    val analysis = analyzer.analyze(jpeg)

    assertEquals("Nasi goreng", analysis.items.single().name)
    assertEquals(listOf("Digoreng"), analysis.items.single().tags)
    assertEquals(400, analysis.totalKcal)
    assertEquals(Confidence.HIGH, analysis.confidence)
  }

  @Test
  fun `reads an answer given as text parts`() = runBlocking {
    val parts = """[{"type":"text","text":"{\"items\":[{\"name\":\"Tahu\","},{"type":"text","text":"\"kcal\":80}]}"}]"""
    server.enqueue(MockResponse().setBody(completion(parts)))

    assertEquals(80, analyzer.analyze(jpeg).items.single().kcal)
  }

  @Test
  fun `a rejected key says so`() {
    server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"bad key"}"""))

    val error = assertThrows(AnalysisException::class.java) { runBlocking { analyzer.analyze(jpeg) } }

    assertEquals("Kunci API ditolak server (401)", error.message)
  }

  @Test
  fun `a server error carries its status`() {
    server.enqueue(MockResponse().setResponseCode(502).setBody("bad gateway"))

    val error = assertThrows(AnalysisException::class.java) { runBlocking { analyzer.analyze(jpeg) } }

    assertEquals("Server membalas 502", error.message)
  }

  @Test
  fun `an answer cut off by max_tokens is named as that`() {
    server.enqueue(MockResponse().setBody(completion("null", finish = "length")))

    val error = assertThrows(AnalysisException::class.java) { runBlocking { analyzer.analyze(jpeg) } }

    assertEquals("Jawaban model terpotong (max_tokens terlalu kecil)", error.message)
  }

  @Test
  fun `a reply without choices is an error`() {
    server.enqueue(MockResponse().setBody("""{"choices":[]}"""))

    val error = assertThrows(AnalysisException::class.java) { runBlocking { analyzer.analyze(jpeg) } }

    assertEquals("Balasan server tanpa jawaban", error.message)
  }

  @Test
  fun `an unreachable server asks to check the network`() {
    val closed = analyzerAt(server.url("/openai/v1").toString())
    server.shutdown()

    val error = assertThrows(AnalysisException::class.java) { runBlocking { closed.analyze(jpeg) } }

    assertEquals("Tidak bisa menghubungi server. Pastikan HP di jaringan yang sama.", error.message)
  }
}
