package dev.gading.kaloriku.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * One saved scan: a plate of food with its totals. `day` is the local date (yyyy-MM-dd) it counts towards;
 * the totals are the sums of its [MealItem]s at the moment it was saved.
 */
@Entity(tableName = "meals", indices = [Index("day")])
data class Meal(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val photoPath: String?,
  val day: String,
  val createdAt: Long,
  val kcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
  val confidence: String,
)

/** One detected food of a [Meal], with the portion multiplier already applied to its numbers. */
@Entity(
  tableName = "meal_items",
  foreignKeys = [
    ForeignKey(entity = Meal::class, parentColumns = ["id"], childColumns = ["mealId"], onDelete = ForeignKey.CASCADE),
  ],
  indices = [Index("mealId")],
)
data class MealItem(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val mealId: Long,
  val name: String,
  val description: String,
  val tags: List<String>,
  val portion: String,
  val multiplier: Double,
  val kcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
)

data class MealWithItems(
  @Embedded val meal: Meal,
  @Relation(parentColumn = "id", entityColumn = "mealId") val items: List<MealItem>,
)

/** Total kcal of one day, for the history chart and the day cards. */
data class DayTotal(
  val day: String,
  val totalKcal: Int,
  val mealCount: Int,
)
