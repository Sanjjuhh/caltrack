package com.caltrack.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.caltrack.app.data.local.dao.MealDao
import com.caltrack.app.data.local.dao.ProfileDao
import com.caltrack.app.data.local.dao.WeightDao
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.UserProfileEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity

@Database(
    entities = [MealEntity::class, WeightEntryEntity::class, UserProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CalTrackDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun weightDao(): WeightDao
    abstract fun profileDao(): ProfileDao

    companion object {
        fun create(context: Context): CalTrackDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                CalTrackDatabase::class.java,
                "caltrack.db"
            ).build()
        }
    }
}
