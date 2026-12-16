package com.example.droidscope.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter fun fromType(t: ReportType): String = t.name
    @TypeConverter fun toType(s: String): ReportType = runCatching { ReportType.valueOf(s) }.getOrDefault(ReportType.FULL)
}

@Database(entities = [ReportEntity::class, SnapshotEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class DroidScopeDatabase : RoomDatabase() {
    abstract fun reports(): ReportDao
    abstract fun snapshots(): SnapshotDao

    companion object {
        @Volatile private var instance: DroidScopeDatabase? = null
        fun get(context: Context): DroidScopeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, DroidScopeDatabase::class.java, "droidscope.db")
                .build().also { instance = it }
        }
    }
}
