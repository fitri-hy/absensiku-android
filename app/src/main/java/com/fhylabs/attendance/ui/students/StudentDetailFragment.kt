package com.fhylabs.attendance.ui.students

import android.os.Bundle
import android.view.*
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.R
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.databinding.FragmentStudentDetailBinding
import com.fhylabs.attendance.util.ImageUtil
import com.fhylabs.attendance.util.QrUtil
import kotlinx.coroutines.flow.collectLatest

class StudentDetailFragment : Fragment() {
    private var _binding: FragmentStudentDetailBinding? = null;
    private val binding get() = _binding!!;
    private val args: StudentDetailFragmentArgs by navArgs();
    private val viewModel: StudentDetailViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(c: Class<T>): T {
                val a =
                    requireActivity().application as AttendanceApp; return StudentDetailViewModel(
                    a.studentRepository,
                    a.attendanceRepository
                ) as T
            }
        }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentStudentDetailBinding.inflate(i, c, false); return binding.root
    };
    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(
            v,
            s
        ); binding.btnDownloadQr.setOnClickListener { download() }; binding.btnEditStudent.setOnClickListener {
            findNavController().navigate(
                StudentDetailFragmentDirections.actionStudentDetailToStudentForm(args.studentId)
            )
        }; viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.student.collectLatest {
                it?.let(
                    ::populate
                )
            }
        }; viewLifecycleOwner.lifecycleScope.launchWhenStarted { viewModel.attendanceHistory.collectLatest { summary() } }; viewModel.loadStudent(
            args.studentId
        )
    };
    override fun onResume() {
        super.onResume(); if (_binding != null) viewModel.loadStudent(args.studentId)
    }

    private fun download() {
        val s = viewModel.student.value ?: return;
        val a = requireActivity().application as AttendanceApp;
        val u = QrUtil.generateStudentCard(s, a.settingsManager.getSchoolName())?.let {
            QrUtil.saveBitmapToGallery(
                requireContext(),
                it,
                "Kartu_Siswa_${s.nis}"
            )
        }; Toast.makeText(
            requireContext(),
            if (u != null) "Kartu siswa disimpan ke Galeri" else "Gagal menyimpan kartu siswa",
            Toast.LENGTH_SHORT
        ).show()
    };
    private fun populate(s: Student) {
        binding.tvDetailName.text = s.name; binding.tvDetailNis.text =
            "NIS ${s.nis}"; binding.tvDetailClass.text =
            s.className.ifBlank { "-" }; binding.tvDetailMajor.text =
            s.major.ifBlank { "-" }; binding.tvDetailStatus.text =
            if (s.isActive()) "Aktif" else "Tidak aktif"; binding.tvDetailBirth.text =
            listOf(s.birthPlace, s.birthDate).filter { it.isNotBlank() }.joinToString(", ")
                .ifBlank { "-" }; binding.tvDetailAddress.text =
            s.address.ifBlank { "-" }; binding.tvDetailContact.text =
            s.contact.ifBlank { "-" }; binding.tvDetailParent.text =
            s.parentName.ifBlank { "-" }; s.photoData?.let(ImageUtil::byteArrayToBitmap)
            ?.let(binding.ivDetailPhoto::setImageBitmap); QrUtil.generateQr(s.nis)
            ?.let(binding.ivQrCode::setImageBitmap)
    }

    private fun summary() {
        val s = viewModel.getAttendanceSummary(); fun set(id: Int, key: String) {
            binding.root.findViewById<TextView>(id).text = "${s[key] ?: 0}"
        }; set(R.id.tv_count_hadir, "present"); set(
            R.id.tv_count_terlambat,
            "late"
        ); set(R.id.tv_count_sakit, "sick"); set(
            R.id.tv_count_izin,
            "authorized"
        ); set(R.id.tv_count_alpa, "absent")
    };
    override fun onDestroyView() {
        super.onDestroyView(); _binding = null
    }
}
