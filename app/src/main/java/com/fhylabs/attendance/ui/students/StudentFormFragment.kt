package com.fhylabs.attendance.ui.students

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.R
import com.fhylabs.attendance.databinding.FragmentStudentFormBinding
import com.fhylabs.attendance.util.ImageUtil
import kotlinx.coroutines.flow.collectLatest

class StudentFormFragment : Fragment() {

    private var _binding: FragmentStudentFormBinding? = null
    private val binding get() = _binding!!

    private val args: StudentFormFragmentArgs by navArgs()
    private val viewModel: StudentFormViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = requireActivity().application as AttendanceApp
                return StudentFormViewModel(app.studentRepository) as T
            }
        }
    }

    private var selectedPhoto: Bitmap? = null

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            imageBitmap?.let {
                selectedPhoto = it
                binding.ivStudentPhoto.setImageBitmap(it)
            }
        }
    }

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val bitmap = MediaStore.Images.Media.getBitmap(requireActivity().contentResolver, it)
            selectedPhoto = bitmap
            binding.ivStudentPhoto.setImageBitmap(bitmap)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudentFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSpinners()
        setupListeners()
        observeViewModel()
        
        viewModel.loadStudent(args.studentId)
    }

    private fun setupSpinners() {
        val genders = arrayOf("Laki-laki", "Perempuan")
        binding.spinnerGender.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, genders)

        val statuses = arrayOf("active", "inactive", "graduated", "transfer")
        binding.spinnerStatus.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, statuses)
    }

    private fun setupListeners() {
        binding.btnTakePhoto.setOnClickListener {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            takePhotoLauncher.launch(intent)
        }

        binding.btnPickPhoto.setOnClickListener {
            pickPhotoLauncher.launch("image/*")
        }

        binding.fabSave.setOnClickListener {
            save()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.student.collectLatest { student ->
                student?.let { populateFields(it) }
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.saveStatus.collectLatest { success ->
                if (success == true) {
                    Toast.makeText(requireContext(), getString(R.string.msg_saved), Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
            }
        }
    }

    private fun populateFields(student: com.fhylabs.attendance.data.Student) {
        if (student.nis.isEmpty() && args.studentId == null) return
        
        binding.etNis.setText(student.nis)
        binding.etName.setText(student.name)
        binding.etClass.setText(student.className)
        binding.etMajor.setText(student.major)
        binding.etBirthPlace.setText(student.birthPlace)
        binding.etBirthDate.setText(student.birthDate)
        binding.etAddress.setText(student.address)
        binding.etContact.setText(student.contact)
        binding.etParent.setText(student.parentName)
        
        student.photoData?.let {
            binding.ivStudentPhoto.setImageBitmap(ImageUtil.byteArrayToBitmap(it))
        }

        val genders = arrayOf("Laki-laki", "Perempuan")
        binding.spinnerGender.setSelection(genders.indexOf(student.gender).coerceAtLeast(0))
        
        val statuses = arrayOf("active", "inactive", "graduated", "transfer")
        binding.spinnerStatus.setSelection(statuses.indexOf(student.status).coerceAtLeast(0))
    }

    private fun save() {
        val nis = binding.etNis.text.toString()
        val name = binding.etName.text.toString()
        
        if (nis.isBlank() || name.isBlank()) {
            Toast.makeText(requireContext(), "NIS dan Nama wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.saveStudent(
            nis = nis,
            name = name,
            gender = binding.spinnerGender.selectedItem.toString(),
            className = binding.etClass.text.toString(),
            major = binding.etMajor.text.toString(),
            birthPlace = binding.etBirthPlace.text.toString(),
            birthDate = binding.etBirthDate.text.toString(),
            address = binding.etAddress.text.toString(),
            contact = binding.etContact.text.toString(),
            parentName = binding.etParent.text.toString(),
            status = binding.spinnerStatus.selectedItem.toString(),
            photo = selectedPhoto
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
