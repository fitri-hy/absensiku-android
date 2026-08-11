package com.fhylabs.attendance

import android.app.Application
import com.fhylabs.attendance.data.AppDatabase
import com.fhylabs.attendance.data.AttendanceRepository
import com.fhylabs.attendance.data.SessionRepository
import com.fhylabs.attendance.data.StudentRepository
import com.fhylabs.attendance.util.SettingsManager
import com.fhylabs.attendance.util.TtsManager

class AttendanceApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val studentRepository by lazy { StudentRepository(database.studentDao()) }
    val attendanceRepository by lazy { AttendanceRepository(database.attendanceDao()) }
    val sessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val settingsManager by lazy { SettingsManager(this) }
    val ttsManager by lazy { TtsManager(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // Initialize TTS
        ttsManager.init(settingsManager)
    }

    override fun onTerminate() {
        super.onTerminate()
        ttsManager.shutdown()
    }

    companion object {
        lateinit var instance: AttendanceApp
            private set
    }
}
