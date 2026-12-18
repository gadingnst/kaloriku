package dev.gading.kaloriku.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FoodEntry::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
  abstract fun foodDao(): FoodDao

  companion object {
    fun create(context: Context): AppDatabase =
      Room.databaseBuilder(context, AppDatabase::class.java, "kaloriku.db").build()
  }
}
