package com.fhylabs.attendance.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.fhylabs.attendance.data.Student
import com.fhylabs.attendance.databinding.ItemStudentBinding
import com.fhylabs.attendance.databinding.ItemStudentGroupHeaderBinding
import com.fhylabs.attendance.databinding.ViewStudentStatisticsBinding
import com.fhylabs.attendance.util.ImageUtil

class StudentAdapter(private val onStudentClick: (Student) -> Unit) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private sealed interface Row {
        data class Summary(val students: Int, val majors: Int, val classes: Int) : Row
        data class Header(val major: String, val className: String, val count: Int) : Row
        data class StudentRow(val student: Student) : Row
    }
    private var rows: List<Row> = emptyList()

    fun submitList(students: List<Student>?) {
        val source = students.orEmpty()
        val sorted = source.sortedWith(compareBy<Student>({ it.major.ifBlank { "Tanpa Jurusan" } }, { it.className.ifBlank { "Tanpa Kelas" } }, { it.name }))
        val summary = Row.Summary(source.size, source.map { it.major.ifBlank { "Tanpa Jurusan" } }.distinct().size,
            source.map { it.major to it.className }.distinct().size)
        rows = listOf(summary) + sorted.groupBy { (it.major.ifBlank { "Tanpa Jurusan" }) to (it.className.ifBlank { "Tanpa Kelas" }) }
            .flatMap { (group, members) -> listOf(Row.Header(group.first, group.second, members.size)) + members.map(Row::StudentRow) }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int) = when (rows[position]) { is Row.Summary -> 0; is Row.Header -> 1; else -> 2 }
    override fun getItemCount() = rows.size
    override fun onCreateViewHolder(parent: ViewGroup, type: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (type) {
            0 -> SummaryHolder(ViewStudentStatisticsBinding.inflate(inflater, parent, false))
            1 -> HeaderHolder(ItemStudentGroupHeaderBinding.inflate(inflater, parent, false))
            else -> StudentHolder(ItemStudentBinding.inflate(inflater, parent, false))
        }
    }
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Summary -> (holder as SummaryHolder).bind(row)
            is Row.Header -> (holder as HeaderHolder).bind(row)
            is Row.StudentRow -> (holder as StudentHolder).bind(row.student)
        }
    }
    private class SummaryHolder(private val b: ViewStudentStatisticsBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: Row.Summary) { b.tvTotalStudents.text = row.students.toString(); b.tvTotalMajors.text = row.majors.toString(); b.tvTotalClasses.text = row.classes.toString() }
    }
    private class HeaderHolder(private val b: ItemStudentGroupHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: Row.Header) { b.tvGroupTitle.text = "${row.major}  →  ${row.className}"; b.tvGroupCount.text = "${row.count} siswa di kelas ini" }
    }
    inner class StudentHolder(private val b: ItemStudentBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(student: Student) {
            b.tvStudentName.text = student.name; b.tvStudentNis.text = student.nis; b.tvStudentClass.text = student.className
            student.photoData?.let { b.ivStudentPhoto.setImageBitmap(ImageUtil.byteArrayToBitmap(it)) }
                ?: b.ivStudentPhoto.setImageResource(com.fhylabs.attendance.R.drawable.placeholder_avatar)
            b.root.setOnClickListener { onStudentClick(student) }
        }
    }
}
