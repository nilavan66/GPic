package com.example.gpic.view.camera

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.example.gpic.R
import com.example.gpic.view.component.StatusCardView

class LocationPermissionDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return Dialog(requireContext()).apply {
            setContentView(R.layout.dialog_location_permission)
            window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            findViewById<StatusCardView>(R.id.locationPermissionCard).setOnActionClickListener {
                parentFragmentManager.setFragmentResult(REQUEST_KEY_ENABLE_LOCATION, bundleOf())
                dismiss()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setGravity(Gravity.CENTER)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setDimAmount(0.55f)
        }
    }

    companion object {
        const val TAG = "location_permission_dialog"
        const val REQUEST_KEY_ENABLE_LOCATION = "request_key_enable_location"
    }
}
