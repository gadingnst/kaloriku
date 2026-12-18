package dev.gading.kaloriku.demo

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.ui.MainActivity
import kotlinx.coroutines.launch

/**
 * Debug build only: replaces the log with the demo week and opens Today. Started from a computer with
 * `adb shell am start -n dev.gading.kaloriku.debug/dev.gading.kaloriku.demo.DemoSeedActivity`.
 */
class DemoSeedActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    lifecycleScope.launch {
      DemoLog.replaceLog(this@DemoSeedActivity, ServiceLocator.database(this@DemoSeedActivity).mealDao(), ServiceLocator.clock)
      Toast.makeText(this@DemoSeedActivity, "Minggu contoh dimuat", Toast.LENGTH_SHORT).show()
      startActivity(Intent(this@DemoSeedActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
      finish()
    }
  }
}
