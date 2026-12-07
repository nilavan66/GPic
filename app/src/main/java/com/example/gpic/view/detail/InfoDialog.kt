package com.example.gpic.view.detail

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.example.gpic.R
import com.example.gpic.databinding.DialogInfoBinding
import com.example.gpic.model.PhotoEntity
import com.example.gpic.utils.DateFormatters
import com.example.gpic.utils.FileUtils

class InfoDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogInfoBinding.inflate(layoutInflater)
        val args = requireArguments()

        val displayPath = args.getString(ARG_DISPLAY_PATH).orEmpty()
        val capturedAt = args.getLong(ARG_CAPTURED_AT, 0L)
        val hasLat = args.containsKey(ARG_LATITUDE)
        val hasLng = args.containsKey(ARG_LONGITUDE)
        val lat = if (hasLat) args.getDouble(ARG_LATITUDE) else null
        val lng = if (hasLng) args.getDouble(ARG_LONGITUDE) else null
        val sizeBytes = args.getLong(ARG_SIZE_BYTES, 0L)

        val fileName = displayPath.substringAfterLast('/', displayPath).ifBlank { "Photo.jpg" }
        val formattedCoordinates = DateFormatters.formatCoordinatesCardinal(lat, lng)
        val locationContent = formattedCoordinates ?: getString(R.string.location_unavailable)
        val locationSubtitle = if (formattedCoordinates != null) {
            getString(R.string.info_location_sublabel)
        } else {
            null
        }

        binding.itemFileName.setItem(
            iconRes = R.drawable.ic_image,
            title = getString(R.string.info_file_name_label),
            content = fileName,
            boldContent = true
        )
        binding.itemPath.setItem(
            iconRes = R.drawable.ic_folder,
            title = getString(R.string.info_path_label),
            content = displayPath,
            boldContent = false
        )
        binding.itemDateTime.setItem(
            iconRes = R.drawable.ic_calendar,
            title = getString(R.string.info_date_time_label),
            content = DateFormatters.formatDetailDateTime(capturedAt),
            boldContent = true
        )
        binding.itemLocation.setItem(
            iconRes = R.drawable.ic_location,
            title = getString(R.string.info_location_label),
            content = locationContent,
            subtitle = locationSubtitle,
            boldContent = true
        )
        binding.itemFileSize.setItem(
            iconRes = R.drawable.ic_file,
            title = getString(R.string.info_file_size_label),
            content = FileUtils.formatSize(sizeBytes),
            boldContent = true
        )

        return Dialog(requireContext()).apply {
            setContentView(binding.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setGravity(Gravity.BOTTOM)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setDimAmount(0.4f)
        }
    }

    companion object {
        private const val ARG_DISPLAY_PATH = "arg_display_path"
        private const val ARG_CAPTURED_AT = "arg_captured_at"
        private const val ARG_LATITUDE = "arg_latitude"
        private const val ARG_LONGITUDE = "arg_longitude"
        private const val ARG_SIZE_BYTES = "arg_size_bytes"

        fun newInstance(photo: PhotoEntity): InfoDialog = InfoDialog().apply {
            arguments = Bundle().apply {
                putString(ARG_DISPLAY_PATH, photo.displayPath)
                putLong(ARG_CAPTURED_AT, photo.capturedAt)
                photo.latitude?.let { putDouble(ARG_LATITUDE, it) }
                photo.longitude?.let { putDouble(ARG_LONGITUDE, it) }
                putLong(ARG_SIZE_BYTES, photo.sizeBytes)
            }
        }
    }
}
