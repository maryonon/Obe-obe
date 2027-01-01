package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminDailyMonitoring
import com.example.data.AdminUser
import com.example.data.AttendanceLog
import com.example.data.AttendanceRepository
import com.example.data.AttendanceStatus
import com.example.data.CustomStaffRecord
import com.example.data.MonthlyRecapRow
import com.example.data.MonthlyRecapTotals
import com.example.data.OfficeConfig
import com.example.data.StaffGroup
import com.example.data.SukawangiStaffDirectory
import com.example.data.UiState
import com.example.data.VillageStaff
import com.example.util.DateTimeUtils
import com.example.util.GeoUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModel(
    private val repository: AttendanceRepository,
    private val currentUserId: String,
    val userEmail: String = "",
    val isEmailVerified: Boolean = false
) : ViewModel() {

    val isBootstrapAdmin: Boolean =
        userEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _isAdmin = MutableStateFlow(isBootstrapAdmin)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    init {
        if (!isBootstrapAdmin) {
            viewModelScope.launch {
                _isAdmin.value = repository.checkIsDynamicAdmin(currentUserId)
            }
        }
    }

    val adminsList: StateFlow<List<AdminUser>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeAdmins()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing admins", firestoreError ?: error)
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val logsState: StateFlow<UiState<List<AttendanceLog>>> = repository.observeLogs(currentUserId)
        .map<List<AttendanceLog>, UiState<List<AttendanceLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing logs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat log absensi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val officeConfig: StateFlow<OfficeConfig> = repository.observeOfficeConfig(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing office config", firestoreError ?: error)
            emit(OfficeConfig(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = OfficeConfig(userId = currentUserId)
        )

    private val customStaffFlow: StateFlow<List<CustomStaffRecord>> =
        repository.observeCustomStaff(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing custom staff", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val allStaff: StateFlow<List<VillageStaff>> = customStaffFlow
        .map { custom ->
            SukawangiStaffDirectory.defaultStaff + custom.map { it.toVillageStaff() }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SukawangiStaffDirectory.defaultStaff
        )

    // Selected tab state for quick "Absenkan" jumps from Perangkat tab
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Attendance form state
    private val _selectedGroup = MutableStateFlow(StaffGroup.PERANGKAT_DESA)
    val selectedGroup: StateFlow<StaffGroup> = _selectedGroup.asStateFlow()

    private val _selectedStaff = MutableStateFlow<VillageStaff?>(null)
    val selectedStaff: StateFlow<VillageStaff?> = _selectedStaff.asStateFlow()

    private val _selectedStatus = MutableStateFlow(AttendanceStatus.MASUK)
    val selectedStatus: StateFlow<AttendanceStatus> = _selectedStatus.asStateFlow()

    private val _selfieBase64 = MutableStateFlow("")
    val selfieBase64: StateFlow<String> = _selfieBase64.asStateFlow()

    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note.asStateFlow()

    private val _gpsReading = MutableStateFlow<GpsReading?>(null)
    val gpsReading: StateFlow<GpsReading?> = _gpsReading.asStateFlow()

    private val _isFetchingGps = MutableStateFlow(false)
    val isFetchingGps: StateFlow<Boolean> = _isFetchingGps.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    // Monthly recap selector
    private val _selectedMonthKey = MutableStateFlow(DateTimeUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    // Transient feedback message
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val monthlyRecap: StateFlow<Pair<List<MonthlyRecapRow>, MonthlyRecapTotals>> =
        combine(logsState, allStaff, _selectedMonthKey) { logUi, staffList, monthKey ->
            val logs = (logUi as? UiState.Success)?.data ?: emptyList()
            val monthLogs = logs.filter { it.bulanTahun == monthKey }
            val byStaff = monthLogs.groupBy { it.staffId }

            var tMasuk = 0
            var tPulang = 0
            var tIzin = 0
            var tSakit = 0
            var tDinas = 0

            val rows = staffList.map { staff ->
                val list = byStaff[staff.id].orEmpty()
                val masuk = list.count { it.statusEnum == AttendanceStatus.MASUK }
                val pulang = list.count { it.statusEnum == AttendanceStatus.PULANG }
                val izin = list.count { it.statusEnum == AttendanceStatus.IZIN }
                val sakit = list.count { it.statusEnum == AttendanceStatus.SAKIT }
                val dinas = list.count { it.statusEnum == AttendanceStatus.DINAS_LUAR }
                tMasuk += masuk
                tPulang += pulang
                tIzin += izin
                tSakit += sakit
                tDinas += dinas
                MonthlyRecapRow(
                    staff = staff,
                    masuk = masuk,
                    pulang = pulang,
                    izin = izin,
                    sakit = sakit,
                    dinasLuar = dinas
                )
            }
            rows to MonthlyRecapTotals(tMasuk, tPulang, tIzin, tSakit, tDinas)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList<MonthlyRecapRow>() to MonthlyRecapTotals()
        )

    val todayMonitoring: StateFlow<AdminDailyMonitoring> =
        combine(logsState, allStaff) { logUi, staffList ->
            val today = DateTimeUtils.todayKey()
            val todayLogs = ((logUi as? UiState.Success)?.data ?: emptyList())
                .filter { it.tanggal == today }
            val presentIds = todayLogs.map { it.staffId }.toSet()
            val absent = staffList.filter { it.id !in presentIds }
            AdminDailyMonitoring(
                totalStaff = staffList.size,
                presentStaffIds = presentIds,
                absentStaff = absent,
                masukToday = todayLogs.count { it.statusEnum == AttendanceStatus.MASUK },
                pulangToday = todayLogs.count { it.statusEnum == AttendanceStatus.PULANG },
                izinToday = todayLogs.count { it.statusEnum == AttendanceStatus.IZIN },
                sakitToday = todayLogs.count { it.statusEnum == AttendanceStatus.SAKIT },
                dinasLuarToday = todayLogs.count { it.statusEnum == AttendanceStatus.DINAS_LUAR }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AdminDailyMonitoring(totalStaff = SukawangiStaffDirectory.defaultStaff.size)
        )

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun selectGroup(group: StaffGroup) {
        if (_selectedGroup.value != group) {
            _selectedGroup.value = group
            if (_selectedStaff.value?.group != group) {
                _selectedStaff.value = null
            }
        }
    }

    fun selectStaffForAttendance(staff: VillageStaff, switchToAbsen: Boolean = false) {
        _selectedGroup.value = staff.group
        _selectedStaff.value = staff
        if (switchToAbsen) {
            _selectedTab.value = 0
        }
    }

    fun selectStatus(status: AttendanceStatus) {
        _selectedStatus.value = status
    }

    fun updateSelfieBase64(base64: String) {
        _selfieBase64.value = base64
    }

    fun updateNote(text: String) {
        _note.value = text.take(300)
    }

    fun setGpsFetching(fetching: Boolean) {
        _isFetchingGps.value = fetching
    }

    fun updateGpsReading(reading: GpsReading?) {
        _gpsReading.value = reading
        _isFetchingGps.value = false
    }

    fun shiftMonth(delta: Int) {
        _selectedMonthKey.value = DateTimeUtils.shiftMonth(_selectedMonthKey.value, delta)
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun emitFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun computeDistanceMeters(reading: GpsReading?, config: OfficeConfig): Double? {
        reading ?: return null
        return GeoUtils.distanceMeters(
            reading.latitude,
            reading.longitude,
            config.officeLat,
            config.officeLng
        )
    }

    fun isLocationAllowed(
        status: AttendanceStatus,
        distanceMeters: Double?,
        config: OfficeConfig
    ): Boolean {
        if (status == AttendanceStatus.DINAS_LUAR) return true
        if ((status == AttendanceStatus.IZIN || status == AttendanceStatus.SAKIT) && !config.strictGpsForLeave) {
            return true
        }
        return distanceMeters != null && distanceMeters <= config.radiusMeters
    }

    fun submitAttendance() {
        val staff = _selectedStaff.value
        if (staff == null) {
            _feedbackMessage.value = "Pilih nama perangkat desa terlebih dahulu."
            return
        }
        val status = _selectedStatus.value
        val config = officeConfig.value
        val reading = _gpsReading.value
        val distance = computeDistanceMeters(reading, config)
        val withinRadius = distance != null && distance <= config.radiusMeters

        // Match AppSheet Valid If rule:
        // OR([Status_Kehadiran]="Dinas Luar", DISTANCE([Lokasi_GPS], Office) <= radius)
        if (!isLocationAllowed(status, distance, config)) {
            _feedbackMessage.value = if (reading == null) {
                "Lokasi GPS belum terbaca. Ketuk Perbarui GPS atau pilih status Dinas Luar."
            } else {
                "Di luar radius kantor desa (${GeoUtils.formatDistance(distance ?: 0.0)}, maks. ${config.radiusMeters.toInt()} m)."
            }
            return
        }

        val needsSelfie = status == AttendanceStatus.MASUK ||
            status == AttendanceStatus.PULANG ||
            status == AttendanceStatus.DINAS_LUAR
        if (needsSelfie && _selfieBase64.value.isBlank()) {
            _feedbackMessage.value = "Ambil foto selfie terlebih dahulu untuk status ${status.label}."
            return
        }

        val lat = reading?.latitude ?: 0.0
        val lng = reading?.longitude ?: 0.0
        val gpsStr = if (reading != null) GeoUtils.formatLatLng(lat, lng) else ""

        _isSubmitting.value = true
        viewModelScope.launch {
            val result = repository.addAttendanceLog(
                userId = currentUserId,
                staff = staff,
                status = status,
                tanggal = DateTimeUtils.todayKey(),
                jam = DateTimeUtils.nowTimeKey(),
                bulanTahun = DateTimeUtils.currentMonthKey(),
                fotoSelfieBase64 = _selfieBase64.value,
                lokasiGps = gpsStr,
                latitude = lat,
                longitude = lng,
                jarakMeter = distance ?: 0.0,
                dalamRadius = withinRadius,
                catatan = _note.value
            )
            _isSubmitting.value = false
            result.onSuccess { docId ->
                _selfieBase64.value = ""
                _note.value = ""
                _feedbackMessage.value = "Absensi ${status.label} untuk ${staff.nama} tersimpan ($docId)."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan absensi ke cloud."
            }
        }
    }

    fun deleteLog(logId: String) {
        viewModelScope.launch {
            repository.deleteAttendanceLog(currentUserId, logId)
                .onSuccess { _feedbackMessage.value = "Catatan absensi dihapus." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menghapus catatan." }
        }
    }

    fun saveOfficeSettings(
        name: String,
        lat: Double,
        lng: Double,
        radiusMeters: Double,
        strictGpsForLeave: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveOfficeConfig(
                userId = currentUserId,
                officeName = name,
                officeLat = lat,
                officeLng = lng,
                radiusMeters = radiusMeters,
                strictGpsForLeave = strictGpsForLeave
            ).onSuccess {
                _feedbackMessage.value = "Pengaturan lokasi kantor desa berhasil disimpan."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Gagal menyimpan pengaturan kantor."
            }
        }
    }

    fun addCustomStaff(
        nik: String,
        nama: String,
        jabatan: String,
        divisi: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addCustomStaff(currentUserId, nik, nama, jabatan, divisi)
                .onSuccess {
                    _feedbackMessage.value = "Perangkat desa baru berhasil ditambahkan."
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Gagal menambahkan perangkat desa."
                }
        }
    }

    fun deleteCustomStaff(staffId: String) {
        viewModelScope.launch {
            repository.deleteCustomStaff(currentUserId, staffId)
                .onSuccess { _feedbackMessage.value = "Perangkat tambahan dihapus." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menghapus perangkat." }
        }
    }

    fun updateLogByAdmin(
        ownerUserId: String,
        logId: String,
        newStatus: AttendanceStatus,
        newCatatan: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateAttendanceLog(ownerUserId, logId, newStatus, newCatatan)
                .onSuccess {
                    _feedbackMessage.value = "Log absensi berhasil dikoreksi."
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Gagal mengoreksi log."
                }
        }
    }

    fun addAdmin(
        targetUid: String,
        email: String,
        nama: String,
        jabatan: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addAdmin(targetUid, email, nama, jabatan)
                .onSuccess {
                    _feedbackMessage.value = "Admin baru berhasil ditambahkan."
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Gagal menambahkan admin."
                }
        }
    }

    fun removeAdmin(targetUid: String) {
        viewModelScope.launch {
            repository.removeAdmin(targetUid)
                .onSuccess { _feedbackMessage.value = "Akses admin telah dicabut." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menghapus admin." }
        }
    }

    private companion object {
        const val TAG = "AttendanceVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val BOOTSTRAP_ADMIN_EMAIL = "maryono.skw@gmail.com"
    }
}
