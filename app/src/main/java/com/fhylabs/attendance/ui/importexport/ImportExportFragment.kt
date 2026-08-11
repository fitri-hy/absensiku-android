package com.fhylabs.attendance.ui.importexport

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.databinding.FragmentImportExportBinding
import kotlinx.coroutines.flow.collectLatest

class ImportExportFragment : Fragment() {

    private var _binding: FragmentImportExportBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ImportExportViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = requireActivity().application as AttendanceApp
                return ImportExportViewModel(app.studentRepository, app.attendanceRepository) as T
            }
        }
    }

    private val createJsonFileLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { handleExport(it) }
    }

    private val createCsvFileLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { viewModel.exportStudentsToCsv(requireContext(), it) }
    }

    private val openJsonFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importStudentsFromJson(requireContext(), it) }
    }

    private var exportType = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentImportExportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.btnExportStudents.setOnClickListener {
            exportType = "students"
            createJsonFileLauncher.launch("students_backup.json")
        }

        binding.btnExportAttendance.setOnClickListener {
            exportType = "attendance"
            createJsonFileLauncher.launch("attendance_backup.json")
        }

        binding.btnExportCsv.setOnClickListener {
            createCsvFileLauncher.launch("students.csv")
        }

        binding.btnImportStudents.setOnClickListener {
            openJsonFileLauncher.launch(arrayOf("application/json"))
        }
        
        binding.btnRestoreBackup.setOnClickListener {
            binding.btnImportStudents.performClick()
        }
    }

    private fun handleExport(uri: Uri) {
        when (exportType) {
            "students" -> viewModel.exportStudentsToJson(requireContext(), uri)
            "attendance" -> viewModel.exportAttendanceToJson(requireContext(), uri)
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launchWhenStarted {
            viewModel.status.collectLatest { status ->
                when (status) {
                    is ImportExportViewModel.ImportExportStatus.Loading -> {
                        // Could show a progress dialog
                    }
                    is ImportExportViewModel.ImportExportStatus.Success -> {
                        Toast.makeText(requireContext(), status.message, Toast.LENGTH_LONG).show()
                    }
                    is ImportExportViewModel.ImportExportStatus.Error -> {
                        Toast.makeText(requireContext(), status.message, Toast.LENGTH_LONG).show()
                    }
                    is ImportExportViewModel.ImportExportStatus.Idle -> {}
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
