package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: error("Silakan masuk dengan akun Google terlebih dahulu.")

    fun observeLogs(userId: String): Flow<List<AttendanceLog>> = flow {
        val path = "users/$userId/attendanceLogs"
        emitAll(
            db.collection("users").document(userId).collection("attendanceLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<AttendanceLog> { it.tanggal }
                            .thenByDescending { it.jam }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOfficeConfig(userId: String): Flow<OfficeConfig> = flow {
        val path = "users/$userId/settings/${OfficeConfig.DOC_ID}"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document(OfficeConfig.DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            OfficeConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: OfficeConfig(userId = userId)
                    } else {
                        OfficeConfig(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomStaff(userId: String): Flow<List<CustomStaffRecord>> = flow {
        val path = "users/$userId/customStaff"
        emitAll(
            db.collection("users").document(userId).collection("customStaff")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomStaffRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.nama }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAttendanceLog(
        userId: String,
        staff: VillageStaff,
        status: AttendanceStatus,
        tanggal: String,
        jam: String,
        bulanTahun: String,
        fotoSelfieBase64: String,
        lokasiGps: String,
        latitude: Double,
        longitude: Double,
        jarakMeter: Double,
        dalamRadius: Boolean,
        catatan: String
    ): Result<String> {
        val docId = "ABS_" + UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        var docPath = "users/$userId/attendanceLogs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah; silakan ulangi." }
            require(tanggal.length == 10) { "Format tanggal tidak valid." }
            require(jam.length == 8) { "Format jam tidak valid." }
            require(bulanTahun.length == 7) { "Format bulan tidak valid." }
            require(fotoSelfieBase64.length <= 150000) { "Ukuran foto selfie terlalu besar." }
            val trimmedNote = catatan.trim().take(300)
            val safeLat = latitude.coerceIn(-90.0, 90.0)
            val safeLng = longitude.coerceIn(-180.0, 180.0)
            val safeDist = jarakMeter.coerceIn(0.0, 25000000.0)

            val docRef = db.collection("users").document(uid)
                .collection("attendanceLogs").document(docId)
            docPath = docRef.path

            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "tanggal" to tanggal,
                "jam" to jam,
                "bulanTahun" to bulanTahun,
                "staffId" to staff.id.take(64),
                "nik" to staff.nik.take(32),
                "nama" to staff.nama.take(120),
                "jabatan" to staff.jabatan.take(120),
                "divisi" to staff.divisi.take(80),
                "statusKehadiran" to status.wireValue,
                "fotoSelfieBase64" to fotoSelfieBase64,
                "lokasiGps" to lokasiGps.take(80),
                "latitude" to safeLat,
                "longitude" to safeLng,
                "jarakMeter" to safeDist,
                "dalamRadius" to dalamRadius,
                "catatan" to trimmedNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAttendanceLog(userId: String, logId: String): Result<Unit> {
        val docPath = "users/$userId/attendanceLogs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah; silakan ulangi." }
            require(logId.isNotBlank()) { "ID log tidak boleh kosong." }
            db.collection("users").document(uid)
                .collection("attendanceLogs").document(logId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveOfficeConfig(
        userId: String,
        officeName: String,
        officeLat: Double,
        officeLng: Double,
        radiusMeters: Double,
        strictGpsForLeave: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/settings/${OfficeConfig.DOC_ID}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah; silakan ulangi." }
            val cleanName = officeName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Nama kantor wajib diisi." }
            require(officeLat in -90.0..90.0) { "Latitude harus antara -90 dan 90." }
            require(officeLng in -180.0..180.0) { "Longitude harus antara -180 dan 180." }
            require(radiusMeters in 10.0..5000.0) { "Radius harus antara 10 hingga 5000 meter." }

            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "officeName" to cleanName,
                "officeLat" to officeLat,
                "officeLng" to officeLng,
                "radiusMeters" to radiusMeters,
                "strictGpsForLeave" to strictGpsForLeave,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("settings").document(OfficeConfig.DOC_ID)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomStaff(
        userId: String,
        nik: String,
        nama: String,
        jabatan: String,
        divisi: String
    ): Result<String> {
        val staffId = "cs_" + UUID.randomUUID().toString().replace("-", "").take(10)
        val docPath = "users/$userId/customStaff/$staffId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah; silakan ulangi." }
            val cleanNama = nama.trim().uppercase().take(120)
            val cleanJabatan = jabatan.trim().take(120)
            val cleanDivisi = divisi.trim().take(80).ifEmpty { "Pimpinan & Kesekretariatan" }
            val cleanNik = nik.trim().take(32)
            require(cleanNama.isNotEmpty()) { "Nama perangkat wajib diisi." }
            require(cleanJabatan.isNotEmpty()) { "Jabatan wajib diisi." }

            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "nik" to cleanNik,
                "nama" to cleanNama,
                "jabatan" to cleanJabatan,
                "divisi" to cleanDivisi,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("customStaff").document(staffId)
                .set(payload)
                .await()
            Result.success(staffId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomStaff(userId: String, staffId: String): Result<Unit> {
        val docPath = "users/$userId/customStaff/$staffId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah; silakan ulangi." }
            db.collection("users").document(uid)
                .collection("customStaff").document(staffId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAttendanceLog(
        ownerUserId: String,
        logId: String,
        newStatus: AttendanceStatus,
        newCatatan: String
    ): Result<Unit> {
        val docPath = "users/$ownerUserId/attendanceLogs/$logId"
        return try {
            requireUserId()
            require(logId.isNotBlank()) { "ID log tidak boleh kosong." }
            val cleanNote = newCatatan.trim().take(300)
            db.collection("users").document(ownerUserId)
                .collection("attendanceLogs").document(logId)
                .update(
                    mapOf(
                        "statusKehadiran" to newStatus.wireValue,
                        "catatan" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkIsDynamicAdmin(userId: String): Boolean {
        if (userId.isBlank()) return false
        val docPath = "admins/$userId"
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            false
        }
    }

    fun observeAdmins(): Flow<List<AdminUser>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.nama }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAdmin(
        targetUid: String,
        email: String,
        nama: String,
        jabatan: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docPath = "admins/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "UID hanya boleh berisi huruf, angka, garis bawah, atau strip."
            }
            val cleanEmail = email.trim().take(120)
            val cleanNama = nama.trim().uppercase().take(120)
            val cleanJabatan = jabatan.trim().take(120)
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) { "Format email tidak valid." }
            require(cleanNama.isNotEmpty()) { "Nama admin wajib diisi." }
            require(cleanJabatan.isNotEmpty()) { "Jabatan admin wajib diisi." }

            val payload = hashMapOf<String, Any>(
                "uid" to cleanUid,
                "email" to cleanEmail,
                "nama" to cleanNama,
                "jabatan" to cleanJabatan,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(cleanUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(targetUid: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docPath = "admins/$cleanUid"
        return try {
            val myUid = requireUserId()
            require(cleanUid != myUid) { "Tidak dapat menghapus akun admin Anda sendiri." }
            db.collection("admins").document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
