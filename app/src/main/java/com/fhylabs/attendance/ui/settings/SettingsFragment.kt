package com.fhylabs.attendance.ui.settings

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.*
import android.widget.SeekBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.fhylabs.attendance.AttendanceApp
import com.fhylabs.attendance.databinding.DialogResetAttendanceBinding
import com.fhylabs.attendance.databinding.FragmentSettingsBinding
import com.fhylabs.attendance.databinding.ViewSchoolIdentitySettingsBinding
import com.fhylabs.attendance.util.SettingsManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null;
    private val binding get() = _binding!!;
    private lateinit var settings: SettingsManager;
    private lateinit var schoolBinding: ViewSchoolIdentitySettingsBinding
    private val storage = SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private val display = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(i, c, false); return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s); settings =
            (requireActivity().application as AttendanceApp).settingsManager; schoolBinding =
            ViewSchoolIdentitySettingsBinding.inflate(layoutInflater);
        val content = binding.btnResetAll.parent as ViewGroup; content.addView(
            schoolBinding.root,
            0
        ); setup(); load()
    }

    private fun setup() {
        binding.switchEntryEnable.setOnCheckedChangeListener { _, v -> settings.setEntryEnabled(v) }; binding.switchExitEnable.setOnCheckedChangeListener { _, v ->
            settings.setExitEnabled(
                v
            )
        }; binding.btnSetEntryTime.setOnClickListener {
            time(settings.getEntryTime()) {
                settings.setEntryTime(
                    it
                ); binding.btnSetEntryTime.text = it
            }
        }; binding.btnSetExitTime.setOnClickListener {
            time(settings.getExitTime()) {
                settings.setExitTime(
                    it
                ); binding.btnSetExitTime.text = it
            }
        }; binding.switchTtsEnable.setOnCheckedChangeListener { _, v -> settings.setTtsEnabled(v) }; binding.seekTtsSpeed.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    if (u) settings.setTtsSpeed(p / 10f)
                };
                override fun onStartTrackingTouch(s: SeekBar?) {};
                override fun onStopTrackingTouch(s: SeekBar?) {}
            }); binding.btnResetAll.text =
            "Reset Data Absensi & Laporan"; binding.btnResetAll.setOnClickListener { resetAttendance() };
        val parent = binding.btnResetAll.parent as ViewGroup; parent.addView(
            MaterialButton(
                requireContext(),
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "Reset Data Siswa"; setTextColor(
                resources.getColor(
                    com.fhylabs.attendance.R.color.error,
                    context.theme
                )
            ); setOnClickListener { resetStudents() }
            }, parent.indexOfChild(binding.btnResetAll) + 1, ViewGroup.LayoutParams(-1, -2)
        )
    }

    private fun resetAttendance() {
        val b = DialogResetAttendanceBinding.inflate(layoutInflater);
        var from: String? = null;
        var to: String? = null; fun enabled(v: Boolean) {
            b.layoutDateRange.isEnabled = v; b.layoutDateRange.alpha =
                if (v) 1f else .5f; b.btnDateFrom.isEnabled = v; b.btnDateTo.isEnabled = v
        }; b.checkAllTime.setOnCheckedChangeListener { _, v -> enabled(!v) }; b.btnDateFrom.setOnClickListener {
            date { x, l ->
                from = x; b.btnDateFrom.text = l
            }
        }; b.btnDateTo.setOnClickListener { date { x, l -> to = x; b.btnDateTo.text = l } };
        val d = MaterialAlertDialogBuilder(requireContext()).setTitle("Reset Absensi & Laporan")
            .setView(b.root).setNegativeButton("Batal", null).setPositiveButton("Hapus", null)
            .create(); d.setOnShowListener {
            d.getButton(-1).setOnClickListener {
                if (!b.checkAllTime.isChecked && (from == null || to == null || from!! > to!!)) {
                    Toast.makeText(
                        requireContext(),
                        "Pilih rentang tanggal yang valid",
                        Toast.LENGTH_SHORT
                    ).show(); return@setOnClickListener
                }; MaterialAlertDialogBuilder(requireContext()).setTitle("Konfirmasi")
                .setMessage("Data yang dipilih akan dihapus permanen.")
                .setNegativeButton("Batal", null).setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    val r =
                        (requireActivity().application as AttendanceApp).attendanceRepository; if (b.checkAllTime.isChecked) r.deleteAll() else r.deleteByDateRange(
                    from!!,
                    to!!
                ); Toast.makeText(
                    requireContext(),
                    "Data absensi dan laporan dihapus",
                    Toast.LENGTH_SHORT
                ).show()
                }; d.dismiss()
            }.show()
            }
        }; d.show()
    }

    private fun resetStudents() {
        MaterialAlertDialogBuilder(requireContext()).setTitle("Reset Data Siswa")
            .setMessage("Seluruh siswa dan riwayat terkait akan dihapus permanen.")
            .setNegativeButton("Batal", null).setPositiveButton("Hapus") { _, _ ->
            lifecycleScope.launch {
                (requireActivity().application as AttendanceApp).studentRepository.deleteAll(); Toast.makeText(
                requireContext(),
                "Seluruh data siswa dihapus",
                Toast.LENGTH_SHORT
            ).show()
            }
        }.show()
    }

    private fun date(r: (String, String) -> Unit) {
        val c = Calendar.getInstance(); DatePickerDialog(
            requireContext(),
            { _, y, m, d -> c.set(y, m, d); r(storage.format(c.time), display.format(c.time)) },
            c[1],
            c[2],
            c[5]
        ).show()
    }

    private fun time(v: String, r: (String) -> Unit) {
        val p = v.split(":"); TimePickerDialog(
            requireContext(),
            { _, h, m -> r(String.format(Locale.getDefault(), "%02d:%02d", h, m)) },
            p[0].toInt(),
            p[1].toInt(),
            true
        ).show()
    }

    private fun load() {
        schoolBinding.etSchoolName.setText(settings.getSchoolName()); binding.switchEntryEnable.isChecked =
            settings.isEntryEnabled(); binding.switchExitEnable.isChecked =
            settings.isExitEnabled(); binding.btnSetEntryTime.text =
            settings.getEntryTime(); binding.btnSetExitTime.text =
            settings.getExitTime(); binding.etLateThreshold.setText(
            settings.getLateThreshold().toString()
        ); binding.switchTtsEnable.isChecked =
            settings.isTtsEnabled(); binding.seekTtsSpeed.progress =
            (settings.getTtsSpeed() * 10).toInt(); binding.etTplSuccess.setText(settings.getTemplateSuccess())
    }

    override fun onPause() {
        super.onPause(); settings.setSchoolName(
            schoolBinding.etSchoolName.text?.toString().orEmpty()
        ); settings.setLateThreshold(
            binding.etLateThreshold.text.toString().toIntOrNull() ?: 15
        ); settings.setTemplateSuccess(binding.etTplSuccess.text.toString())
    }

    override fun onDestroyView() {
        super.onDestroyView(); _binding = null
    }
}
