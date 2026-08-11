package com.fhylabs.attendance.ui.students

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.R
import com.fhylabs.attendance.adapter.StudentAdapter
import com.fhylabs.attendance.databinding.FragmentStudentsBinding
import kotlinx.coroutines.flow.collectLatest

class StudentsFragment : Fragment() {
    private var _binding: FragmentStudentsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StudentsViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                StudentsViewModel((requireActivity().application as AttendanceApp).studentRepository) as T
        }
    }
    private lateinit var adapter: StudentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentStudentsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        setupRecyclerView()
        setupSearch()
        setupFilters()
        binding.fabAddStudent.setOnClickListener {
            findNavController().navigate(R.id.action_students_to_studentForm)
        }
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = StudentAdapter {
            findNavController().navigate(StudentsFragmentDirections.actionStudentsToStudentDetail(it.id))
        }
        binding.rvStudents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStudents.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun setupFilters() {
        binding.dropdownMajor.setOnItemClickListener { parent, _, position, _ ->
            viewModel.setMajorFilter(parent.getItemAtPosition(position) as String)
            binding.dropdownClass.setText(StudentsViewModel.ALL_CLASSES, false)
        }
        binding.dropdownClass.setOnItemClickListener { parent, _, position, _ ->
            viewModel.setClassFilter(parent.getItemAtPosition(position) as String)
        }
    }

    private fun dropdownAdapter(items: List<String>) =
        ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, items)

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.availableMajors.collectLatest { binding.dropdownMajor.setAdapter(dropdownAdapter(it)) }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.availableClasses.collectLatest { binding.dropdownClass.setAdapter(dropdownAdapter(it)) }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.students.collectLatest {
                adapter.submitList(it)
                binding.layoutEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
