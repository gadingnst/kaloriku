package dev.gading.kaloriku.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisParserTest {
  private val full = """
    {"items":[
      {"name":"Nasi goreng","description":"Nasi yang digoreng dengan minyak dan kecap.","tags":["Karbo tinggi","Digoreng"],
       "portion":"±250 g (1 piring)","kcal":450,"protein_g":10,"carbs_g":60,"fat_g":18},
      {"name":"Telur mata sapi","description":"Telur ayam goreng.","tags":["Sumber protein"],
       "portion":"1 butir","kcal":90,"protein_g":6.5,"carbs_g":0.5,"fat_g":7}
    ],"total_kcal":540,"confidence":"medium"}
  """.trimIndent()

  @Test
  fun `reads every field of an item`() {
    val analysis = AnalysisParser.parse(full)

    assertEquals(2, analysis.items.size)
    val rice = analysis.items[0]
    assertEquals("Nasi goreng", rice.name)
    assertEquals("Nasi yang digoreng dengan minyak dan kecap.", rice.description)
    assertEquals(listOf("Karbo tinggi", "Digoreng"), rice.tags)
    assertEquals("±250 g (1 piring)", rice.portion)
    assertEquals(450, rice.kcal)
    assertEquals(10.0, rice.proteinG, 0.0)
    assertEquals(60.0, rice.carbsG, 0.0)
    assertEquals(18.0, rice.fatG, 0.0)
    assertEquals(6.5, analysis.items[1].proteinG, 0.0)
    assertEquals(540, analysis.totalKcal)
    assertEquals(Confidence.MEDIUM, analysis.confidence)
  }

  @Test
  fun `accepts trailing commas the model sometimes leaves`() {
    val analysis = AnalysisParser.parse(
      """{"items":[{"name":"Bakso","tags":["Berkuah",],"kcal":380,},],"total_kcal":380,"confidence":"high",}"""
    )

    assertEquals(1, analysis.items.size)
    assertEquals(listOf("Berkuah"), analysis.items[0].tags)
    assertEquals(380, analysis.items[0].kcal)
    assertEquals(Confidence.HIGH, analysis.confidence)
  }

  @Test
  fun `strips a code fence around the JSON`() {
    val analysis = AnalysisParser.parse("```json\n$full\n```")

    assertEquals(listOf("Nasi goreng", "Telur mata sapi"), analysis.items.map { it.name })
  }

  @Test
  fun `ignores words before and after the JSON`() {
    val analysis = AnalysisParser.parse("Berikut hasilnya:\n$full\nSemoga membantu!")

    assertEquals(2, analysis.items.size)
  }

  @Test
  fun `reads numbers written as text`() {
    val analysis = AnalysisParser.parse(
      """{"items":[{"name":"Bakso","kcal":"250 kcal","protein_g":"12,5 g","carbs_g":"20.4","fat_g":"about 9"}]}"""
    )

    val item = analysis.items.single()
    assertEquals(250, item.kcal)
    assertEquals(12.5, item.proteinG, 0.0)
    assertEquals(20.4, item.carbsG, 0.0)
    assertEquals(9.0, item.fatG, 0.0)
  }

  @Test
  fun `fills in what an item leaves out`() {
    val item = AnalysisParser.parse("""{"items":[{"name":"Tempe goreng"}]}""").items.single()

    assertEquals("", item.description)
    assertEquals(emptyList<String>(), item.tags)
    assertEquals("", item.portion)
    assertEquals(0, item.kcal)
    assertEquals(0.0, item.proteinG, 0.0)
  }

  @Test
  fun `drops items without a name and entries that are not objects`() {
    val analysis = AnalysisParser.parse(
      """{"items":[{"kcal":100},{"name":"  ","kcal":50},"nasi",{"name":"Tahu","kcal":80}],"confidence":"high"}"""
    )

    assertEquals(listOf("Tahu"), analysis.items.map { it.name })
    assertEquals(80, analysis.totalKcal)
  }

  @Test
  fun `cleans tags - blanks, repeats, non-text and more than four`() {
    val item = AnalysisParser.parse(
      """{"items":[{"name":"Sate","tags":[" Dibakar ","", "Dibakar", 7, {"x":1}, "Bumbu kacang", "Sumber protein", "Manis", "Gurih"]}]}"""
    ).items.single()

    assertEquals(listOf("Dibakar", "7", "Bumbu kacang", "Sumber protein"), item.tags)
  }

  @Test
  fun `tags that are not a list become no tags`() {
    val item = AnalysisParser.parse("""{"items":[{"name":"Sate","tags":"Dibakar"}]}""").items.single()

    assertEquals(emptyList<String>(), item.tags)
  }

  @Test
  fun `the total is the sum of the items, whatever the model added up`() {
    val analysis = AnalysisParser.parse("""{"items":[{"name":"A","kcal":100},{"name":"B","kcal":250}],"total_kcal":999}""")

    assertEquals(350, analysis.totalKcal)
  }

  @Test
  fun `the model's total stands in when no item has kcal`() {
    val analysis = AnalysisParser.parse("""{"items":[{"name":"A"}],"total_kcal":"420"}""")

    assertEquals(420, analysis.totalKcal)
  }

  @Test
  fun `negative numbers become zero`() {
    val item = AnalysisParser.parse("""{"items":[{"name":"A","kcal":-5,"fat_g":-1.5}]}""").items.single()

    assertEquals(0, item.kcal)
    assertEquals(0.0, item.fatG, 0.0)
  }

  @Test
  fun `an unknown or missing confidence counts as low`() {
    assertEquals(Confidence.LOW, AnalysisParser.parse("""{"items":[],"confidence":"very sure"}""").confidence)
    assertEquals(Confidence.LOW, AnalysisParser.parse("""{"items":[]}""").confidence)
    assertEquals(Confidence.HIGH, AnalysisParser.parse("""{"items":[],"confidence":" HIGH "}""").confidence)
  }

  @Test
  fun `no food is an empty list, not an error`() {
    val analysis = AnalysisParser.parse("""{"items":[],"total_kcal":0,"confidence":"low"}""")

    assertTrue(analysis.items.isEmpty())
    assertEquals(0, analysis.totalKcal)
  }

  @Test
  fun `an answer that is not JSON is an error the person can read`() {
    val notJson = assertThrows(AnalysisException::class.java) { AnalysisParser.parse("Maaf, saya tidak bisa melihat foto.") }
    assertEquals("Jawaban model bukan JSON", notJson.message)

    val broken = assertThrows(AnalysisException::class.java) { AnalysisParser.parse("""{"items":[{"name":"A",}""" + "}") }
    assertEquals("Jawaban model bukan JSON yang valid", broken.message)
  }

  @Test
  fun `an empty answer is an error`() {
    assertThrows(AnalysisException::class.java) { AnalysisParser.parse(null) }
    assertThrows(AnalysisException::class.java) { AnalysisParser.parse("   ") }
  }
}
