package dev.gading.kaloriku.data

import dev.gading.kaloriku.util.PhotoStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRulesTest {
  @Test
  fun `the greeting carries the name, or none when it is empty`() {
    assertEquals("Halo, Rina 👋", Nickname.greeting("Rina"))
    assertEquals("Halo 👋", Nickname.greeting(""))
    assertEquals("Halo 👋", Nickname.greeting("   "))
  }

  @Test
  fun `a name is trimmed and its inner spaces made one`() {
    assertEquals("Rina", Nickname.clean("  Rina \n"))
    assertEquals("Rina Ayu", Nickname.clean("Rina   Ayu"))
    assertEquals("Halo, Rina Ayu 👋", Nickname.greeting(" Rina  Ayu "))
  }

  @Test
  fun `a name longer than 20 characters is cut without splitting an emoji`() {
    assertEquals("Abcdefghijklmnopqrst", Nickname.clean("Abcdefghijklmnopqrstuvwxyz"))
    assertEquals(20, Nickname.clean("x".repeat(40)).length)
    // The emoji's two UTF-16 halves would sit at 20 and 21: it is left out whole.
    assertEquals("a".repeat(19), Nickname.clean("a".repeat(19) + "😀b"))
  }

  @Test
  fun `a target between 1000 and 5000 is accepted`() {
    assertEquals(2000, DailyTarget.parse("2000"))
    assertEquals(1000, DailyTarget.parse("1000"))
    assertEquals(5000, DailyTarget.parse("5000"))
    assertEquals(1700, DailyTarget.parse(" 1700 "))
  }

  @Test
  fun `thousands separators are read`() {
    assertEquals(2000, DailyTarget.parse("2.000"))
    assertEquals(2400, DailyTarget.parse("2 400"))
  }

  @Test
  fun `a target outside the range is refused`() {
    assertNull(DailyTarget.parse("999"))
    assertNull(DailyTarget.parse("5001"))
    assertNull(DailyTarget.parse("0"))
    assertNull(DailyTarget.parse("20000"))
  }

  @Test
  fun `what is not a whole number is refused`() {
    assertNull(DailyTarget.parse(""))
    assertNull(DailyTarget.parse("dua ribu"))
    assertNull(DailyTarget.parse("-2000"))
    assertNull(DailyTarget.parse("2000,5"))
    assertNull(DailyTarget.parse("1500.5"))
    assertNull(DailyTarget.parse("2e3"))
  }

  @Test
  fun `each goal has its kcal, and a target finds its goal`() {
    assertEquals(1700, Goal.LOSE.kcal)
    assertEquals(2000, Goal.KEEP.kcal)
    assertEquals(2400, Goal.GAIN.kcal)
    assertEquals(Goal.GAIN, Goal.forTarget(2400))
    assertNull(Goal.forTarget(2100))
    assertNull(Goal.forTarget(null))
  }

  @Test
  fun `a photo is scaled to 1024 px on its long side`() {
    assertEquals(768 to 1024, PhotoStore.targetSize(3024, 4032))
    assertEquals(1024 to 576, PhotoStore.targetSize(1920, 1080))
    assertEquals(800 to 600, PhotoStore.targetSize(800, 600))
  }

  @Test
  fun `decoding samples down without going under 1024 px`() {
    assertEquals(2, PhotoStore.sampleSize(3024, 4032))
    assertEquals(4, PhotoStore.sampleSize(4096, 4096))
    assertEquals(1, PhotoStore.sampleSize(1280, 1707))
    assertEquals(1, PhotoStore.sampleSize(640, 480))
  }
}
