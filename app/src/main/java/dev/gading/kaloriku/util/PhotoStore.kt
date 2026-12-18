package dev.gading.kaloriku.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Keeps the photos of the log in the app's own storage, downscaled to at most [MAX_SIDE] px on the long side: that
 * copy is shown in the app and sent to the model (a smaller image answers faster).
 */
class PhotoStore(private val context: Context) {
  private val dir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

  /** A fresh file for the camera app to write into (shared through the FileProvider). */
  fun newCameraFile(): File = File(File(context.cacheDir, "camera").apply { mkdirs() }, "capture-${UUID.randomUUID()}.jpg")

  /** Decodes [uri], fixes its rotation, downscales it and saves it as JPEG. Returns the saved file. */
  suspend fun importPhoto(uri: Uri): File = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    val decode = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
    val bitmap = open(uri).use { BitmapFactory.decodeStream(it, null, decode) }
      ?: throw IllegalArgumentException("Not an image: $uri")
    val rotation = open(uri).use { ExifInterface(it).rotationDegrees }
    val scaled = scaleAndRotate(bitmap, rotation)
    val out = File(dir, "${UUID.randomUUID()}.jpg")
    out.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
    out
  }

  /** The camera's own file is read directly; a gallery pick comes as a content:// Uri for the resolver. */
  private fun open(uri: Uri): InputStream =
    if (uri.scheme == "file") File(requireNotNull(uri.path)).inputStream()
    else context.contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Cannot open $uri")

  private fun scaleAndRotate(source: Bitmap, rotation: Int): Bitmap {
    val (w, h) = targetSize(source.width, source.height)
    val matrix = Matrix().apply {
      postScale(w.toFloat() / source.width, h.toFloat() / source.height)
      if (rotation != 0) postRotate(rotation.toFloat())
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
  }

  companion object {
    const val MAX_SIDE = 1024
    private const val JPEG_QUALITY = 85

    /** Largest power of two that keeps the decoded image at least [MAX_SIDE] on its long side. */
    fun sampleSize(width: Int, height: Int): Int {
      var sample = 1
      while (max(width, height) / (sample * 2) >= MAX_SIDE) sample *= 2
      return sample
    }

    /** Size with the long side at most [MAX_SIDE], aspect ratio kept; smaller images stay as they are. */
    fun targetSize(width: Int, height: Int): Pair<Int, Int> {
      val long = max(width, height)
      if (long <= MAX_SIDE) return width to height
      val scale = MAX_SIDE.toDouble() / long
      return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }
  }
}
