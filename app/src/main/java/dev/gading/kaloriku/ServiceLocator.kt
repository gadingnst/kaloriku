package dev.gading.kaloriku

import android.content.Context
import dev.gading.kaloriku.data.AppDatabase
import dev.gading.kaloriku.data.MealLog
import dev.gading.kaloriku.data.Settings
import dev.gading.kaloriku.llm.FoodAnalyzer
import dev.gading.kaloriku.llm.NougateAnalyzer
import dev.gading.kaloriku.util.PhotoStore
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import timber.log.Timber
import java.time.Clock
import java.util.concurrent.TimeUnit

/** Where the screens get their dependencies. Tests swap in an in-memory database, a fake analyzer and a fixed clock. */
object ServiceLocator {
  @Volatile private var database: AppDatabase? = null
  @Volatile private var analyzer: FoodAnalyzer? = null
  @Volatile var clock: Clock = Clock.systemDefaultZone()
    private set

  fun database(context: Context): AppDatabase =
    database ?: synchronized(this) { database ?: AppDatabase.create(context.applicationContext).also { database = it } }

  fun mealLog(context: Context) = MealLog(database(context).mealDao(), clock)

  fun settings(context: Context) = Settings(context.applicationContext)

  fun photos(context: Context) = PhotoStore(context.applicationContext)

  fun analyzer(): FoodAnalyzer = analyzer ?: synchronized(this) { analyzer ?: createAnalyzer().also { analyzer = it } }

  private fun createAnalyzer(): FoodAnalyzer {
    val client = OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .apply {
        if (BuildConfig.DEBUG) {
          // Request and response lines only (no image bytes), key hidden.
          val logging = HttpLoggingInterceptor { Timber.tag("OkHttp").d(it) }
          logging.level = HttpLoggingInterceptor.Level.BASIC
          logging.redactHeader("Authorization")
          addInterceptor(logging)
        }
      }
      .build()
    return NougateAnalyzer(client, BuildConfig.NOUGATE_BASE_URL, BuildConfig.NOUGATE_MODEL, BuildConfig.NOUGATE_API_KEY)
  }

  /** For tests: replace what the screens are given. */
  fun override(database: AppDatabase, analyzer: FoodAnalyzer, clock: Clock) {
    this.database?.close()
    this.database = database
    this.analyzer = analyzer
    this.clock = clock
  }

  fun reset() {
    database?.close()
    database = null
    analyzer = null
    clock = Clock.systemDefaultZone()
  }
}
