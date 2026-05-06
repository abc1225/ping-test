package com.sloth.ping.ui.traceroute

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.data.model.TestType
import com.sloth.ping.data.model.TracerouteEvent
import com.sloth.ping.data.model.TracerouteHop
import com.sloth.ping.data.model.TracerouteResult
import com.sloth.ping.data.repository.TestHistoryRepository
import com.sloth.ping.network.TracerouteExecutor
import com.sloth.ping.util.Constants
import com.sloth.ping.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TracerouteState {
    object Idle : TracerouteState()
    data class Running(val hops: List<TracerouteHop>) : TracerouteState()
    data class Complete(val result: TracerouteResult) : TracerouteState()
    data class Error(val message: String) : TracerouteState()
}

class TracerouteTestViewModel(application: Application) : AndroidViewModel(application) {

    private var executor = TracerouteExecutor()
    private val repository = TestHistoryRepository(
        com.sloth.ping.data.database.AppDatabase.getDatabase(application).testRecordDao()
    )

    private val _state = MutableStateFlow<TracerouteState>(TracerouteState.Idle)
    val state: StateFlow<TracerouteState> = _state.asStateFlow()

    private val _target = MutableStateFlow("")
    val target: StateFlow<String> = _target.asStateFlow()

    private var currentJob: kotlinx.coroutines.Job? = null

    fun setTarget(value: String) {
        _target.value = value
    }

    fun startTest() {
        val targetValue = _target.value.trim()

        if (!NetworkUtils.isValidTarget(targetValue)) {
            _state.value = TracerouteState.Error(Constants.INVALID_TARGET_ERROR)
            return
        }

        if (!NetworkUtils.isNetworkAvailable(getApplication())) {
            _state.value = TracerouteState.Error(Constants.NO_NETWORK_ERROR)
            return
        }

        // 如果已有测试在运行，不启动新的
        if (currentJob != null && currentJob!!.isActive) {
            _state.value = TracerouteState.Error("Traceroute is already running. Please wait for it to complete.")
            return
        }

        // 创建新的 executor 实例
        executor = TracerouteExecutor()
        
        currentJob = viewModelScope.launch {
            _state.value = TracerouteState.Running(emptyList())

            executor.executeTraceroute(target = targetValue).collect { event ->
                Log.d("sloth TracerouteTestViewModel", "Log: $event")
                when (event) {
                    is TracerouteEvent.HopDiscovered -> {
                        val currentState = _state.value
                        val currentHops = if (currentState is TracerouteState.Running) {
                            currentState.hops
                        } else emptyList()
                        _state.value = TracerouteState.Running(currentHops + event.hop)
                    }
                    is TracerouteEvent.Complete -> {
                        _state.value = TracerouteState.Complete(event.result)
                        saveToHistory(event.result)
                        currentJob = null
                    }
                    is TracerouteEvent.Timeout -> {
                        val currentState = _state.value
                        val currentHops = if (currentState is TracerouteState.Running) {
                            currentState.hops
                        } else emptyList()
                        val result = TracerouteResult(
                            target = targetValue,
                            hops = currentHops,
                            reachedDestination = false
                        )
                        _state.value = TracerouteState.Complete(result)
                        saveToHistory(result)
                        currentJob = null
                    }
                }
            }
        }
    }

    fun resetTest() {
        _state.value = TracerouteState.Idle
    }

    fun cancelTest() {
        executor.cancel()
        val currentState = _state.value
        if (currentState is TracerouteState.Running) {
            // 立即完成当前测试，显示已发现的跳数
            val result = TracerouteResult(
                target = _target.value,
                hops = currentState.hops,
                reachedDestination = false
            )
            _state.value = TracerouteState.Complete(result)
            saveToHistory(result)
        }
        currentJob?.cancel()
        currentJob = null
    }

    private fun saveToHistory(result: TracerouteResult) {
        viewModelScope.launch {
            val record = TestRecord(
                testType = TestType.TRACEROUTE,
                target = result.target,
                timestamp = result.timestamp,
                summary = result.toSummary(),
                hopCount = result.hops.size,
                reachedDestination = result.reachedDestination
            )
            repository.insertRecord(record)
        }
    }
}
