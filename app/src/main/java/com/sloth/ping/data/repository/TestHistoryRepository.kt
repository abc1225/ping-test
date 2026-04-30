package com.sloth.ping.data.repository

import com.sloth.ping.data.database.TestRecordDao
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.util.Constants.MAX_HISTORY
import kotlinx.coroutines.flow.Flow

class TestHistoryRepository(private val dao: TestRecordDao) {

    fun getAllRecords(): Flow<List<TestRecord>> = dao.getAllRecords()

    suspend fun insertRecord(record: TestRecord) {
        val count = dao.getRecordCount()
        if (count >= MAX_HISTORY) {
            dao.deleteOldestRecord()
        }
        dao.insertRecord(record)
    }
}
