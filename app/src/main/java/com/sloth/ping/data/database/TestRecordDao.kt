package com.sloth.ping.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.sloth.ping.data.model.TestRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface TestRecordDao {
    @Query("SELECT * FROM test_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<TestRecord>>

    @Insert
    suspend fun insertRecord(record: TestRecord)

    @Query("DELETE FROM test_records WHERE id = (SELECT id FROM test_records ORDER BY timestamp ASC LIMIT 1)")
    suspend fun deleteOldestRecord()

    @Query("SELECT COUNT(*) FROM test_records")
    suspend fun getRecordCount(): Int

    @Query("DELETE FROM test_records")
    suspend fun deleteAllRecords()
}
