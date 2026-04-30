package com.sloth.ping.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.data.model.TestType

class TestTypeConverter {
    @TypeConverter
    fun fromTestType(value: TestType): String = value.name

    @TypeConverter
    fun toTestType(value: String): TestType = TestType.valueOf(value)
}

@Database(entities = [TestRecord::class], version = 1, exportSchema = false)
@TypeConverters(TestTypeConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun testRecordDao(): TestRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "network_test_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
