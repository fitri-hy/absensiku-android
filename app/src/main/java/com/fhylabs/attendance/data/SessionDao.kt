package com.fhylabs.attendance.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: AttendanceSession)

    @Update
    suspend fun update(session: AttendanceSession)

    @Query("SELECT * FROM attendance_session WHERE active = 1 ORDER BY created_at DESC LIMIT 1")
    suspend fun getActiveSession(): AttendanceSession?

    @Query("SELECT * FROM attendance_session WHERE date = :date ORDER BY created_at DESC LIMIT 1")
    suspend fun getSessionByDate(date: String): AttendanceSession?

    @Query("UPDATE attendance_session SET active = 0")
    suspend fun deactivateAll()
}
