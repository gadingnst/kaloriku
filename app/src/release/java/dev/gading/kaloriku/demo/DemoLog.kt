package dev.gading.kaloriku.demo

import android.content.Context
import dev.gading.kaloriku.data.MealDao
import java.time.Clock

/** The release build carries no demo week (its photos and meals are in the debug build only). */
object DemoLog {
  @Suppress("UNUSED_PARAMETER")
  suspend fun replaceLog(context: Context, dao: MealDao, clock: Clock) = Unit
}
