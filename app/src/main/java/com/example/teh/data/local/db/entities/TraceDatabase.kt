package com.example.teh.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.teh.data.local.db.entities.BatchEntity
import com.example.teh.data.local.db.entities.StepEntity

@Database(
    entities = [BatchEntity::class, StepEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TraceDatabase : RoomDatabase() {

    abstract fun traceDao(): TraceDao

    companion object {
        @Volatile
        private var INSTANCE: TraceDatabase? = null

        fun getInstance(context: Context): TraceDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    TraceDatabase::class.java,
                    "traceability.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
