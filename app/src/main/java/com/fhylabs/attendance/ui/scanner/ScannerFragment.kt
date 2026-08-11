package com.fhylabs.attendance.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.FrameLayout
import android.widget.Toast

import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope

import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.R
import com.fhylabs.attendance.data.Attendance
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.databinding.FragmentScannerBinding
import com.fhylabs.attendance.util.ImageUtil
import com.fhylabs.attendance.util.TtsManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.view.WindowManager

class ScannerFragment : Fragment(), TtsManager.TtsCallback {

    private var _binding: FragmentScannerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScannerViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = requireActivity().application as AttendanceApp

                return ScannerViewModel(
                    app.studentRepository,
                    app.attendanceRepository,
                    app.settingsManager
                ) as T
            }
        }
    }

    private lateinit var executor: ExecutorService
    private lateinit var cameraButton: MaterialButton

    private var provider: ProcessCameraProvider? = null
    private var lens = CameraSelector.LENS_FACING_BACK
    private var scanning = false
    private var result: ScannerViewModel.ScanResult? = null

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Izin kamera diperlukan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScannerBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        executor = Executors.newSingleThreadExecutor()

        setup()
        observe()

        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }

        val app = requireActivity().application as AttendanceApp
        app.ttsManager.setCallback(this)
    }

    private fun setup() {
        setupCameraButton()

        binding.standbyOverlay.setOnClickListener {
            resumeScanning()
        }

        binding.fabToggleMode.setOnClickListener {
            viewModel.toggleAttendanceType()
        }

        binding.btnManualInput.setOnClickListener {
            showManualInput()
        }

        binding.btnSetPresent.setOnClickListener {
            updateStatus("present")
        }

        binding.btnSetSick.setOnClickListener {
            updateStatus("sick")
        }

        binding.btnSetAuthorized.setOnClickListener {
            updateStatus("authorized")
        }

        binding.btnSetAbsent.setOnClickListener {
            updateStatus("absent")
        }

        binding.btnEditDuplicate.setOnClickListener {
            val duplicate = result as? ScannerViewModel.ScanResult.Duplicate

            duplicate?.let {
                showStatusDialog(
                    it.student,
                    it.attendance
                )
            }
        }
    }

    private fun setupCameraButton() {
        cameraButton = MaterialButton(
            requireContext(),
            null,
            com.google.android.material.R.attr.materialButtonStyle
        ).apply {
            text = null

            setIconResource(R.drawable.outline_camera_alt_24)
            setIconTintResource(R.color.primary)

            // Icon
            iconSize = 24.dp

            // Background putih
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.white
                    )
                )

            // Bulat
            cornerRadius = 28.dp

            // Tanpa border
            strokeWidth = 0

            // Padding
            setPadding(
                12.dp,
                12.dp,
                12.dp,
                12.dp
            )

            // Ukuran tombol
            minWidth = 48.dp
            minHeight = 48.dp

            insetTop = 0
            insetBottom = 0

            contentDescription = "Ganti kamera"

            setOnClickListener {
                switchCamera()
            }
        }

        val parent = binding.previewView.parent as FrameLayout

        parent.addView(
            cameraButton,
            FrameLayout.LayoutParams(
                48.dp,
                48.dp
            ).apply {
                gravity = Gravity.TOP or Gravity.END

                setMargins(
                    12.dp,
                    12.dp,
                    12.dp,
                    0
                )
            }
        )
    }

    private fun switchCamera() {
        val cameraProvider = provider ?: return

        val targetLens =
            if (lens == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }

        val selector = CameraSelector.Builder()
            .requireLensFacing(targetLens)
            .build()

        if (!cameraProvider.hasCamera(selector)) {
            Toast.makeText(
                requireContext(),
                "Kamera tidak tersedia",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        lens = targetLens

        bindCamera()
    }

    private fun updateStatus(status: String) {
        val attendanceId = when (val currentResult = result) {
            is ScannerViewModel.ScanResult.Success ->
                currentResult.attendance.id

            is ScannerViewModel.ScanResult.Duplicate ->
                currentResult.attendance.id

            else -> null
        }

        attendanceId?.let {
            viewModel.updateAttendanceStatus(
                it,
                status
            )

            Toast.makeText(
                requireContext(),
                "Status diperbarui",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showStatusDialog(
        student: Student,
        attendance: Attendance
    ) {
        val labels = arrayOf(
            "Hadir",
            "Sakit",
            "Izin",
            "Alpa"
        )

        val statuses = arrayOf(
            "present",
            "sick",
            "authorized",
            "absent"
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Ubah Status: ${student.name}")
            .setItems(labels) { _, index ->
                viewModel.updateAttendanceStatus(
                    attendance.id,
                    statuses[index]
                )
            }
            .show()
    }

    private fun showManualInput() {
        val input = AutoCompleteTextView(requireContext()).apply {
            hint = "Ketik Nama atau NIS"
        }

        val container = FrameLayout(requireContext()).apply {
            addView(
                input,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(
                        24.dp,
                        8.dp,
                        24.dp,
                        0
                    )
                }
            )
        }

        lifecycleScope.launch {
            val students = viewModel
                .searchStudents("")
                .first()

            input.setAdapter(
                ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    students.map {
                        "${it.nis} - ${it.name}"
                    }
                )
            )

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Input Manual")
                .setView(container)
                .setPositiveButton("Pilih") { _, _ ->

                    val selectedStudent = students.find {
                        "${it.nis} - ${it.name}" ==
                                input.text.toString()
                    }

                    selectedStudent?.let { student ->

                        val labels = arrayOf(
                            "Hadir",
                            "Sakit",
                            "Izin",
                            "Alpa"
                        )

                        val statuses = arrayOf(
                            "present",
                            "sick",
                            "authorized",
                            "absent"
                        )

                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle(
                                "Set Status: ${student.name}"
                            )
                            .setItems(labels) { _, index ->
                                viewModel.markManualAttendance(
                                    student,
                                    statuses[index]
                                )
                            }
                            .show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun observe() {
        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.scanResult.collectLatest {
                result = it
                showResult(it)
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.attendanceType.collectLatest {
                binding.chipSessionStatus.text =
                    if (it == "ENTRY") {
                        "MASUK"
                    } else {
                        "PULANG"
                    }
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.todayStats.collectLatest {
                binding.tvStatHadir.text =
                    "${it["hadir"] ?: 0}"

                binding.tvStatIzin.text =
                    "${it["izin"] ?: 0}"

                binding.tvStatAlpa.text =
                    "${it["alpa"] ?: 0}"
            }
        }
    }

    private fun showResult(
        scanResult: ScannerViewModel.ScanResult
    ) {
        binding.infoEmpty.visibility = View.GONE
        binding.cardStudentInfo.visibility = View.GONE
        binding.cardDuplicate.visibility = View.GONE
        binding.cardError.visibility = View.GONE

        val app =
            requireActivity().application as AttendanceApp

        when (scanResult) {

            is ScannerViewModel.ScanResult.Success -> {
                binding.cardStudentInfo.visibility =
                    View.VISIBLE

                showStudent(
                    scanResult.student,
                    scanResult.attendance
                )

                app.ttsManager.speak(
                    app.settingsManager
                        .getTemplateSuccess()
                        .replace(
                            "{nama}",
                            scanResult.student.name
                        )
                        .replace(
                            "{tipe}",
                            if (
                                scanResult.attendance.type ==
                                "ENTRY"
                            ) {
                                "masuk"
                            } else {
                                "pulang"
                            }
                        )
                )
            }

            is ScannerViewModel.ScanResult.Duplicate -> {
                binding.cardDuplicate.visibility =
                    View.VISIBLE

                binding.tvDupName.text =
                    scanResult.student.name

                binding.tvDupTime.text =
                    "Terdeteksi absensi pada: " +
                            "${scanResult.attendance.timeIn} " +
                            "(${scanResult.attendance.getStatusLabel()})"
            }

            is ScannerViewModel.ScanResult.Error -> {
                binding.cardError.visibility = View.VISIBLE

                binding.tvErrorMessage.text =
                    scanResult.message

                app.ttsManager.speak(
                    scanResult.message
                )
            }

            is ScannerViewModel.ScanResult.Idle -> {
                binding.infoEmpty.visibility =
                    View.VISIBLE

                resumeScanning()
            }

            is ScannerViewModel.ScanResult.Processing -> {
                scanning = false
            }
        }
    }

    private fun showStudent(
        student: Student,
        attendance: Attendance
    ) {
        binding.tvInfoName.text = student.name
        binding.tvInfoNis.text = "NIS: ${student.nis}"
        binding.tvInfoClass.text = student.className
        binding.tvInfoTime.text = attendance.timeIn
        binding.tvStatusBadge.text =
            attendance.getStatusLabel()

        student.photoData
            ?.let(ImageUtil::byteArrayToBitmap)
            ?.let(binding.ivInfoPhoto::setImageBitmap)
            ?: binding.ivInfoPhoto.setImageResource(
                R.drawable.placeholder_avatar
            )
    }

    override fun onSpeechFinished() {
        activity?.runOnUiThread {
            resumeScanning()
        }
    }

    override fun onSpeechError(error: String) {
        activity?.runOnUiThread {
            resumeScanning()
        }
    }

    private fun resumeScanning() {
        scanning = true

        binding.standbyOverlay.visibility =
            View.GONE

        binding.tvScanningHint.visibility =
            View.VISIBLE
    }

    private fun startCamera() {
        val future =
            ProcessCameraProvider.getInstance(
                requireContext()
            )

        future.addListener(
            {
                provider = future.get()
                lens = CameraSelector.LENS_FACING_BACK
                bindCamera()
            },
            ContextCompat.getMainExecutor(
                requireContext()
            )
        )
    }

    private fun bindCamera() {
        val cameraProvider = provider ?: return

        val selector = CameraSelector.Builder()
            .requireLensFacing(lens)
            .build()

        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(
                    binding.previewView.surfaceProvider
                )
            }

        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(
                ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
            )
            .build()
            .also { imageAnalysis ->

                imageAnalysis.setAnalyzer(
                    executor,
                    QrAnalyzer { value ->

                        if (scanning) {
                            scanning = false

                            activity?.runOnUiThread {
                                binding.tvScanningHint.visibility =
                                    View.GONE

                                viewModel.processQrCode(
                                    value
                                )
                            }
                        }
                    }
                )
            }

        try {
            cameraProvider.unbindAll()

            cameraProvider.bindToLifecycle(
                viewLifecycleOwner,
                selector,
                preview,
                analysis
            )

        } catch (_: Exception) {
            Toast.makeText(
                requireContext(),
                "Kamera gagal dibuka",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun onPause() {
        super.onPause()

        val app =
            requireActivity().application as AttendanceApp

        app.ttsManager.stop()
    }

    override fun onDestroyView() {
        requireActivity().window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        provider?.unbindAll()
        executor.shutdown()

        val app =
            requireActivity().application as AttendanceApp

        app.ttsManager.setCallback(null)

        _binding = null

        super.onDestroyView()
    }

    private class QrAnalyzer(
        private val found: (String) -> Unit
    ) : ImageAnalysis.Analyzer {

        private val reader =
            MultiFormatReader().apply {
                setHints(
                    mapOf(
                        DecodeHintType.POSSIBLE_FORMATS to
                                listOf(BarcodeFormat.QR_CODE)
                    )
                )
            }

        override fun analyze(image: ImageProxy) {
            try {
                val buffer =
                    image.planes[0].buffer

                val data =
                    ByteArray(buffer.remaining())

                buffer.get(data)

                val source =
                    PlanarYUVLuminanceSource(
                        data,
                        image.width,
                        image.height,
                        0,
                        0,
                        image.width,
                        image.height,
                        false
                    )

                val result = reader.decode(
                    BinaryBitmap(
                        HybridBinarizer(source)
                    )
                )

                found(result.text)

            } catch (_: Exception) {
                // QR tidak ditemukan
            } finally {
                image.close()
            }
        }
    }
}