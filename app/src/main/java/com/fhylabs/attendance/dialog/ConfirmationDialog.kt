package com.fhylabs.attendance.dialog

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.WindowManager
import com.fhylabs.attendance.databinding.DialogConfirmationBinding

class ConfirmationDialog(context: Context) : Dialog(context) {
    private val binding = DialogConfirmationBinding.inflate(LayoutInflater.from(context))
    private var onPositive: (() -> Unit)? = null
    private var onNegative: (() -> Unit)? = null

    fun setTitle(title: String) = apply {
        binding.dialogTitle.text = title
    }

    fun setMessage(message: String) = apply {
        binding.dialogMessage.text = message
    }

    fun setPositiveButton(text: String, listener: () -> Unit) = apply {
        binding.dialogPositiveButton.text = text
        onPositive = listener
    }

    fun setNegativeButton(text: String, listener: () -> Unit) = apply {
        binding.dialogNegativeButton.text = text
        onNegative = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.85).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        binding.dialogPositiveButton.setOnClickListener {
            onPositive?.invoke()
            dismiss()
        }

        binding.dialogNegativeButton.setOnClickListener {
            onNegative?.invoke()
            dismiss()
        }
    }
}
