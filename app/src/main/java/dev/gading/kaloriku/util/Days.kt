package dev.gading.kaloriku.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Days {
  private val display = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))

  fun today(): String = LocalDate.now().toString()

  fun pretty(day: String): String = LocalDate.parse(day).format(display)
}
