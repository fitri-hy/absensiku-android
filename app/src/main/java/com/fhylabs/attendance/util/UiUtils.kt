package com.fhylabs.attendance.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat

object UiUtils {
    fun showToast(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, duration).show()
        }
    }

    fun showToastLong(context: Context, message: String) {
        showToast(context, message, Toast.LENGTH_LONG)
    }

    fun getColor(context: Context, @ColorRes color: Int): Int {
        return ContextCompat.getColor(context, color)
    }

    fun getCurrentDate(): String {
        val now = java.util.Date()
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        return sdf.format(now)
    }

    fun getCurrentTime(): String {
        val now = java.util.Date()
        val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        return sdf.format(now)
    }

    fun getCurrentDateTime(): String {
        val now = java.util.Date()
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        return sdf.format(now)
    }

    fun formatTimeForDisplay(timeStr: String): String {
        return try {
            val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            val sdfOut = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            sdfOut.format(sdf.parse(timeStr))
        } catch (e: Exception) {
            timeStr
        }
    }

    fun formatDateForDisplay(dateStr: String): String {
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val sdfOut = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
            sdfOut.format(sdf.parse(dateStr))
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatDateTimeForDisplay(dateTimeStr: String): String {
        return try {
            val sdf =
                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            val sdfOut =
                java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
            sdfOut.format(sdf.parse(dateTimeStr))
        } catch (e: Exception) {
            dateTimeStr
        }
    }

    fun formatFullDateTimeForDisplay(timeStr: String): String {
        return try {
            val sdf =
                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            val sdfOut =
                java.text.SimpleDateFormat("EEEE, dd MMM yyyy HH:mm", java.util.Locale.getDefault())
            sdfOut.format(sdf.parse(timeStr))
        } catch (e: Exception) {
            timeStr
        }
    }
}
