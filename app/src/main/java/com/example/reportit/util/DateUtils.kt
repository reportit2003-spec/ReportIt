package com.example.reportit.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    private const val ISO_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    private const val DISPLAY_FORMAT = "dd MMM yyyy, hh:mm a"

    fun parseIsoDate(isoString: String?): Date? {
        if (isoString.isNullOrEmpty()) return null
        return try {
            val sdf = SimpleDateFormat(ISO_FORMAT, Locale.getDefault())
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(isoString)
        } catch (e: Exception) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(isoString)
            } catch (e2: Exception) {
                null
            }
        }
    }

    fun formatDate(isoString: String?): String {
        val date = parseIsoDate(isoString) ?: return ""
        val sdf = SimpleDateFormat(DISPLAY_FORMAT, Locale.getDefault())
        return sdf.format(date)
    }

    fun getCurrentIsoDate(): String {
        val sdf = SimpleDateFormat(ISO_FORMAT, Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}