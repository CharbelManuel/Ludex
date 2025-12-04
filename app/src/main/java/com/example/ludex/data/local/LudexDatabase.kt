package com.example.ludex.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ludex.data.local.dao.UserDao
import com.example.ludex.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LudexDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: LudexDatabase? = null

        fun getInstance(context: Context): LudexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): LudexDatabase {
            return Room.databaseBuilder(
                context.applicationContext,      // Context
                LudexDatabase::class.java,       // Database class
                "ludex_database"                 // Database name
            )
                // Optional: for development only, rebuild DB on schema changes
                //.fallbackToDestructiveMigration()
                .build()
        }
    }
}
