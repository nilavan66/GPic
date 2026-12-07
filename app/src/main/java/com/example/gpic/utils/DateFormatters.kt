package com.example.gpic.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object DateFormatters {

    private const val HEADER_PATTERN = "MMM d, yyyy"
    private const val TIME_PATTERN = "hh:mm a"
    private const val DETAIL_PATTERN = "dd MMM yyyy, hh:mm a"

    fun formatHeaderDate(epochMillis: Long): String {
        val formatter = SimpleDateFormat(HEADER_PATTERN, Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    fun formatTime(epochMillis: Long): String {
        val formatter = SimpleDateFormat(TIME_PATTERN, Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    fun formatDetailDateTime(epochMillis: Long): String {
        val formatter = SimpleDateFormat(DETAIL_PATTERN, Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    fun formatCoordinatesShort(lat: Double?, lng: Double?): String? {
        if (lat == null || lng == null) return null
        return String.format(Locale.US, "%.2f, %.2f", lat, lng)
    }

    fun formatCoordinatesCardinal(lat: Double?, lng: Double?): String? {
        if (lat == null || lng == null) return null
        val latDirection = if (lat >= 0.0) "N" else "S"
        val lngDirection = if (lng >= 0.0) "E" else "W"
        return String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            abs(lat),
            latDirection,
            abs(lng),
            lngDirection
        )
    }
}
