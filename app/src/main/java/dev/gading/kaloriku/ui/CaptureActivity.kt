package dev.gading.kaloriku.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.databinding.ActivityCaptureBinding
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

/**
 * Step one of a scan: a photo from the in-app camera (CameraX) or from the gallery (an implicit intent). The photo
 * is downscaled into the app's storage, then handed to [ResultActivity].
 *
 * The camera permission is asked for only when the person taps for it, never on opening the screen.
 */
class CaptureActivity : BaseActivity() {
  private lateinit var binding: ActivityCaptureBinding
  private var imageCapture: ImageCapture? = null
  private var cameraDenied = false
  private var busy = false

  private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    Timber.d("Gallery returned %s", uri)
    if (uri != null) importAndAnalyze(uri, cameraFile = null)
  }

  private val requestCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    Timber.i("Camera permission granted=%s", granted)
    if (granted) startCamera() else showCameraOff(denied = true)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityCaptureBinding.inflate(layoutInflater)
    setContentView(binding.root)
    fitSystemBars(binding.root)
    binding.bar.title.setText(R.string.title_capture)
    binding.bar.back.setOnClickListener { finish() }
    binding.viewfinder.clipToOutline = true

    binding.pick.setOnClickListener { openGallery() }
    binding.shoot.setOnClickListener { if (imageCapture != null) takePhoto() else askForCamera() }
    binding.enableCamera.setOnClickListener { askForCamera() }
  }

  override fun onStart() {
    super.onStart()
    // Also after a trip to the app's settings page, where the permission may have been given.
    if (imageCapture == null && hasCameraPermission()) startCamera()
  }

  private fun hasCameraPermission() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

  private fun askForCamera() {
    val blocked = cameraDenied && !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)
    if (blocked) {
      // Android no longer shows the dialog after repeated denials: the app's settings page is the way left.
      startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    } else {
      requestCamera.launch(Manifest.permission.CAMERA)
    }
  }

  private fun startCamera() {
    val future = ProcessCameraProvider.getInstance(this)
    future.addListener({
      try {
        val provider = future.get()
        val preview = Preview.Builder().build().also { it.surfaceProvider = binding.preview.surfaceProvider }
        val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
        provider.unbindAll()
        provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
        imageCapture = capture
        showCameraOn()
        Timber.i("Camera bound")
      } catch (e: Exception) {
        Timber.e(e, "Camera could not be started")
        showCameraOff(denied = false, failed = true)
      }
    }, ContextCompat.getMainExecutor(this))
  }

  private fun showCameraOn() {
    binding.cameraOff.isVisible = false
    binding.preview.isVisible = true
    binding.frame.isVisible = true
    binding.frameLabel.isVisible = true
  }

  private fun showCameraOff(denied: Boolean, failed: Boolean = false) {
    cameraDenied = denied
    imageCapture = null
    binding.preview.isVisible = false
    binding.frame.isVisible = false
    binding.frameLabel.isVisible = false
    binding.cameraOff.isVisible = true
    binding.enableCamera.isVisible = !failed
    val blocked = denied && !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)
    binding.enableCamera.setText(if (blocked) R.string.action_open_app_settings else R.string.action_enable_camera)
    binding.cameraOffBody.setText(
      when {
        failed -> R.string.camera_failed_body
        denied -> R.string.camera_denied_body
        else -> R.string.camera_off_body
      }
    )
  }

  private fun openGallery() {
    if (busy) return
    try {
      pickPhoto.launch("image/*")
    } catch (e: ActivityNotFoundException) {
      Timber.w(e, "No app answers ACTION_GET_CONTENT for images")
      message(R.string.capture_no_gallery)
    }
  }

  private fun takePhoto() {
    val capture = imageCapture ?: return
    if (busy) return
    setBusy(true)
    val file = ServiceLocator.photos(this).newCameraFile()
    val options = ImageCapture.OutputFileOptions.Builder(file).build()
    capture.takePicture(options, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
      override fun onImageSaved(output: ImageCapture.OutputFileResults) {
        Timber.d("Photo taken: %d bytes", file.length())
        importAndAnalyze(Uri.fromFile(file), cameraFile = file)
      }

      override fun onError(exception: ImageCaptureException) {
        Timber.e(exception, "Photo capture failed")
        file.delete()
        setBusy(false)
        message(R.string.capture_shot_failed)
      }
    })
  }

  /** Downscales the photo into the app's storage and opens the Result screen on it. */
  private fun importAndAnalyze(uri: Uri, cameraFile: File?) {
    setBusy(true)
    lifecycleScope.launch {
      try {
        val photo = ServiceLocator.photos(this@CaptureActivity).importPhoto(uri)
        Timber.i("Photo ready: %s (%d bytes)", photo.name, photo.length())
        startActivity(ResultActivity.intent(this@CaptureActivity, photo.absolutePath))
      } catch (e: Exception) {
        Timber.e(e, "Photo could not be imported from %s", uri)
        message(R.string.capture_failed)
      } finally {
        cameraFile?.delete()
        setBusy(false)
      }
    }
  }

  private fun setBusy(value: Boolean) {
    busy = value
    binding.preparing.isVisible = value
    binding.pick.isEnabled = !value
    binding.shoot.isEnabled = !value
  }

  private fun message(textRes: Int) = Snackbar.make(binding.root, textRes, Snackbar.LENGTH_LONG).show()
}
