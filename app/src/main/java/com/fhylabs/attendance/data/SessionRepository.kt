package com.fhylabs.attendance.data

class SessionRepository(private val dao: SessionDao) {
    suspend fun getActiveSession(): AttendanceSession? = dao.getActiveSession()
    suspend fun getSessionByDate(date: String): AttendanceSession? = dao.getSessionByDate(date)
    suspend fun insert(session: AttendanceSession) {
        dao.deactivateAll()
        dao.insert(session.copy(active = true))
    }
    suspend fun update(session: AttendanceSession) { dao.update(session) }
}
