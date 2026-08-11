package com.fhylabs.attendance.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fhylabs.attendance.R
import com.fhylabs.attendance.data.AttendanceWithStudent
import com.fhylabs.attendance.databinding.ItemAttendanceBinding

class AttendanceAdapter(
    private val onItemClick: (AttendanceWithStudent) -> Unit
) : ListAdapter<AttendanceWithStudent, AttendanceAdapter.AttendanceViewHolder>(AttendanceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val binding = ItemAttendanceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AttendanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AttendanceViewHolder(private val binding: ItemAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AttendanceWithStudent) {
            val attendance = item.attendance
            val student = item.student

            binding.tvName.text = student?.name ?: "Siswa Tidak Dikenal"
            binding.tvNis.text = student?.nis ?: "-"
            binding.tvTime.text = attendance.timeIn
            binding.tvClass.text = student?.className ?: ""
            binding.chipStatus.text = attendance.getStatusLabel()
            
            val statusColor = when (attendance.status) {
                "present" -> R.color.success
                "late" -> R.color.warning
                "sick" -> R.color.error
                "authorized" -> R.color.info
                "absent" -> R.color.error
                else -> R.color.text_secondary
            }
            
            binding.chipStatus.setChipBackgroundColorResource(statusColor)
            binding.chipStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.white))

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    class AttendanceDiffCallback : DiffUtil.ItemCallback<AttendanceWithStudent>() {
        override fun areItemsTheSame(oldItem: AttendanceWithStudent, newItem: AttendanceWithStudent): Boolean {
            return oldItem.attendance.id == newItem.attendance.id
        }

        override fun areContentsTheSame(oldItem: AttendanceWithStudent, newItem: AttendanceWithStudent): Boolean {
            return oldItem == newItem
        }
    }
}
