package com.sloth.ping.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.sloth.ping.R
import com.sloth.ping.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnPingTest.setOnClickListener {
            try {
                findNavController().navigate(R.id.pingTestFragment)
            } catch (e: Exception) {
                showError("Failed to open Ping Test: ${e.message}")
            }
        }

        binding.btnTracerouteTest.setOnClickListener {
            try {
                findNavController().navigate(R.id.tracerouteTestFragment)
            } catch (e: Exception) {
                showError("Failed to open Traceroute: ${e.message}")
            }
        }

        binding.btnHistory.setOnClickListener {
            try {
                findNavController().navigate(R.id.historyFragment)
            } catch (e: Exception) {
                showError("Failed to open History: ${e.message}")
            }
        }
    }

    private fun showError(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
