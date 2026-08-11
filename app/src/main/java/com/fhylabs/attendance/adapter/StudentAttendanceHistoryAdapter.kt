package com.fhylabs.attendance.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fhylabs.attendance.R
import com.fhylabs.attendance.data.Attendance
import com.fhylabs.attendance.databinding.ItemStudentAttendanceHistoryBinding

class StudentAttendanceHistoryAdapter(private val click:(Attendance)->Unit):ListAdapter<Attendance,StudentAttendanceHistoryAdapter.Holder>(Diff){
 object Diff:DiffUtil.ItemCallback<Attendance>(){override fun areItemsTheSame(a:Attendance,b:Attendance)=a.id==b.id;override fun areContentsTheSame(a:Attendance,b:Attendance)=a==b}
 override fun onCreateViewHolder(p:ViewGroup,v:Int)=Holder(ItemStudentAttendanceHistoryBinding.inflate(LayoutInflater.from(p.context),p,false))
 override fun onBindViewHolder(h:Holder,p:Int)=h.bind(getItem(p))
 inner class Holder(private val b:ItemStudentAttendanceHistoryBinding):RecyclerView.ViewHolder(b.root){fun bind(a:Attendance){b.tvHistoryDate.text=a.attendanceDate;b.tvHistoryDetail.text="${if(a.type=="ENTRY")"Masuk" else "Pulang"} • ${a.timeIn.ifBlank{"-"}}${a.notes.takeIf{it.isNotBlank()}?.let{" • $it"}?:""}";b.chipHistoryStatus.text=a.getStatusLabel();val color=when(a.status){"present"->R.color.success;"late"->R.color.warning;"authorized"->R.color.primary;else->R.color.error};b.chipHistoryStatus.setTextColor(ContextCompat.getColor(b.root.context,color));b.chipHistoryStatus.chipBackgroundColor=ColorStateList.valueOf(ContextCompat.getColor(b.root.context,R.color.bg_muted));b.root.setOnClickListener{click(a)}}}
}
