package com.sloth.ping.ui.traceroute

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.sloth.ping.R
import com.sloth.ping.data.model.TracerouteHop
import com.sloth.ping.databinding.FragmentTracerouteTestBinding
import kotlinx.coroutines.launch

class TracerouteTestFragment : Fragment() {

    private var _binding: FragmentTracerouteTestBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TracerouteTestViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTracerouteTestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etTarget.setText("www.baidu.com")

        binding.btnStart.setOnClickListener {
            val currentState = viewModel.state.value
            if (currentState is TracerouteState.Running) {
                // traceroute 无法取消，显示提示
                Toast.makeText(requireContext(), "Traceroute is running and cannot be cancelled. Please wait.", Toast.LENGTH_LONG).show()
            } else {
                // 开始测试
                viewModel.setTarget(binding.etTarget.text.toString())
                binding.hopsContainer.removeAllViews()
                binding.completionContainer.isVisible = false
                binding.headerRow.isVisible = false
                viewModel.startTest()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                when (state) {
                    is TracerouteState.Idle -> {
                        binding.btnStart.text = getString(R.string.start_test)
                        binding.btnStart.isEnabled = true
                        binding.progressBar.isVisible = false
                        binding.tvStatus.isVisible = false
                    }
                    is TracerouteState.Running -> {
                        binding.btnStart.text = "Running..."
                        binding.btnStart.isEnabled = false  // 禁用按钮，因为无法取消
                        binding.progressBar.isVisible = true
                        binding.tvStatus.isVisible = true
                        binding.tvStatus.text = "Discovering route to ${viewModel.target.value} (cannot be cancelled)"
                        binding.headerRow.isVisible = true

                        displayHops(state.hops)
                    }
                    is TracerouteState.Complete -> {
                        binding.btnStart.text = getString(R.string.start_test)
                        binding.btnStart.isEnabled = true
                        binding.progressBar.isVisible = false
                        binding.tvStatus.isVisible = false

                        displayCompletion(state.result)
                    }
                    is TracerouteState.Error -> {
                        binding.btnStart.text = getString(R.string.start_test)
                        binding.btnStart.isEnabled = true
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

    private fun displayHops(hops: List<TracerouteHop>) {
        if (hops.isEmpty()) return

        val lastHop = hops.last()
        val row = LinearLayout(requireContext())
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(16, 8, 16, 8)

        val hopNumber = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.3f)
            text = lastHop.hopNumber.toString()
        }

        val address = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.4f)
            text = lastHop.displayAddress()
            if (lastHop.isTimeout) setTextColor(Color.GRAY)
        }

        val rtt = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.3f)
            text = lastHop.displayRtt()
            gravity = Gravity.END
            if (lastHop.isTimeout) setTextColor(Color.GRAY)
        }

        row.addView(hopNumber)
        row.addView(address)
        row.addView(rtt)

        binding.hopsContainer.addView(row)
    }

    private fun displayCompletion(result: com.sloth.ping.data.model.TracerouteResult) {
        binding.completionContainer.isVisible = true

        if (result.reachedDestination) {
            binding.tvCompletionStatus.text = getString(R.string.reached_destination)
            binding.tvCompletionStatus.setTextColor(resources.getColor(R.color.success_green, null))
        } else {
            binding.tvCompletionStatus.text = getString(R.string.traceroute_incomplete)
            binding.tvCompletionStatus.setTextColor(resources.getColor(R.color.timeout_gray, null))
        }

        binding.tvTotalHops.text = "${getString(R.string.total_hops)}: ${result.hops.size}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
