package com.fhylabs.attendance.ui.students

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.data.StudentRepository
import com.fhylabs.attendance.util.ImageUtil
import com.fhylabs.attendance.util.QrUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class StudentFormViewModel(private val repository: StudentRepository) : ViewModel() {

    private val _student = MutableStateFlow<Student?>(null)
    val student: StateFlow<Student?> = _student

    private val _saveStatus = MutableStateFlow<Boolean?>(null)
    val saveStatus: StateFlow<Boolean?> = _saveStatus

    fun loadStudent(id: String?) {
        if (id == null) {
            _student.value = Student()
            return
        }
        viewModelScope.launch {
            _student.value = repository.getById(id)
        }
    }

    fun saveStudent(
        nis: String,
        name: String,
        gender: String,
        className: String,
        major: String,
        birthPlace: String,
        birthDate: String,
        address: String,
        contact: String,
        parentName: String,
        status: String,
        photo: Bitmap?
    ) {
        viewModelScope.launch {
            val current = _student.value ?: Student()
            
            // Auto generate QR code based on NIS if it's new or NIS changed
            val qrCode = if (current.qrCode.isEmpty() || current.nis != nis) {
                nis // In this simple implementation, NIS is the QR content
            } else {
                current.qrCode
            }

            val photoData = photo?.let { ImageUtil.bitmapToByteArray(it) } ?: current.photoData

            val updatedStudent = current.copy(
                nis = nis,
                name = name,
                gender = gender,
                className = className,
                major = major,
                birthPlace = birthPlace,
                birthDate = birthDate,
                address = address,
                contact = contact,
                parentName = parentName,
                status = status,
                photoData = photoData,
                qrCode = qrCode,
                updatedAt = System.currentTimeMillis()
            )

            if (repository.getById(updatedStudent.id) == null) {
                repository.insert(updatedStudent)
            } else {
                repository.update(updatedStudent)
            }
            _saveStatus.value = true
        }
    }
}
