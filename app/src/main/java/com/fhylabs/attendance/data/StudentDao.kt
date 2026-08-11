package com.fhylabs.attendance.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: Student)

    @Update
    suspend fun update(student: Student)

    @Delete
    suspend fun delete(student: Student)

    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudents(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getStudentById(id: String): Student?

    @Query("SELECT * FROM students WHERE nis = :nis")
    suspend fun getStudentByNis(nis: String): Student?

    @Query("SELECT * FROM students WHERE name LIKE '%' || :query || '%' OR nis LIKE '%' || :query || '%'")
    fun searchStudents(query: String): Flow<List<Student>>

    @Query("SELECT DISTINCT class_name FROM students WHERE class_name != '' ORDER BY class_name ASC")
    fun getClassNames(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun getCount(): Int

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}
