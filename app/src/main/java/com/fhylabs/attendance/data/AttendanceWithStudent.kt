package com.fhylabs.attendance.data

import androidx.room.Embedded
import androidx.room.Relation

data class AttendanceWithStudent(
    @Embedded val attendance: Attendance,
    @Relation(
        parentColumn = "student_id",
        entityColumn = "id"
    )
    val student: Student? = null
)
