package dev.gading.kaloriku

import android.content.Context
import dev.gading.kaloriku.data.AppDatabase
import dev.gading.kaloriku.data.Settings
import dev.gading.kaloriku.llm.FoodAnalyzer
import dev.gading.kaloriku.llm.NougateAnalyzer
import dev.gading.kaloriku.util.PhotoStore
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import timber.log.Timber
import java.util.concurrent.TimeUnit

/** Where the screens get their dependencies. Tests swap in an in-memory database and a fake analyzer. */
object ServiceLocator {
  @Volatile private var database: AppDatabase? = null
  @Volatile private var analyzer: FoodAnalyzer? = null

  fun database(context: Context): AppDatabase =
    database ?: synchronized(this) { database ?: AppDatabase.create(context.applicationContext).also { database = it } }

  fun settings(context: Context) = Settings(context.applicationContext)

  fun photos(context: Context) = PhotoStore(context.applicationContext)

  fun analyzer(context: Context): FoodAnalyzer =
    analyzer ?: synchronized(this) { analyzer ?: createAnalyzer(context.applicationContext).also { analyzer = it } }

  private fun createAnalyzer(context: Context): FoodAnalyzer {
    val settings = Settings(context)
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
    return NougateAnalyzer(client, { settings.baseUrl }, { settings.model }, BuildConfig.NOUGATE_API_KEY)
  }

  /** For tests: replace the database and/or analyzer. */
  fun override(database: AppDatabase? = this.database, analyzer: FoodAnalyzer? = this.analyzer) {
    this.database = database
    this.analyzer = analyzer
  }

  fun reset() {
    database?.close()
    database = null
    analyzer = null
  }
}
