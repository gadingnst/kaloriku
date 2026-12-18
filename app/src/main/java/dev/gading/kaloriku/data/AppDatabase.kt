package dev.gading.kaloriku.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Database(entities = [Meal::class, MealItem::class], version = 1, exportSchema = false)
@TypeConverters(TagsConverter::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao

  companion object {
    fun create(context: Context): AppDatabase =
      Room.databaseBuilder(context, AppDatabase::class.java, "kaloriku.db").build()

    fun inMemory(context: Context): AppDatabase =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
  }
}

/** A food's tags are kept as a JSON array in one column. */
class TagsConverter {
  private val serializer = ListSerializer(String.serializer())

  @TypeConverter
  fun toColumn(tags: List<String>): String = Json.encodeToString(serializer, tags)

  @TypeConverter
  fun fromColumn(column: String): List<String> = Json.decodeFromString(serializer, column)
}
