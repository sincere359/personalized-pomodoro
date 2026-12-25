package com.pomodoro.paper.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        FocusSessionEntity::class,
        SoundComboEntity::class,
        BlockRuleEntity::class,
        ActiveSessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun sessionDao(): SessionDao
    abstract fun comboDao(): ComboDao
    abstract fun blockRuleDao(): BlockRuleDao
    abstract fun activeSessionDao(): ActiveSessionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "pomodoro.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
