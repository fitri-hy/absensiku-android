package com.fhylabs.attendance.data

import kotlinx.coroutines.flow.Flow

class StudentRepository(private val dao: StudentDao) {
    fun getAllStudents(): Flow<List<Student>> = dao.getAllStudents()
    fun searchStudents(query: String): Flow<List<Student>> = dao.searchStudents(query)
    fun getClassNames(): Flow<List<String>> = dao.getClassNames()

    suspend fun insert(student: Student) { dao.insert(student) }
    suspend fun update(student: Student) { dao.update(student) }
    suspend fun delete(student: Student) { dao.delete(student) }
    suspend fun getById(id: String): Student? = dao.getStudentById(id)
    suspend fun getByNis(nis: String): Student? = dao.getStudentByNis(nis)
    suspend fun getCount(): Int = dao.getCount()
    suspend fun deleteAll() { dao.deleteAll() }
}
