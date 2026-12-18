package dev.gading.kaloriku.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

/** Numbers as Indonesian writes them: 1.245 kkal, 18,5 g, 1,5×. */
object Format {
  private val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
  }

  fun int(value: Int): String = DecimalFormat("#,##0", symbols).format(value.toLong())

  /** At most one decimal, and none when it would be zero: 18,5 and 60. */
  fun decimal(value: Double): String = DecimalFormat("#,##0.#", symbols).format(roundToTenth(value))

  fun multiplier(value: Double): String = decimal(value) + "×"

  /** Half up to one decimal (DecimalFormat alone would round half even). */
  fun roundToTenth(value: Double): Double = (value * 10).roundToLong() / 10.0
}
