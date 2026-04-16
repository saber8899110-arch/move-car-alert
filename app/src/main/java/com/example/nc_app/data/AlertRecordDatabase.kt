package com.example.nc_app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * 提醒记录数据库
 */
@Database(entities = [AlertRecord::class], version = 1, exportSchema = false)
abstract class AlertRecordDatabase : RoomDatabase() {

    abstract fun alertRecordDao(): AlertRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AlertRecordDatabase? = null

        fun getDatabase(context: Context): AlertRecordDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlertRecordDatabase::class.java,
                    "alert_record_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
