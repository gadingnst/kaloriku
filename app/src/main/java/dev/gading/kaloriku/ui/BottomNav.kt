package dev.gading.kaloriku.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import dev.gading.kaloriku.databinding.ViewBottomNavBinding

/**
 * The bar under Today and History. Today is the bottom of the stack and History sits on it, so "Hari ini" from
 * History closes History; the tabs change without a slide, as tabs do.
 */
object BottomNav {
  enum class Tab { TODAY, HISTORY }

  fun bind(nav: ViewBottomNavBinding, activity: Activity, current: Tab) {
    nav.navToday.isSelected = current == Tab.TODAY
    nav.navHistory.isSelected = current == Tab.HISTORY
    nav.navTodayLabel.typeface = if (current == Tab.TODAY) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    nav.navHistoryLabel.typeface = if (current == Tab.HISTORY) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

    nav.navToday.setOnClickListener {
      if (current != Tab.TODAY) {
        activity.finish()
        activity.noTransition()
      }
    }
    nav.navHistory.setOnClickListener {
      if (current != Tab.HISTORY) {
        activity.startActivity(Intent(activity, HistoryActivity::class.java))
        activity.noTransition()
      }
    }
    nav.navScan.setOnClickListener { activity.startActivity(Intent(activity, CaptureActivity::class.java)) }
  }

  @Suppress("DEPRECATION")
  private fun Activity.noTransition() = overridePendingTransition(0, 0)
}
