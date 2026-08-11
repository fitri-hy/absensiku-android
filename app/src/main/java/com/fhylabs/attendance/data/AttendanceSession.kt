package com.fhylabs.attendance.data

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import java.util.UUID

@Parcelize
@Entity(tableName = "attendance_session")
data class AttendanceSession(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "date")
    val date: String = "",

    @ColumnInfo(name = "start_time")
    val startTime: String = "",

    @ColumnInfo(name = "end_time")
    val endTime: String? = null,

    @ColumnInfo(name = "active")
    val active: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable
