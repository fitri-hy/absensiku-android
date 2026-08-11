package com.fhylabs.attendance.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(attendance: Attendance)
    @Update suspend fun update(attendance: Attendance)
    @Query("SELECT * FROM attendance WHERE id = :id") suspend fun getById(id: String): Attendance?
    @Query("SELECT * FROM attendance WHERE student_id = :studentId AND attendance_date = :date AND type = :type") suspend fun getAttendance(studentId: String, date: String, type: String): Attendance?
    @Query("SELECT student_id FROM attendance WHERE attendance_date = :date AND type = :type") suspend fun getPresentStudentIds(date: String, type: String): List<String>
    @Transaction @Query("SELECT * FROM attendance WHERE attendance_date = :date ORDER BY timestamp DESC") fun getWithStudentByDate(date: String): Flow<List<AttendanceWithStudent>>
    @Query("SELECT * FROM attendance WHERE attendance_date = :date ORDER BY timestamp DESC") fun getByDate(date: String): Flow<List<Attendance>>
    @Transaction @Query("SELECT * FROM attendance WHERE attendance_date BETWEEN :from AND :to ORDER BY timestamp DESC") fun getWithStudentByDateRange(from: String, to: String): Flow<List<AttendanceWithStudent>>
    @Query("SELECT * FROM attendance WHERE attendance_date BETWEEN :from AND :to ORDER BY timestamp DESC") fun getByDateRange(from: String, to: String): Flow<List<Attendance>>
    @Query("SELECT * FROM attendance WHERE student_id = :studentId ORDER BY timestamp DESC") fun getByStudent(studentId: String): Flow<List<Attendance>>
    @Query("DELETE FROM attendance") suspend fun deleteAll()
    @Query("DELETE FROM attendance WHERE attendance_date BETWEEN :from AND :to") suspend fun deleteByDateRange(from: String, to: String): Int
}
