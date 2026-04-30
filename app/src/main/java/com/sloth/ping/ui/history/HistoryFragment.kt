package com.sloth.ping.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sloth.ping.R
import com.sloth.ping.data.model.TestRecord
import com.sloth.ping.data.model.TestType
import com.sloth.ping.databinding.FragmentHistoryBinding
import com.sloth.ping.databinding.ItemTestRecordBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HistoryViewModel by viewModels()

    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = HistoryAdapter()
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getHistory().collect { records ->
                if (records.isEmpty()) {
                    binding.tvEmpty.isVisible = true
                    binding.rvHistory.isVisible = false
                } else {
                    binding.tvEmpty.isVisible = false
                    binding.rvHistory.isVisible = true
                    adapter.submitList(records)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class HistoryAdapter : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    private var records: List<TestRecord> = emptyList()

    fun submitList(newRecords: List<TestRecord>) {
        records = newRecords
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTestRecordBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(records[position])
    }

    override fun getItemCount() = records.size

    class ViewHolder(private val binding: ItemTestRecordBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        fun bind(record: TestRecord) {
            binding.tvTestType.text = when (record.testType) {
                TestType.PING -> "Ping"
                TestType.TRACEROUTE -> "Traceroute"
            }
            binding.tvTimestamp.text = dateFormat.format(Date(record.timestamp))
            binding.tvTarget.text = "Target: ${record.target}"
            binding.tvSummary.text = record.summary
        }
    }
}
