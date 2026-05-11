package com.sloth.ping.ui.ping

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.sloth.ping.R
import com.sloth.ping.databinding.FragmentPingTestBinding
import kotlinx.coroutines.launch

class PingTestFragment : Fragment() {

    private var _binding: FragmentPingTestBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PingTestViewModel by viewModels()

    private val liveResultsText = StringBuilder()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPingTestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etTarget.setText("www.baidu.com")
        binding.etPingCount.setText("20")

        binding.cbInfinite.setOnCheckedChangeListener { _, isChecked ->
            binding.tilPingCount.isEnabled = !isChecked
            viewModel.setInfinite(isChecked)
        }

        binding.etPingCount.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val text = binding.etPingCount.text.toString()
                val count = text.toIntOrNull() ?: com.sloth.ping.util.Constants.DEFAULT_PING_COUNT
                viewModel.setPingCount(count)
            }
        }

        binding.btnStartStop.setOnClickListener {
            val currentState = viewModel.state.value
            if (currentState is PingTestState.Running) {
                viewModel.stopTest()
            } else {
                viewModel.setTarget(binding.etTarget.text.toString())
                val pingCountText = binding.etPingCount.text.toString()
                val pingCount = pingCountText.toIntOrNull() ?: com.sloth.ping.util.Constants.DEFAULT_PING_COUNT
                viewModel.setPingCount(pingCount)
                liveResultsText.clear()
                binding.tvResults.text = ""
                binding.statsContainer.isVisible = false
                viewModel.startTest()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.target.collect { target ->
                binding.etTarget.setText(target)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                when (state) {
                    is PingTestState.Idle -> {
                        binding.btnStartStop.text = getString(R.string.start_test)
                        binding.btnStartStop.isEnabled = true
                        binding.progressBar.isVisible = false
                        binding.tvStatus.isVisible = false
                    }
                    is PingTestState.Running -> {
                        binding.btnStartStop.text = getString(R.string.stop_test)
                        binding.btnStartStop.isEnabled = true
                        binding.progressBar.isVisible = true
                        binding.tvStatus.isVisible = true

                        val totalText = if (state.totalAttempts > 0) state.totalAttempts.toString() else "∞"
                        binding.tvStatus.text = "${state.currentAttempt}/$totalText"

                        if (state.liveResults.isNotEmpty()) {
                            liveResultsText.append("Reply: ${state.liveResults.last()}ms\n")
                            binding.tvResults.text = liveResultsText.toString()
                        }
                    }
                    is PingTestState.Complete -> {
                        binding.btnStartStop.text = getString(R.string.start_test)
                        binding.btnStartStop.isEnabled = true
                        binding.progressBar.isVisible = false
                        binding.tvStatus.isVisible = true
                        binding.tvStatus.text = getString(R.string.test_complete)

                        displayResults(state.result)
                    }
                    is PingTestState.Error -> {
                        binding.btnStartStop.text = getString(R.string.start_test)
                        binding.btnStartStop.isEnabled = true
                        binding.progressBar.isVisible = false
                        binding.tvStatus.isVisible = false
                        showErrorDialog(state.message)
                    }
                }
            }
        }
    }

    private fun showErrorDialog(message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun displayResults(result: com.sloth.ping.data.model.PingResult) {
        binding.statsContainer.isVisible = true
        binding.tvMinLatency.text = result.minLatencyMs?.let { "%.1f ms".format(it) } ?: "N/A"
        binding.tvMaxLatency.text = result.maxLatencyMs?.let { "%.1f ms".format(it) } ?: "N/A"
        binding.tvAvgLatency.text = result.avgLatencyMs?.let { "%.1f ms".format(it) } ?: "N/A"
        binding.tvPacketLoss.text = "%.1f%%".format(result.packetLossPercent)
        binding.tvTotalAttempts.text = result.totalAttempts.toString()
        binding.tvSuccessfulReplies.text = result.successfulReplies.toString()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
