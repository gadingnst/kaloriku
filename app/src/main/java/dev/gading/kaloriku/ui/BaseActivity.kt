package dev.gading.kaloriku.ui

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** What every screen shares: it draws edge to edge with dark system bar icons, and keeps clear of the bars. */
abstract class BaseActivity : AppCompatActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    super.onCreate(savedInstanceState)
  }

  /**
   * Pads [root] below the status bar and beside a cutout, and pads each of [bottoms] above the navigation bar and
   * the keyboard, on top of the padding its layout gave it.
   */
  protected fun fitSystemBars(root: View, bottoms: List<View> = listOf(root)) {
    val rootTop = root.paddingTop
    val bottomPaddings = bottoms.map { it.paddingBottom }
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
      val types = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
        WindowInsetsCompat.Type.ime()
      val inset = insets.getInsets(types)
      root.updatePadding(left = inset.left, top = rootTop + inset.top, right = inset.right)
      bottoms.forEachIndexed { index, view -> view.updatePadding(bottom = bottomPaddings[index] + inset.bottom) }
      insets
    }
  }
}
