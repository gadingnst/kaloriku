package dev.gading.kaloriku

import android.app.Application
import android.os.StrictMode
import timber.log.Timber

class KaloriApp : Application() {
  override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
      // Logcat tag per class; filter with `adb logcat -s KaloriKu` style tags or by package.
      // Once per process: tests on the JVM create the Application again for every test.
      if (Timber.treeCount == 0) Timber.plant(Timber.DebugTree())
      StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build())
      StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().penaltyLog().build())
    }
    Timber.i("KaloriKu %s started", BuildConfig.VERSION_NAME)
  }
}
