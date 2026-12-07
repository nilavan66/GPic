package com.example.gpic.view.detail

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.example.gpic.databinding.DialogDeleteBinding
import androidx.core.graphics.drawable.toDrawable

class DeleteDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogDeleteBinding.inflate(layoutInflater)
        binding.btnCancel.setOnClickListener { dismiss() }
        binding.btnConfirmDelete.setOnClickListener {
            parentFragmentManager.setFragmentResult(REQUEST_KEY_DELETE, Bundle.EMPTY)
            dismiss()
        }
        return Dialog(requireContext()).apply {
            setContentView(binding.root)
            window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            setLayout(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setDimAmount(0.4f)
        }
    }

    companion object {
        const val REQUEST_KEY_DELETE = "request_key_delete"
    }
}
