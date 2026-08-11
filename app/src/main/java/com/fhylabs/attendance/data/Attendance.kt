package com.fhylabs.attendance.data

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import java.util.UUID

@Parcelize
@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["student_id", "attendance_date", "type"], unique = true)
    ]
)
data class Attendance(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "student_id")
    val studentId: String = "",

    @ColumnInfo(name = "attendance_date")
    val attendanceDate: String = "",

    @ColumnInfo(name = "time_in")
    val timeIn: String = "",

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "status")
    val status: String = "present", // present, late, sick, authorized, absent

    @ColumnInfo(name = "type")
    val type: String = "ENTRY", // ENTRY or EXIT

    @ColumnInfo(name = "notes")
    val notes: String = ""
) : Parcelable {
    fun getStatusLabel(): String = when (status) {
        "present" -> "Hadir"
        "late" -> "Terlambat"
        "sick" -> "Sakit"
        "authorized" -> "Izin"
        "absent" -> "Alpa"
        else -> status
    }
}
