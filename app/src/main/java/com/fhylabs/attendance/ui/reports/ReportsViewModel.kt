package com.fhylabs.attendance.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fhylabs.attendance.data.*
import com.fhylabs.attendance.util.SettingsManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val studentRepository: StudentRepository,
    private val settingsManager: SettingsManager
) : ViewModel() {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private val _dateFrom = MutableStateFlow(fmt.format(Date()));
    val dateFrom: StateFlow<String> = _dateFrom;
    private val _dateTo = MutableStateFlow(fmt.format(Date()));
    val dateTo: StateFlow<String> = _dateTo;
    private val _selectedTab = MutableStateFlow(0);
    val selectedTab: StateFlow<Int> = _selectedTab;
    private val _selectedClass = MutableStateFlow("Semua Kelas");
    val selectedClass: StateFlow<String> = _selectedClass;
    private val _statusFilter = MutableStateFlow("Semua Status");
    val statusFilter: StateFlow<String> = _statusFilter;
    private val _searchQuery = MutableStateFlow("");
    val searchQuery: StateFlow<String> = _searchQuery
    val availableClasses = studentRepository.getClassNames().map { listOf("Semua Kelas") + it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Semua Kelas"));
    val availableStatuses = listOf("Semua Status", "Hadir", "Terlambat", "Sakit", "Izin", "Alpa");
    private val raw = combine(_selectedTab, _dateFrom, _dateTo) { t, f, to ->
        Triple(
            t,
            f,
            to
        )
    }.flatMapLatest { (t, f, to) ->
        if (t == 0) attendanceRepository.getWithStudentByDate(f) else attendanceRepository.getWithStudentByDateRange(
            f,
            to
        )
    };
    val attendanceWithStudentList = raw.combine(_selectedClass) { l, c -> l to c }
        .combine(_searchQuery) { (l, c), q -> Triple(l, c, q) }
        .combine(_statusFilter) { (l, c, q), s ->
            val target = mapOf(
                "Hadir" to "present",
                "Terlambat" to "late",
                "Sakit" to "sick",
                "Izin" to "authorized",
                "Alpa" to "absent"
            )[s]; l.filter {
            (c == "Semua Kelas" || it.student?.className == c) && (q.isEmpty() || it.student?.name?.contains(
                q,
                true
            ) == true || it.student?.nis?.contains(
                q,
                true
            ) == true) && (s == "Semua Status" || it.attendance.status == target)
        }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setDateFrom(v: String) {
        _dateFrom.value = v
    };
    fun setDateTo(v: String) {
        _dateTo.value = v
    };
    fun setSelectedTab(v: Int) {
        _selectedTab.value = v
    };
    fun setSelectedClass(v: String) {
        _selectedClass.value = v
    };
    fun setStatusFilter(v: String) {
        _statusFilter.value = v
    };
    fun setSearchQuery(v: String) {
        _searchQuery.value = v
    };
    fun clearFilters() {
        _searchQuery.value = ""; _selectedClass.value = "Semua Kelas"; _statusFilter.value =
            "Semua Status";
        val d = fmt.format(Date()); _dateFrom.value = d; _dateTo.value = d
    };
    fun getSummary(l: List<AttendanceWithStudent>) =
        mapOf(
            "present" to l.count { it.attendance.status == "present" },
            "late" to l.count { it.attendance.status == "late" },
            "sick" to l.count { it.attendance.status == "sick" },
            "authorized" to l.count { it.attendance.status == "authorized" },
            "absent" to l.count { it.attendance.status == "absent" });

    fun generateCsvContent(l: List<AttendanceWithStudent>) = buildString {
        append("No,NIS,Nama,Kelas,Tanggal,Jam,Status,Tipe,Catatan\n"); l.forEachIndexed { i, x ->
        append("${i + 1},${x.student?.nis},${x.student?.name},${x.student?.className},${x.attendance.attendanceDate},${x.attendance.timeIn},${x.attendance.getStatusLabel()},${x.attendance.type},${x.attendance.notes}\n")
    }
    }

    fun generateShareText(l: List<AttendanceWithStudent>): String {
        val s = getSummary(l);
        val period =
            if (_selectedTab.value == 0) _dateFrom.value else "${_dateFrom.value} s/d ${_dateTo.value}";
        val rate = if (l.isEmpty()) 0 else ((s["present"] ?: 0) + (s["late"] ?: 0)) * 100 / l.size;
        val groups = l.groupBy {
            (it.student?.major?.ifBlank { "Tanpa Jurusan" }
                ?: "Tanpa Jurusan") to (it.student?.className?.ifBlank { "Tanpa Kelas" }
                ?: "Tanpa Kelas")
        }.entries.joinToString("\n") { (g, r) ->
            val x =
                getSummary(r); "• ${g.first} → ${g.second}: ${r.size} (H ${x["present"]}, T ${x["late"]}, S ${x["sick"]}, I ${x["authorized"]}, A ${x["absent"]})"
        };
        val details =
            l.mapIndexed { i, x -> "${i + 1}. ${x.student?.name ?: "-"} (${x.student?.nis ?: "-"})\n   ${x.student?.major ?: "-"} → ${x.student?.className ?: "-"} | ${x.attendance.attendanceDate} ${x.attendance.timeIn.ifBlank { "-" }} | ${x.attendance.getStatusLabel()} | ${if (x.attendance.type == "ENTRY") "Masuk" else "Pulang"}" }
                .joinToString("\n"); return """🏫 *${settingsManager.getSchoolName()}*
📝 *LAPORAN ABSENSI DETAIL*
📅 Periode: $period
🔎 Filter: ${_selectedClass.value} | ${_statusFilter.value}

*RINGKASAN*
👥 ${l.mapNotNull { it.student }.distinctBy { it.id }.size} siswa | 📋 ${l.size} catatan
✅ Hadir: ${s["present"]} | ⏰ Terlambat: ${s["late"]}
🏥 Sakit: ${s["sick"]} | ✉️ Izin: ${s["authorized"]} | ❌ Alpa: ${s["absent"]}
📊 Kehadiran: $rate%

*JURUSAN → KELAS*
${groups.ifBlank { "Tidak ada data" }}

*DETAIL*
${details.ifBlank { "Tidak ada data" }}

Dibuat: ${SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())}"""
    }
}
