package dev.gading.kaloriku.data

import timber.log.Timber
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Six example days before today, for looking at the History screen on an empty log. Offered by the debug build
 * only; the meals carry no photo and are ordinary rows that can be opened and deleted.
 */
object SampleData {
  private class Sample(
    val time: String, val name: String, val kcal: Int, val p: Double, val c: Double, val f: Double,
    val description: String, val tags: List<String>, val portion: String,
  )

  // Oldest day first; the last list is yesterday.
  private val days: List<List<Sample>> = listOf(
    listOf(
      Sample("07:10", "Nasi uduk + telur balado", 520, 16.0, 68.0, 20.0, "Nasi gurih santan dengan telur berbumbu cabai. Kalorinya dari karbohidrat nasi dan lemak santan.", listOf("Karbo tinggi", "Bersantan"), "1 piring"),
      Sample("12:30", "Soto ayam + nasi", 610, 32.0, 74.0, 19.0, "Kuah kaldu ayam berbumbu kunyit dengan suwiran ayam, soun dan nasi.", listOf("Sumber protein", "Berkuah"), "1 mangkuk + 1 piring nasi"),
      Sample("19:20", "Pecel lele + lalapan", 720, 34.0, 70.0, 33.0, "Lele goreng dengan sambal, lalapan dan nasi. Lemaknya banyak dari minyak penggorengan.", listOf("Digoreng", "Sumber protein"), "1 ekor + 1 piring nasi"),
    ),
    listOf(
      Sample("08:00", "Lontong sayur", 480, 12.0, 62.0, 20.0, "Lontong dengan sayur labu bersantan. Kalorinya dari karbohidrat lontong dan lemak santan.", listOf("Bersantan", "Karbo tinggi"), "1 mangkuk"),
      Sample("13:10", "Nasi padang ayam pop", 860, 40.0, 92.0, 36.0, "Nasi dengan ayam pop, daun singkong dan kuah gulai. Kuah santannya menambah banyak lemak.", listOf("Bersantan", "Sumber protein"), "1 piring"),
      Sample("16:00", "Pisang goreng", 260, 3.0, 40.0, 10.0, "Pisang berbalut tepung yang digoreng. Kalorinya dari gula pisang, tepung dan minyak.", listOf("Digoreng", "Manis"), "2 potong"),
      Sample("19:45", "Mie goreng telur", 640, 18.0, 82.0, 26.0, "Mie digoreng dengan kecap dan telur. Tinggi karbohidrat, lemaknya dari minyak.", listOf("Digoreng", "Karbo tinggi"), "1 piring"),
    ),
    listOf(
      Sample("07:20", "Bubur ayam + cakwe", 372, 18.0, 52.0, 10.0, "Bubur nasi dengan suwiran ayam, cakwe dan kerupuk. Sebagian besar kalorinya dari karbohidrat.", listOf("Karbo tinggi"), "1 mangkuk"),
      Sample("12:40", "Nasi padang rendang + sayur nangka", 728, 30.0, 84.0, 30.0, "Nasi dengan rendang sapi dan gulai nangka. Lemaknya dari santan dan daging.", listOf("Bersantan", "Sumber protein"), "1 piring"),
      Sample("15:05", "Es kopi susu gula aren", 145, 3.0, 22.0, 5.0, "Kopi dengan susu dan gula aren. Kalorinya hampir semua dari gula dan susu.", listOf("Manis", "Minuman"), "1 gelas"),
      Sample("19:30", "Sate ayam + lontong", 675, 36.0, 66.0, 28.0, "Sate ayam bumbu kacang dengan lontong. Bumbu kacangnya menyumbang banyak lemak.", listOf("Sumber protein", "Bumbu kacang"), "10 tusuk + lontong"),
    ),
    listOf(
      Sample("07:45", "Roti gandum + telur rebus", 310, 17.0, 34.0, 11.0, "Roti gandum dengan dua telur rebus. Protein dari telur, serat dari gandum.", listOf("Sumber protein", "Serat"), "2 lembar + 2 butir"),
      Sample("12:20", "Gado-gado lontong", 710, 22.0, 78.0, 30.0, "Sayuran rebus, tahu, tempe dan lontong dengan bumbu kacang.", listOf("Serat", "Bumbu kacang"), "1 piring"),
      Sample("19:10", "Ikan bakar + nasi + sambal", 740, 42.0, 80.0, 24.0, "Ikan bakar dengan nasi putih dan sambal. Sumber protein yang lemaknya relatif rendah.", listOf("Sumber protein", "Dibakar"), "1 ekor + 1 piring nasi"),
    ),
    listOf(
      Sample("07:30", "Nasi kuning komplit", 590, 20.0, 76.0, 22.0, "Nasi kunyit bersantan dengan telur, orek tempe dan abon.", listOf("Bersantan", "Karbo tinggi"), "1 piring"),
      Sample("12:50", "Bakso urat + mie", 620, 30.0, 70.0, 22.0, "Bakso sapi dengan mie kuning dan bihun dalam kuah kaldu.", listOf("Berkuah", "Sumber protein"), "1 mangkuk"),
      Sample("16:15", "Martabak manis", 340, 6.0, 48.0, 14.0, "Adonan tebal dengan cokelat, keju dan mentega. Padat kalori dari gula dan lemak.", listOf("Manis", "Padat kalori"), "2 potong"),
      Sample("20:00", "Nasi goreng spesial", 580, 20.0, 70.0, 24.0, "Nasi digoreng dengan kecap, telur dan ayam. Karbohidrat tinggi, lemak dari minyak.", listOf("Digoreng", "Karbo tinggi"), "1 piring"),
    ),
    listOf(
      Sample("07:30", "Roti bakar cokelat keju", 380, 9.0, 52.0, 14.0, "Roti dipanggang dengan mentega, cokelat dan keju. Kalorinya dari gula dan lemak olesannya.", listOf("Manis"), "2 tangkup"),
      Sample("12:15", "Ayam geprek + nasi + es teh", 890, 38.0, 110.0, 32.0, "Ayam goreng tepung digeprek dengan sambal, nasi dan es teh manis.", listOf("Digoreng", "Sumber protein"), "1 porsi"),
      Sample("19:05", "Gado-gado lontong", 710, 22.0, 78.0, 30.0, "Sayuran rebus, tahu, tempe dan lontong dengan bumbu kacang.", listOf("Serat", "Bumbu kacang"), "1 piring"),
    ),
  )

  suspend fun seed(dao: MealDao, clock: Clock) {
    val today = LocalDate.now(clock)
    days.forEachIndexed { index, samples ->
      val day = today.minusDays((days.size - index).toLong())
      samples.forEach { sample ->
        val createdAt = day.atTime(LocalTime.parse(sample.time)).atZone(clock.zone).toInstant().toEpochMilli()
        val meal = Meal(
          title = sample.name, photoPath = null, day = day.toString(), createdAt = createdAt,
          kcal = sample.kcal, proteinG = sample.p, carbsG = sample.c, fatG = sample.f, confidence = "medium",
        )
        val item = MealItem(
          mealId = 0, name = sample.name, description = sample.description, tags = sample.tags, portion = sample.portion,
          multiplier = 1.0, kcal = sample.kcal, proteinG = sample.p, carbsG = sample.c, fatG = sample.f,
        )
        dao.save(meal, listOf(item))
      }
    }
    Timber.i("Seeded %d sample days", days.size)
  }
}
