package com.fhylabs.attendance.ui.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.Attendance
import com.fhylabs.attendance.data.AttendanceRepository
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.data.StudentRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StudentDetailViewModel(
    private val studentRepository: StudentRepository,
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val _student = MutableStateFlow<Student?>(null)
    val student: StateFlow<Student?> = _student

    private val _attendanceHistory = MutableStateFlow<List<Attendance>>(emptyList())
    val attendanceHistory: StateFlow<List<Attendance>> = _attendanceHistory

    fun loadStudent(id: String) {
        viewModelScope.launch {
            _student.value = studentRepository.getById(id)
            attendanceRepository.getByStudent(id).collect {
                _attendanceHistory.value = it
            }
        }
    }

    fun getAttendanceSummary(): Map<String, Int> {
        val history = _attendanceHistory.value
        return mapOf(
            "present" to history.count { it.status == "present" },
            "late" to history.count { it.status == "late" },
            "sick" to history.count { it.status == "sick" },
            "authorized" to history.count { it.status == "authorized" },
            "absent" to history.count { it.status == "absent" }
        )
    }
}
