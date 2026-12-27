package com.caltrack.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.caltrack.app.data.local.dao.MealDao
import com.caltrack.app.data.local.dao.ProfileDao
import com.caltrack.app.data.local.dao.WeightDao
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.UserProfileEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity

@Database(
    entities = [MealEntity::class, WeightEntryEntity::class, UserProfileEntity::class],
    version = 3,
    exportSchema = false
)
abstract class CalTrackDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun weightDao(): WeightDao
    abstract fun profileDao(): ProfileDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN dailyCalorieGoal INTEGER NOT NULL DEFAULT ${UserProfileEntity.DEFAULT_CALORIE_GOAL}"
                )
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN dailyProteinGoalG INTEGER NOT NULL DEFAULT ${UserProfileEntity.DEFAULT_PROTEIN_GOAL_G}"
                )
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN dailyCarbsGoalG INTEGER NOT NULL DEFAULT ${UserProfileEntity.DEFAULT_CARBS_GOAL_G}"
                )
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN dailyFatsGoalG INTEGER NOT NULL DEFAULT ${UserProfileEntity.DEFAULT_FATS_GOAL_G}"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE meals ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun create(context: Context): CalTrackDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                CalTrackDatabase::class.java,
                "caltrack.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
