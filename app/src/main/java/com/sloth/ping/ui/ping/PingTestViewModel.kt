package com.sloth.ping.ui.ping

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sloth.ping.data.model.PingEvent
import com.sloth.ping.data.model.PingResult
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.data.model.TestType
import com.sloth.ping.data.repository.TestHistoryRepository
import com.sloth.ping.network.PingExecutor
import com.sloth.ping.util.Constants
import com.sloth.ping.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PingTestState {
    object Idle : PingTestState()
    data class Running(
        val currentAttempt: Int,
        val totalAttempts: Int,
        val liveResults: List<Double>
    ) : PingTestState()
    data class Complete(val result: PingResult) : PingTestState()
    data class Error(val message: String) : PingTestState()
}

class PingTestViewModel(application: Application) : AndroidViewModel(application) {

    private val executor = PingExecutor()
    private val repository = TestHistoryRepository(
        com.sloth.ping.data.database.AppDatabase.getDatabase(application).testRecordDao()
    )

    private val _state = MutableStateFlow<PingTestState>(PingTestState.Idle)
    val state: StateFlow<PingTestState> = _state.asStateFlow()

    private val _target = MutableStateFlow("www.baidu.com")
    val target: StateFlow<String> = _target.asStateFlow()

    private val _pingCount = MutableStateFlow(Constants.DEFAULT_PING_COUNT)
    val pingCount: StateFlow<Int> = _pingCount.asStateFlow()

    private val _isInfinite = MutableStateFlow(false)
    val isInfinite: StateFlow<Boolean> = _isInfinite.asStateFlow()

    private var isRunning = true

    fun setTarget(value: String) {
        _target.value = value
    }

    fun setPingCount(value: Int) {
        if (value >= 1) _pingCount.value = value
    }

    fun setInfinite(value: Boolean) {
        _isInfinite.value = value
    }

    fun startTest() {
        val targetValue = _target.value.trim()

        if (!NetworkUtils.isValidTarget(targetValue)) {
            _state.value = PingTestState.Error(Constants.INVALID_TARGET_ERROR)
            return
        }

        if (!NetworkUtils.isNetworkAvailable(getApplication())) {
            _state.value = PingTestState.Error(Constants.NO_NETWORK_ERROR)
            return
        }

        isRunning = true
        val count = if (_isInfinite.value) 0 else _pingCount.value
        val rttList = mutableListOf<Double>()

        viewModelScope.launch {
            _state.value = PingTestState.Running(0, if (_isInfinite.value) -1 else count, emptyList())

            executor.executePing(
                target = targetValue,
                count = count,
                isInfinite = _isInfinite.value,
                isRunning = { isRunning }
            ).collect { event ->
                when (event) {
                    is PingEvent.InFlight -> {
                        _state.value = PingTestState.Running(
                            event.attemptNumber,
                            event.total,
                            rttList.toList()
                        )
                    }
                    is PingEvent.Success -> {
                        rttList.add(event.rttMs)
                        _state.value = PingTestState.Running(
                            event.attemptNumber,
                            if (_isInfinite.value) -1 else count,
                            rttList.toList()
                        )
                    }
                    is PingEvent.Timeout -> {
                        _state.value = PingTestState.Running(
                            event.attemptNumber,
                            if (_isInfinite.value) -1 else count,
                            rttList.toList()
                        )
                    }
                    is PingEvent.Complete -> {
                        _state.value = PingTestState.Complete(event.result)
                        saveToHistory(event.result)
                    }
                }
            }
        }
    }

    fun stopTest() {
        isRunning = false
    }

    fun resetTest() {
        isRunning = false
        _state.value = PingTestState.Idle
    }

    private fun saveToHistory(result: PingResult) {
        viewModelScope.launch {
            val record = TestRecord(
                testType = TestType.PING,
                target = result.target,
                timestamp = result.timestamp,
                summary = result.toSummary(),
                minLatencyMs = result.minLatencyMs,
                maxLatencyMs = result.maxLatencyMs,
                avgLatencyMs = result.avgLatencyMs,
                packetLossPercent = result.packetLossPercent
            )
            repository.insertRecord(record)
        }
    }
}
