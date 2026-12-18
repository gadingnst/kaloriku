package dev.gading.kaloriku.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One eaten food item in the daily log. `day` is the local date (yyyy-MM-dd) the entry counts towards. */
@Entity(tableName = "food_entries", indices = [Index("day")])
data class FoodEntry(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val portion: String,
  val kcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
  val photoPath: String?,
  val day: String,
  val createdAt: Long,
)

/** Total kcal of one day, for the history list. */
data class DayTotal(
  val day: String,
  val totalKcal: Int,
  val itemCount: Int,
)
