package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AttendanceStatus(val wireValue: String, val label: String) {
    MASUK("Masuk", "Masuk"),
    PULANG("Pulang", "Pulang"),
    IZIN("Izin", "Izin"),
    SAKIT("Sakit", "Sakit"),
    DINAS_LUAR("Dinas Luar", "Dinas Luar");

    companion object {
        fun fromWireValue(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: MASUK
    }
}

enum class StaffGroup(val label: String, val shortLabel: String) {
    PERANGKAT_DESA("Perangkat Desa", "Perangkat"),
    RT_RW("RT/RW dan Kadus", "RT/RW & Kadus"),
    LAINNYA("Lain-lain", "Lain-lain");

    companion object {
        private val rtRwKadusRegex = Regex("\\b(RT|RW|KADUS|DUSUN)\\b", RegexOption.IGNORE_CASE)
        private val lainnyaKeywords = listOf(
            "UPAS", "ULU", "LINMAS", "BPD", "PKK", "KARANG TARUNA", "LAIN"
        )

        fun classify(jabatan: String, divisi: String = ""): StaffGroup {
            val upperJabatan = jabatan.uppercase()
            val upperDivisi = divisi.uppercase()
            return when {
                rtRwKadusRegex.containsMatchIn(upperJabatan) -> RT_RW
                lainnyaKeywords.any { upperJabatan.contains(it) } -> LAINNYA
                upperDivisi.contains("LAIN") -> LAINNYA
                else -> PERANGKAT_DESA
            }
        }
    }
}

data class VillageStaff(
    val id: String,
    val nik: String,
    val nama: String,
    val jabatan: String,
    val divisi: String,
    val isCustom: Boolean = false
) {
    val group: StaffGroup
        get() = StaffGroup.classify(jabatan, divisi)
}

@Keep
@IgnoreExtraProperties
data class AttendanceLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tanggal: String = "",
    val jam: String = "",
    val bulanTahun: String = "",
    val staffId: String = "",
    val nik: String = "",
    val nama: String = "",
    val jabatan: String = "",
    val divisi: String = "",
    val statusKehadiran: String = AttendanceStatus.MASUK.wireValue,
    val fotoSelfieBase64: String = "",
    val lokasiGps: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val jarakMeter: Double = 0.0,
    val dalamRadius: Boolean = false,
    val catatan: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AttendanceStatus
        get() = AttendanceStatus.fromWireValue(statusKehadiran)

    val group: StaffGroup
        get() = StaffGroup.classify(jabatan, divisi)
}

@Keep
@IgnoreExtraProperties
data class OfficeConfig(
    val userId: String = "",
    val officeName: String = DEFAULT_OFFICE_NAME,
    val officeLat: Double = DEFAULT_OFFICE_LAT,
    val officeLng: Double = DEFAULT_OFFICE_LNG,
    val radiusMeters: Double = DEFAULT_RADIUS_METERS,
    val strictGpsForLeave: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_OFFICE_NAME = "Kantor Desa Sukawangi"
        const val DEFAULT_OFFICE_LAT = -6.136000
        const val DEFAULT_OFFICE_LNG = 107.145000
        const val DEFAULT_RADIUS_METERS = 100.0
        const val DOC_ID = "office"
    }
}

@Keep
@IgnoreExtraProperties
data class CustomStaffRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nik: String = "",
    val nama: String = "",
    val jabatan: String = "",
    val divisi: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toVillageStaff(): VillageStaff = VillageStaff(
        id = id,
        nik = nik,
        nama = nama,
        jabatan = jabatan,
        divisi = divisi,
        isCustom = true
    )
}

data class MonthlyRecapRow(
    val staff: VillageStaff,
    val masuk: Int,
    val pulang: Int,
    val izin: Int,
    val sakit: Int,
    val dinasLuar: Int
) {
    val totalCatatan: Int
        get() = masuk + pulang + izin + sakit + dinasLuar
}

data class MonthlyRecapTotals(
    val masuk: Int = 0,
    val pulang: Int = 0,
    val izin: Int = 0,
    val sakit: Int = 0,
    val dinasLuar: Int = 0
) {
    val totalCatatan: Int
        get() = masuk + pulang + izin + sakit + dinasLuar
}

@Keep
@IgnoreExtraProperties
data class AdminUser(
    val uid: String = "",
    val email: String = "",
    val nama: String = "",
    val jabatan: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminDailyMonitoring(
    val totalStaff: Int = 0,
    val presentStaffIds: Set<String> = emptySet(),
    val absentStaff: List<VillageStaff> = emptyList(),
    val masukToday: Int = 0,
    val pulangToday: Int = 0,
    val izinToday: Int = 0,
    val sakitToday: Int = 0,
    val dinasLuarToday: Int = 0
) {
    val attendedCount: Int get() = presentStaffIds.size
    val attendancePercent: Int
        get() = if (totalStaff == 0) 0 else ((attendedCount * 100f) / totalStaff).toInt()
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
