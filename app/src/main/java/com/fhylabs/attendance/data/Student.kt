package com.fhylabs.attendance.data

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import java.util.UUID

@Parcelize
@Entity(tableName = "students", indices = [Index(value = ["nis"], unique = true)])
data class Student(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "nis")
    val nis: String = "",

    @ColumnInfo(name = "name")
    val name: String = "",

    @ColumnInfo(name = "gender")
    val gender: String = "",

    @ColumnInfo(name = "class_name")
    val className: String = "",

    @ColumnInfo(name = "major")
    val major: String = "",

    @ColumnInfo(name = "birth_place")
    val birthPlace: String = "",

    @ColumnInfo(name = "birth_date")
    val birthDate: String = "",

    @ColumnInfo(name = "address")
    val address: String = "",

    @ColumnInfo(name = "contact")
    val contact: String = "",

    @ColumnInfo(name = "parent_name")
    val parentName: String = "",

    @ColumnInfo(name = "status")
    val status: String = "active",

    @ColumnInfo(name = "photo_data")
    val photoData: ByteArray? = null,

    @ColumnInfo(name = "qr_code")
    val qrCode: String = "",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable {
    fun isActive(): Boolean = status == "active"
}
