package com.fhylabs.attendance.ui.importexport

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.Attendance
import com.fhylabs.attendance.data.AttendanceRepository
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.data.StudentRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter

class ImportExportViewModel(
    private val studentRepository: StudentRepository,
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val gson = Gson()

    private val _status = MutableStateFlow<ImportExportStatus>(ImportExportStatus.Idle)
    val status: StateFlow<ImportExportStatus> = _status

    fun exportStudentsToJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            _status.value = ImportExportStatus.Loading("Mengekspor data siswa...")
            try {
                val students = studentRepository.getAllStudents().first()
                val json = gson.toJson(students)
                writeToUri(context, uri, json)
                _status.value = ImportExportStatus.Success("Data siswa berhasil diekspor")
            } catch (e: Exception) {
                _status.value = ImportExportStatus.Error("Gagal mengekspor data: ${e.message}")
            }
        }
    }

    fun exportAttendanceToJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            _status.value = ImportExportStatus.Loading("Mengekspor data absensi...")
            try {
                val attendance = attendanceRepository.getByDateRange("1970-01-01", "2100-01-01").first()
                val json = gson.toJson(attendance)
                writeToUri(context, uri, json)
                _status.value = ImportExportStatus.Success("Data absensi berhasil diekspor")
            } catch (e: Exception) {
                _status.value = ImportExportStatus.Error("Gagal mengekspor data: ${e.message}")
            }
        }
    }

    fun importStudentsFromJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            _status.value = ImportExportStatus.Loading("Mengimpor data siswa...")
            try {
                val json = readFromUri(context, uri)
                val type = object : TypeToken<List<Student>>() {}.type
                val students: List<Student> = gson.fromJson(json, type)
                
                students.forEach { studentRepository.insert(it) }
                _status.value = ImportExportStatus.Success("${students.size} data siswa berhasil diimpor")
            } catch (e: Exception) {
                _status.value = ImportExportStatus.Error("Gagal mengimpor data: ${e.message}")
            }
        }
    }

    fun exportStudentsToCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            _status.value = ImportExportStatus.Loading("Mengekspor CSV...")
            try {
                val students = studentRepository.getAllStudents().first()
                val csv = StringBuilder("NIS,Nama,Kelas,Jurusan,Status\n")
                students.forEach {
                    csv.append("${it.nis},${it.name},${it.className},${it.major},${it.status}\n")
                }
                writeToUri(context, uri, csv.toString())
                _status.value = ImportExportStatus.Success("CSV berhasil diekspor")
            } catch (e: Exception) {
                _status.value = ImportExportStatus.Error("Gagal mengekspor CSV: ${e.message}")
            }
        }
    }

    private suspend fun writeToUri(context: Context, uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            OutputStreamWriter(outputStream).use { writer ->
                writer.write(content)
            }
        }
    }

    private suspend fun readFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader().use { it.readText() }
        } ?: throw Exception("Gagal membuka file")
    }

    sealed class ImportExportStatus {
        object Idle : ImportExportStatus()
        data class Loading(val message: String) : ImportExportStatus()
        data class Success(val message: String) : ImportExportStatus()
        data class Error(val message: String) : ImportExportStatus()
    }
}
