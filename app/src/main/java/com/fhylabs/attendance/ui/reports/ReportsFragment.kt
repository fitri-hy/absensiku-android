package com.fhylabs.attendance.ui.reports

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.R
import com.fhylabs.attendance.adapter.AttendanceAdapter
import com.fhylabs.attendance.data.AttendanceWithStudent
import com.fhylabs.attendance.databinding.FragmentReportsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.*

class ReportsFragment : Fragment() {
    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportsViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = requireActivity().application as AttendanceApp; return ReportsViewModel(
                    app.attendanceRepository,
                    app.studentRepository,
                    app.settingsManager
                ) as T
            }
        }
    }
    private lateinit var adapter: AttendanceAdapter
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        state: Bundle?
    ): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false); return binding.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(
            view,
            state
        ); setupToolbar(); setupTabs(); setupFilters(); setupRecyclerView(); setupDatePickers(); observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_reports); binding.toolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.action_share -> {
                    shareReport(); true
                }; R.id.action_reset -> {
                resetFilters(); true
            }; else -> false
            }
        }
    }

    private fun resetFilters() {
        viewModel.clearFilters(); binding.etSearch.setText(""); binding.spinnerClass.setText(
            "Semua Kelas",
            false
        ); binding.spinnerStatus.setText("Semua Status", false); Toast.makeText(
            requireContext(),
            "Filter telah direset",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun setupTabs() {
        if (binding.tabLayout.tabCount == 0) {
            binding.tabLayout.addTab(
                binding.tabLayout.newTab().setText("Harian")
            ); binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Rentang"))
        }; binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) =
                viewModel.setSelectedTab(tab?.position ?: 0);

            override fun onTabUnselected(tab: TabLayout.Tab?) {};
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupFilters() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {};
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) =
                viewModel.setSearchQuery(s?.toString().orEmpty());

            override fun afterTextChanged(s: Editable?) {}
        }); binding.spinnerClass.setOnItemClickListener { p, _, i, _ ->
            viewModel.setSelectedClass(
                p.getItemAtPosition(
                    i
                ) as String
            )
        }; binding.spinnerStatus.setOnItemClickListener { p, _, i, _ ->
            viewModel.setStatusFilter(
                p.getItemAtPosition(
                    i
                ) as String
            )
        }; binding.fabShare.setOnClickListener { shareReport() }
    }

    private fun shareReport() {
        val list = viewModel.attendanceWithStudentList.value; if (list.isEmpty()) {
            Toast.makeText(requireContext(), "Tidak ada data untuk dibagikan", Toast.LENGTH_SHORT)
                .show(); return
        }; startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, viewModel.generateShareText(list))
        }, "Bagikan Laporan via"))
    }

    private fun setupRecyclerView() {
        adapter = AttendanceAdapter(::showAttendanceDetail); binding.rvAttendance.layoutManager =
            LinearLayoutManager(requireContext()); binding.rvAttendance.adapter = adapter
    }

    private fun showAttendanceDetail(item: AttendanceWithStudent) {
        MaterialAlertDialogBuilder(requireContext()).setTitle("Detail Kehadiran")
            .setMessage("Nama: ${item.student?.name}\nNIS: ${item.student?.nis}\nJurusan: ${item.student?.major}\nKelas: ${item.student?.className}\n\nTanggal: ${item.attendance.attendanceDate}\nWaktu: ${item.attendance.timeIn ?: "-"}\nStatus: ${item.attendance.getStatusLabel()}\nTipe: ${item.attendance.type}\nCatatan: ${item.attendance.notes ?: "-"}")
            .setPositiveButton("Tutup", null).show()
    }

    private fun setupDatePickers() {
        binding.etDateFrom.setOnClickListener { showDatePicker(true) }; binding.etDateTo.setOnClickListener {
            showDatePicker(
                false
            )
        }
    }

    private fun showDatePicker(from: Boolean) {
        val c = Calendar.getInstance(); DatePickerDialog(
            requireContext(),
            { _, y, m, d ->
                c.set(
                    y,
                    m,
                    d
                ); if (from) viewModel.setDateFrom(dateFormat.format(c.time)) else viewModel.setDateTo(
                dateFormat.format(c.time)
            )
            },
            c[Calendar.YEAR],
            c[Calendar.MONTH],
            c[Calendar.DAY_OF_MONTH]
        ).show()
    }

    private fun observeViewModel() {
        lifecycleScope.launchWhenStarted {
            viewModel.dateFrom.collectLatest {
                binding.etDateFrom.setText(
                    it
                )
            }
        }; lifecycleScope.launchWhenStarted {
            viewModel.dateTo.collectLatest {
                binding.etDateTo.setText(
                    it
                )
            }
        }; lifecycleScope.launchWhenStarted {
            viewModel.availableClasses.collectLatest {
                binding.spinnerClass.setAdapter(
                    ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, it)
                )
            }
        }; binding.spinnerStatus.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                viewModel.availableStatuses
            )
        ); lifecycleScope.launchWhenStarted {
            viewModel.attendanceWithStudentList.collectLatest {
                adapter.submitList(
                    it
                ); binding.tvEmpty.visibility =
                if (it.isEmpty()) View.VISIBLE else View.GONE; updateSummary(it)
            }
        }
    }

    private fun updateSummary(list: List<AttendanceWithStudent>) {
        val s = viewModel.getSummary(list); binding.sumHadir.text =
            "${s["present"] ?: 0}"; binding.sumTerlambat.text =
            "${s["late"] ?: 0}"; binding.sumSakit.text = "${s["sick"] ?: 0}"; binding.sumIzin.text =
            "${s["authorized"] ?: 0}"; binding.sumAlpa.text = "${s["absent"] ?: 0}";
        val present = (s["present"] ?: 0) + (s["late"] ?: 0);
        val majors =
            list.mapNotNull { it.student?.major }.filter { it.isNotBlank() }.distinct().size;
        val classes = list.mapNotNull { it.student?.className }.filter { it.isNotBlank() }
            .distinct().size; binding.tvPercentage.text =
            if (list.isEmpty()) "Tidak ada data" else "Kehadiran ${present * 100 / list.size}%  •  ${list.size} catatan  •  $majors jurusan  •  $classes kelas"
    }

    override fun onDestroyView() {
        super.onDestroyView(); _binding = null
    }
}
