package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AttendanceRepository
import com.example.data.UiState
import com.example.ui.AttendanceViewModel
import com.example.ui.GpsReading
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.AddCustomStaffDialog
import com.example.ui.components.OfficeSettingsDialog
import com.example.ui.screens.AbsenScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.LogHarianScreen
import com.example.ui.screens.PerangkatScreen
import com.example.ui.screens.RekapBulananScreen
import com.example.ui.theme.AbsensiSukawangiTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val index: Int,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appTabs = listOf(
    NavTab(0, R.string.tab_absen, Icons.Rounded.Fingerprint, Icons.Outlined.Fingerprint, "tab_absen"),
    NavTab(1, R.string.tab_log, Icons.Rounded.History, Icons.Outlined.History, "tab_log"),
    NavTab(2, R.string.tab_rekap, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "tab_rekap"),
    NavTab(3, R.string.tab_perangkat, Icons.Rounded.Groups, Icons.Outlined.Groups, "tab_perangkat")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbsensiSukawangiTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                userEmail = user.email,
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AttendanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AttendanceViewModel(
                    repository = AttendanceRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail.orEmpty(),
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminsList by viewModel.adminsList.collectAsStateWithLifecycle()
    val todayMonitoring by viewModel.todayMonitoring.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val officeConfig by viewModel.officeConfig.collectAsStateWithLifecycle()
    val allStaff by viewModel.allStaff.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val selectedStaff by viewModel.selectedStaff.collectAsStateWithLifecycle()
    val selectedStatus by viewModel.selectedStatus.collectAsStateWithLifecycle()
    val selfieBase64 by viewModel.selfieBase64.collectAsStateWithLifecycle()
    val note by viewModel.note.collectAsStateWithLifecycle()
    val gpsReading by viewModel.gpsReading.collectAsStateWithLifecycle()
    val isFetchingGps by viewModel.isFetchingGps.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val monthlyRecap by viewModel.monthlyRecap.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showOfficeDialog by remember { mutableStateOf(false) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showAdminScreen by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentLocation(
                context = context,
                onStarted = { viewModel.setGpsFetching(true) },
                onResult = { reading ->
                    viewModel.updateGpsReading(reading)
                    if (reading == null) {
                        viewModel.emitFeedback("Sinyal GPS belum tersedia. Pastikan GPS aktif.")
                    }
                }
            )
        } else {
            viewModel.setGpsFetching(false)
            viewModel.emitFeedback("Izin lokasi diperlukan untuk validasi jarak kantor desa.")
        }
    }

    fun requestGpsRefresh() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchCurrentLocation(
                context = context,
                onStarted = { viewModel.setGpsFetching(true) },
                onResult = { reading ->
                    viewModel.updateGpsReading(reading)
                    if (reading == null) {
                        viewModel.emitFeedback("Sinyal GPS belum tersedia. Coba di area terbuka.")
                    }
                }
            )
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Attempt silent GPS check on entry if permission already granted
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchCurrentLocation(
                context = context,
                onStarted = { viewModel.setGpsFetching(true) },
                onResult = { viewModel.updateGpsReading(it) }
            )
        }
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    // Back handler for secondary tabs returns to main Absen tab
    BackHandler(enabled = !showAdminScreen && selectedTab != 0) {
        viewModel.selectTab(0)
    }

    val distanceMeters = viewModel.computeDistanceMeters(gpsReading, officeConfig)
    val isLocationAllowed = viewModel.isLocationAllowed(selectedStatus, distanceMeters, officeConfig)

    if (showAdminScreen && isAdmin) {
        val allLogsList = (logsState as? UiState.Success)?.data ?: emptyList()
        AdminScreen(
            currentUserId = currentUserId,
            currentUserEmail = userEmail.orEmpty(),
            isBootstrapAdmin = viewModel.isBootstrapAdmin,
            monitoring = todayMonitoring,
            allLogs = allLogsList,
            monthlyRecapRows = monthlyRecap.first,
            selectedMonthKey = selectedMonthKey,
            officeConfig = officeConfig,
            adminsList = adminsList,
            onBack = { showAdminScreen = false },
            onQuickAttend = { staff ->
                viewModel.selectStaffForAttendance(staff, switchToAbsen = true)
            },
            onOpenOfficeSettings = { showOfficeDialog = true },
            onEditLog = { ownerId, logId, status, newNote, onDone ->
                viewModel.updateLogByAdmin(ownerId, logId, status, newNote, onDone)
            },
            onDeleteLog = viewModel::deleteLog,
            onAddAdmin = viewModel::addAdmin,
            onRemoveAdmin = viewModel::removeAdmin
        )
    } else {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.village_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (isAdmin) {
                            IconButton(
                                onClick = { showAdminScreen = true },
                                modifier = Modifier.testTag("topbar_admin_panel")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = stringResource(R.string.admin_panel),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showOfficeDialog = true },
                            modifier = Modifier.testTag("topbar_office_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.office_settings),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier.testTag("topbar_sign_out")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = stringResource(R.string.sign_out),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        appTabs.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        appTabs.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            0 -> AbsenScreen(
                                allStaff = allStaff,
                                selectedGroup = selectedGroup,
                                selectedStaff = selectedStaff,
                                selectedStatus = selectedStatus,
                                selfieBase64 = selfieBase64,
                                note = note,
                                officeConfig = officeConfig,
                                gpsReading = gpsReading,
                                isFetchingGps = isFetchingGps,
                                isSubmitting = isSubmitting,
                                distanceMeters = distanceMeters,
                                isLocationAllowed = isLocationAllowed,
                                onSelectGroup = viewModel::selectGroup,
                                onSelectStaff = { viewModel.selectStaffForAttendance(it) },
                                onSelectStatus = viewModel::selectStatus,
                                onSelfieCaptured = viewModel::updateSelfieBase64,
                                onNoteChanged = viewModel::updateNote,
                                onRequestGpsRefresh = { requestGpsRefresh() },
                                onOpenOfficeSettings = { showOfficeDialog = true },
                                onSubmit = viewModel::submitAttendance,
                                onPermissionMessage = viewModel::emitFeedback
                            )
                            1 -> LogHarianScreen(
                                logsState = logsState,
                                isAdmin = isAdmin,
                                onEditLog = { ownerId, logId, status, newNote, onDone ->
                                    viewModel.updateLogByAdmin(ownerId, logId, status, newNote, onDone)
                                },
                                onDeleteLog = viewModel::deleteLog
                            )
                            2 -> RekapBulananScreen(
                                monthKey = selectedMonthKey,
                                rows = monthlyRecap.first,
                                totals = monthlyRecap.second,
                                onShiftMonth = viewModel::shiftMonth
                            )
                            3 -> PerangkatScreen(
                                allStaff = allStaff,
                                onQuickAttend = { staff ->
                                    viewModel.selectStaffForAttendance(staff, switchToAbsen = true)
                                },
                                onOpenAddStaff = { showAddStaffDialog = true },
                                onDeleteCustomStaff = viewModel::deleteCustomStaff
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showOfficeDialog) {
        OfficeSettingsDialog(
            currentConfig = officeConfig,
            currentGps = gpsReading,
            onDismiss = { showOfficeDialog = false },
            onSave = { name, lat, lng, radius, strictLeave ->
                viewModel.saveOfficeSettings(name, lat, lng, radius, strictLeave) {
                    showOfficeDialog = false
                }
            }
        )
    }

    if (showAddStaffDialog) {
        AddCustomStaffDialog(
            onDismiss = { showAddStaffDialog = false },
            onAdd = { nik, nama, jabatan, divisi ->
                viewModel.addCustomStaff(nik, nama, jabatan, divisi) {
                    showAddStaffDialog = false
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Keluar dari akun?") },
            text = {
                Text(
                    if (!userEmail.isNullOrBlank()) "Sesi aktif: $userEmail"
                    else "Anda perlu masuk kembali dengan akun Google untuk mengakses data absensi."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOut(credentialManager, scope)
                    }
                ) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@SuppressLint("MissingPermission")
private fun fetchCurrentLocation(
    context: Context,
    onStarted: () -> Unit,
    onResult: (GpsReading?) -> Unit
) {
    onStarted()
    val client = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onResult(
                    GpsReading(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                    )
                )
            } else {
                client.lastLocation
                    .addOnSuccessListener { last ->
                        if (last != null) {
                            onResult(
                                GpsReading(
                                    latitude = last.latitude,
                                    longitude = last.longitude,
                                    accuracyMeters = if (last.hasAccuracy()) last.accuracy else null
                                )
                            )
                        } else {
                            onResult(null)
                        }
                    }
                    .addOnFailureListener { onResult(null) }
            }
        }
        .addOnFailureListener {
            client.lastLocation
                .addOnSuccessListener { last ->
                    onResult(
                        last?.let {
                            GpsReading(
                                latitude = it.latitude,
                                longitude = it.longitude,
                                accuracyMeters = if (it.hasAccuracy()) it.accuracy else null
                            )
                        }
                    )
                }
                .addOnFailureListener { onResult(null) }
        }
}
