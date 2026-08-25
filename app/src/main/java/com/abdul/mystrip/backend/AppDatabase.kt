package com.abdul.mystrip.backend

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

// This annotation will register the table and always update database version
@Database(entities = [StripProject::class], version = 14, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    // Register DAO (DATA ACCESS OBJECT) this is for defined database interaction method like CRUD
    abstract fun stripProjectDao(): StripProjectDao
    // This companion project has its task as a "Gate Guard" (Singleton)
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            // If instance is already exist, return, else create new
            return INSTANCE?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mystrip_database"
                )
                    .fallbackToDestructiveMigration(true) // Destruct database if version changed
                    .build()

                INSTANCE = instance
                instance
            }
        }
// this function will make database for the apps to automatically configured in android
    }
}