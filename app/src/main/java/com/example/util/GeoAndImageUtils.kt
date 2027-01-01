package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.AttendanceLog
import com.example.data.MonthlyRecapRow
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun formatLatLng(lat: Double, lng: Double): String =
        String.format(Locale.US, "%.6f, %.6f", lat, lng)

    fun formatDistance(meters: Double): String {
        return if (meters >= 1000.0) {
            String.format(Locale("id", "ID"), "%.2f km", meters / 1000.0)
        } else {
            "${meters.roundToInt()} m"
        }
    }
}

object SelfieImageUtils {
    private const val MAX_DIMENSION = 280
    private const val JPEG_QUALITY = 58

    fun bitmapToBase64(bitmap: Bitmap): String {
        val scaled = scaleDown(bitmap, MAX_DIMENSION)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        val bytes = out.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun base64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val newW: Int
        val newH: Int
        if (ratio > 1f) {
            newW = maxDim
            newH = (maxDim / ratio).roundToInt().coerceAtLeast(1)
        } else {
            newH = maxDim
            newW = (maxDim * ratio).roundToInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

object DateTimeUtils {
    private val localeId = Locale("id", "ID")
    private val dateFmt get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFmt get() = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val monthKeyFmt get() = SimpleDateFormat("yyyy-MM", Locale.US)
    private val fullDateIdFmt get() = SimpleDateFormat("EEEE, d MMMM yyyy", localeId)
    private val monthDisplayFmt get() = SimpleDateFormat("MMMM yyyy", localeId)

    fun todayKey(now: Date = Date()): String = dateFmt.format(now)
    fun nowTimeKey(now: Date = Date()): String = timeFmt.format(now)
    fun currentMonthKey(now: Date = Date()): String = monthKeyFmt.format(now)
    fun formatFullDateId(now: Date = Date()): String = fullDateIdFmt.format(now)

    fun formatMonthDisplay(monthKey: String): String {
        return try {
            val parsed = monthKeyFmt.parse(monthKey) ?: return monthKey
            monthDisplayFmt.format(parsed)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shiftMonth(monthKey: String, deltaMonths: Int): String {
        return try {
            val cal = Calendar.getInstance()
            cal.time = monthKeyFmt.parse(monthKey) ?: Date()
            cal.add(Calendar.MONTH, deltaMonths)
            monthKeyFmt.format(cal.time)
        } catch (_: Exception) {
            currentMonthKey()
        }
    }
}

object CsvExportUtils {
    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }

    fun shareLogsCsv(context: Context, logs: List<AttendanceLog>, title: String) {
        val sb = StringBuilder()
        sb.appendLine("ID_Absen,Tanggal,Jam,Kelompok,Nama,Jabatan,Divisi,Status_Kehadiran,Lokasi_GPS,Jarak_Meter,Dalam_Radius,Catatan")
        logs.forEach { log ->
            sb.appendLine(
                listOf(
                    escapeCsv(log.id),
                    escapeCsv(log.tanggal),
                    escapeCsv(log.jam),
                    escapeCsv(log.group.label),
                    escapeCsv(log.nama),
                    escapeCsv(log.jabatan),
                    escapeCsv(log.divisi),
                    escapeCsv(log.statusKehadiran),
                    escapeCsv(log.lokasiGps),
                    escapeCsv(log.jarakMeter.roundToInt().toString()),
                    escapeCsv(if (log.dalamRadius) "Ya" else "Tidak"),
                    escapeCsv(log.catatan)
                ).joinToString(",")
            )
        }
        shareText(context, sb.toString(), title)
    }

    fun shareRecapCsv(
        context: Context,
        monthDisplay: String,
        rows: List<MonthlyRecapRow>,
        groupLabel: String = "Semua"
    ) {
        val sb = StringBuilder()
        sb.appendLine("Kelompok,Nama_Lengkap,Jabatan,Divisi,Masuk,Pulang,Izin,Sakit,Dinas Luar,Total_Catatan")
        rows.forEach { row ->
            sb.appendLine(
                listOf(
                    escapeCsv(row.staff.group.label),
                    escapeCsv(row.staff.nama),
                    escapeCsv(row.staff.jabatan),
                    escapeCsv(row.staff.divisi),
                    row.masuk.toString(),
                    row.pulang.toString(),
                    row.izin.toString(),
                    row.sakit.toString(),
                    row.dinasLuar.toString(),
                    row.totalCatatan.toString()
                ).joinToString(",")
            )
        }
        val title = if (groupLabel == "Semua") {
            "Rekapitulasi Absensi $monthDisplay - Desa Sukawangi"
        } else {
            "Rekapitulasi Absensi $groupLabel $monthDisplay - Desa Sukawangi"
        }
        shareText(context, sb.toString(), title)
    }

    private fun shareText(context: Context, content: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
