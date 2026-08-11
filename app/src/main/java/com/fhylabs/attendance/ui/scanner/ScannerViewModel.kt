package com.fhylabs.attendance.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.Attendance
import com.fhylabs.attendance.data.AttendanceRepository
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.data.StudentRepository
import com.fhylabs.attendance.util.SettingsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScannerViewModel(
    private val studentRepository: StudentRepository,
    private val attendanceRepository: AttendanceRepository,
    private val settingsManager: SettingsManager
) : ViewModel() {

    private val _scanResult = MutableStateFlow<ScanResult>(ScanResult.Idle)
    val scanResult: StateFlow<ScanResult> = _scanResult

    private val _attendanceType = MutableStateFlow("ENTRY")
    val attendanceType: StateFlow<String> = _attendanceType

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val monthDayFormat = SimpleDateFormat("MM-dd", Locale.getDefault())

    private var autoResetJob: Job? = null

    init {
        // Smart Session Detection: Auto switch to EXIT if current time is >= exitTime
        val now = timeFormat.format(Date())
        if (now >= settingsManager.getExitTime()) {
            _attendanceType.value = "EXIT"
        }
    }

    // Real-time Dashboard Stats for Today
    val todayStats = _attendanceType.flatMapLatest { type ->
        val today = dateFormat.format(Date())
        attendanceRepository.getWithStudentByDate(today).map { list ->
            val typeList = list.filter { it.attendance.type == type }
            mapOf(
                "hadir" to typeList.count { it.attendance.status == "present" || it.attendance.status == "late" },
                "izin" to typeList.count { it.attendance.status == "authorized" || it.attendance.status == "sick" },
                "alpa" to typeList.count { it.attendance.status == "absent" }
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        mapOf("hadir" to 0, "izin" to 0, "alpa" to 0)
    )

    fun toggleAttendanceType() {
        _attendanceType.value = if (_attendanceType.value == "ENTRY") "EXIT" else "ENTRY"
        resetState()
    }

    fun processQrCode(qrData: String) {
        autoResetJob?.cancel()
        viewModelScope.launch {
            _scanResult.value = ScanResult.Processing

            val student = studentRepository.getByNis(qrData)
            if (student == null) {
                _scanResult.value = ScanResult.Error("Siswa tidak ditemukan: $qrData")
                startAutoResetTimer()
                return@launch
            }

            if (!student.isActive()) {
                _scanResult.value = ScanResult.Error("Siswa tidak aktif: ${student.name}")
                startAutoResetTimer()
                return@launch
            }

            val today = dateFormat.format(Date())
            val now = timeFormat.format(Date())
            val currentType = _attendanceType.value

            val isEnabled =
                if (currentType == "ENTRY") {
                    settingsManager.isEntryEnabled()
                } else {
                    settingsManager.isExitEnabled()
                }

            if (!isEnabled) {
                _scanResult.value =
                    ScanResult.Error(
                        "Absensi ${
                            if (currentType == "ENTRY") "Masuk" else "Pulang"
                        } dinonaktifkan"
                    )

                startAutoResetTimer()
                return@launch
            }

            if (currentType == "ENTRY") {
                // =========================
                // SCANNER MASUK
                // =========================

                val existingEntry =
                    attendanceRepository.getAttendance(
                        student.id,
                        today,
                        "ENTRY"
                    )

                if (existingEntry != null) {
                    _scanResult.value = ScanResult.Error(
                        "${student.name} sudah absen masuk hari ini"
                    )
                    startAutoResetTimer()
                    return@launch
                }

                val existingExit =
                    attendanceRepository.getAttendance(
                        student.id,
                        today,
                        "EXIT"
                    )

                if (existingExit != null) {
                    _scanResult.value = ScanResult.Error(
                        "${student.name} sudah memiliki absensi hari ini"
                    )
                    startAutoResetTimer()
                    return@launch
                }

            } else {
                // =========================
                // SCANNER PULANG
                // =========================

                val existingEntry =
                    attendanceRepository.getAttendance(
                        student.id,
                        today,
                        "ENTRY"
                    )

                if (existingEntry == null) {
                    _scanResult.value = ScanResult.Error(
                        "${student.name} belum melakukan absen masuk hari ini"
                    )
                    startAutoResetTimer()
                    return@launch
                }

                val existingExit =
                    attendanceRepository.getAttendance(
                        student.id,
                        today,
                        "EXIT"
                    )

                if (existingExit != null) {
                    _scanResult.value = ScanResult.Error(
                        "${student.name} sudah melakukan absen pulang hari ini"
                    )
                    startAutoResetTimer()
                    return@launch
                }
            }

            var status = "present"

            if (currentType == "ENTRY") {
                val entryTime = settingsManager.getEntryTime()
                val threshold = settingsManager.getLateThreshold()

                try {
                    val sessionDate = timeFormat.parse(entryTime)
                    val nowDate = timeFormat.parse(now)

                    val diff =
                        (nowDate.time - sessionDate.time) / (60 * 1000)

                    if (diff > threshold) {
                        status = "late"
                    }
                } catch (e: Exception) {
                    // Abaikan jika format waktu tidak valid
                }
            }

            // Birthday Surprise Check
            val isBirthday = try {
                val bDate =
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(student.birthDate)
                monthDayFormat.format(bDate) == monthDayFormat.format(Date())
            } catch (e: Exception) {
                false
            }

            saveAttendance(student, today, now, status, currentType, isBirthday)
        }
    }

    fun markManualAttendance(student: Student, status: String) {
        autoResetJob?.cancel()
        viewModelScope.launch {
            val today = dateFormat.format(Date())
            val now = timeFormat.format(Date())
            saveAttendance(student, today, now, status, _attendanceType.value, false)
        }
    }

    fun updateAttendanceStatus(attendanceId: String, newStatus: String) {
        viewModelScope.launch {
            val existing = attendanceRepository.getById(attendanceId) ?: return@launch
            attendanceRepository.insert(existing.copy(status = newStatus))
        }
    }

    private suspend fun saveAttendance(
        student: Student,
        date: String,
        time: String,
        status: String,
        type: String,
        isBirthday: Boolean
    ) {
        val attendance = Attendance(
            studentId = student.id,
            attendanceDate = date,
            timeIn = time,
            status = status,
            type = type
        )
        try {
            attendanceRepository.insert(attendance)
            _scanResult.value = ScanResult.Success(student, attendance, isBirthday)
        } catch (e: Exception) {
            _scanResult.value = ScanResult.Error("Gagal menyimpan data")
        }
        startAutoResetTimer()
    }

    private fun startAutoResetTimer() {
        autoResetJob = viewModelScope.launch {
            delay(15000)
            resetState()
        }
    }

    fun resetState() {
        _scanResult.value = ScanResult.Idle
    }

    fun searchStudents(query: String) = studentRepository.searchStudents(query)

    sealed class ScanResult {
        object Idle : ScanResult()
        object Processing : ScanResult()
        data class Success(
            val student: Student,
            val attendance: Attendance,
            val isBirthday: Boolean = false
        ) : ScanResult()

        data class Duplicate(val student: Student, val attendance: Attendance) : ScanResult()
        data class Error(val message: String) : ScanResult()
    }
}
