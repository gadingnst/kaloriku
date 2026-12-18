package dev.gading.kaloriku.data

/** Validation of the Settings form. Returns an error message (Indonesian) or null when the value is fine. */
object SettingsValidator {
  fun target(input: String): String? {
    val value = input.trim().toIntOrNull() ?: return "Masukkan angka"
    if (value < Settings.MIN_TARGET || value > Settings.MAX_TARGET) {
      return "Target harus ${Settings.MIN_TARGET}–${Settings.MAX_TARGET} kkal"
    }
    return null
  }

  fun baseUrl(input: String): String? {
    val value = input.trim()
    if (!(value.startsWith("http://") || value.startsWith("https://"))) return "URL harus diawali http:// atau https://"
    if (value.substringAfter("://").isBlank()) return "URL belum lengkap"
    return null
  }

  fun model(input: String): String? = if (input.isBlank()) "Model tidak boleh kosong" else null
}
