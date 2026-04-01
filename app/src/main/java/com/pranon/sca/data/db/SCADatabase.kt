package com.pranon.sca.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DeviceAssignment::class], version = 1, exportSchema = false)
abstract class SCADatabase : RoomDatabase() {

    abstract fun deviceAssignmentDao(): DeviceAssignmentDao

    companion object {
        @Volatile
        private var INSTANCE: SCADatabase? = null

        fun getInstance(context: Context): SCADatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SCADatabase::class.java,
                    "sca_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
