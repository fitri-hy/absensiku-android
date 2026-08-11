package com.fhylabs.attendance.ui.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.data.StudentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudentsViewModel(private val repository: StudentRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    private val _selectedMajor = MutableStateFlow(ALL_MAJORS)
    private val _selectedClass = MutableStateFlow(ALL_CLASSES)

    private val searchedStudents = _searchQuery.flatMapLatest { query ->
        if (query.isBlank()) repository.getAllStudents() else repository.searchStudents(query.trim())
    }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val availableMajors = searchedStudents.map { students ->
        listOf(ALL_MAJORS) + students.map { it.major.ifBlank { NO_MAJOR } }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(ALL_MAJORS))

    val availableClasses = combine(searchedStudents, _selectedMajor) { students, major ->
        listOf(ALL_CLASSES) + students.asSequence()
            .filter { major == ALL_MAJORS || it.major.ifBlank { NO_MAJOR } == major }
            .map { it.className.ifBlank { NO_CLASS } }.distinct().sorted().toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(ALL_CLASSES))

    val students =
        combine(searchedStudents, _selectedMajor, _selectedClass) { list, major, className ->
            list.filter { student ->
                (major == ALL_MAJORS || student.major.ifBlank { NO_MAJOR } == major) &&
                        (className == ALL_CLASSES || student.className.ifBlank { NO_CLASS } == className)
            }
        }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setMajorFilter(major: String) {
        _selectedMajor.value = major; _selectedClass.value = ALL_CLASSES
    }

    fun setClassFilter(className: String) {
        _selectedClass.value = className
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch { repository.delete(student) }
    }

    companion object {
        const val ALL_MAJORS = "Semua Jurusan"
        const val ALL_CLASSES = "Semua Kelas"
        private const val NO_MAJOR = "Tanpa Jurusan"
        private const val NO_CLASS = "Tanpa Kelas"
    }
}
