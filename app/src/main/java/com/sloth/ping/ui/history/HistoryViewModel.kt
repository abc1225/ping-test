package com.sloth.ping.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.data.repository.TestHistoryRepository
import kotlinx.coroutines.flow.Flow

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TestHistoryRepository(
        com.sloth.ping.data.database.AppDatabase.getDatabase(application).testRecordDao()
    )

    fun getHistory(): Flow<List<TestRecord>> = repository.getAllRecords()
}
