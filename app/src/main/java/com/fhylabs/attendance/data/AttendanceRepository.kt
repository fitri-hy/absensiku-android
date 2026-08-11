package com.fhylabs.attendance.data

import kotlinx.coroutines.flow.Flow

class AttendanceRepository(private val dao: AttendanceDao) {
    fun getWithStudentByDate(date: String): Flow<List<AttendanceWithStudent>> = dao.getWithStudentByDate(date)
    fun getByDate(date: String): Flow<List<Attendance>> = dao.getByDate(date)
    fun getWithStudentByDateRange(from: String, to: String): Flow<List<AttendanceWithStudent>> = dao.getWithStudentByDateRange(from, to)
    fun getByDateRange(from: String, to: String): Flow<List<Attendance>> = dao.getByDateRange(from, to)
    fun getByStudent(studentId: String): Flow<List<Attendance>> = dao.getByStudent(studentId)
    suspend fun insert(attendance: Attendance) { dao.insert(attendance) }
    suspend fun update(attendance: Attendance) { dao.update(attendance) }
    suspend fun getById(id: String): Attendance? = dao.getById(id)
    suspend fun getAttendance(studentId: String, date: String, type: String): Attendance? = dao.getAttendance(studentId, date, type)
    suspend fun deleteAll() { dao.deleteAll() }
    suspend fun deleteByDateRange(from: String, to: String): Int = dao.deleteByDateRange(from, to)
    suspend fun syncAlpaForDate(date: String, students: List<Student>, type: String) {
        val presentIds = dao.getPresentStudentIds(date, type)
        students.filter { it.id !in presentIds && it.isActive() }.forEach { student ->
            dao.insert(Attendance(studentId=student.id, attendanceDate=date, timeIn="--:--", status="absent", type=type, timestamp=System.currentTimeMillis()))
        }
    }
}
