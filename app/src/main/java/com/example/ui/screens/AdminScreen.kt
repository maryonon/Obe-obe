package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminDailyMonitoring
import com.example.data.AdminUser
import com.example.data.AttendanceLog
import com.example.data.AttendanceStatus
import com.example.data.MonthlyRecapRow
import com.example.data.OfficeConfig
import com.example.data.StaffGroup
import com.example.data.VillageStaff
import com.example.ui.components.GroupBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusStyle
import com.example.ui.theme.JetBrainsMono
import com.example.util.CsvExportUtils
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    currentUserId: String,
    currentUserEmail: String,
    isBootstrapAdmin: Boolean,
    monitoring: AdminDailyMonitoring,
    allLogs: List<AttendanceLog>,
    monthlyRecapRows: List<MonthlyRecapRow>,
    selectedMonthKey: String,
    officeConfig: OfficeConfig,
    adminsList: List<AdminUser>,
    onBack: () -> Unit,
    onQuickAttend: (VillageStaff) -> Unit,
    onOpenOfficeSettings: () -> Unit,
    onEditLog: (ownerUserId: String, logId: String, status: AttendanceStatus, note: String, onDone: () -> Unit) -> Unit,
    onDeleteLog: (String) -> Unit,
    onAddAdmin: (uid: String, email: String, nama: String, jabatan: String, onDone: () -> Unit) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = Belum Absen, 1 = Kelola Log, 2 = Daftar Admin
    var groupFilter by remember { mutableStateOf<StaffGroup?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var editingLog by remember { mutableStateOf<AttendanceLog?>(null) }
    var confirmDeleteLog by remember { mutableStateOf<AttendanceLog?>(null) }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var confirmRemoveAdmin by remember { mutableStateOf<AdminUser?>(null) }

    val monthDisplay = remember(selectedMonthKey) { DateTimeUtils.formatMonthDisplay(selectedMonthKey) }

    val filteredAbsent = remember(monitoring.absentStaff, groupFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        monitoring.absentStaff.filter { staff ->
            val matchGroup = groupFilter == null || staff.group == groupFilter
            val matchQ = q.isEmpty() || staff.nama.lowercase().contains(q) ||
                staff.jabatan.lowercase().contains(q) || staff.divisi.lowercase().contains(q)
            matchGroup && matchQ
        }
    }

    val filteredLogs = remember(allLogs, groupFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allLogs.filter { log ->
            val matchGroup = groupFilter == null || log.group == groupFilter
            val matchQ = q.isEmpty() || log.nama.lowercase().contains(q) ||
                log.jabatan.lowercase().contains(q) ||
                log.statusKehadiran.lowercase().contains(q) || log.catatan.lowercase().contains(q)
            matchGroup && matchQ
        }
    }

    val todayKey = remember { DateTimeUtils.todayKey() }
    val groupTodayLogs = remember(allLogs, todayKey, groupFilter) {
        allLogs.filter { it.tanggal == todayKey && (groupFilter == null || it.group == groupFilter) }
    }
    val groupTotalStaff = remember(monthlyRecapRows, groupFilter, monitoring.totalStaff) {
        if (groupFilter == null) monitoring.totalStaff
        else monthlyRecapRows.count { it.staff.group == groupFilter }
    }
    val groupAttended = remember(groupTodayLogs) { groupTodayLogs.map { it.staffId }.toSet().size }
    val groupPercent = if (groupTotalStaff == 0) 0 else ((groupAttended * 100f) / groupTotalStaff).toInt()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Panel Admin Desa",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBootstrapAdmin) "Super Admin Utama • $currentUserEmail"
                            else "Admin Terdaftar • $currentUserEmail",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Monitoring Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color(0xFFFCEBC8),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Monitoring • ${groupFilter?.label ?: "Semua"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$groupAttended dari $groupTotalStaff tercatat hari ini",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Text(
                                text = "$groupPercent%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                                color = Color(0xFFFCEBC8),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (groupPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color(0xFFFCEBC8),
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MonitoringCounter("Masuk", groupTodayLogs.count { it.statusEnum == AttendanceStatus.MASUK })
                            MonitoringCounter("Pulang", groupTodayLogs.count { it.statusEnum == AttendanceStatus.PULANG })
                            MonitoringCounter("Izin", groupTodayLogs.count { it.statusEnum == AttendanceStatus.IZIN })
                            MonitoringCounter("Sakit", groupTodayLogs.count { it.statusEnum == AttendanceStatus.SAKIT })
                            MonitoringCounter("Dinas", groupTodayLogs.count { it.statusEnum == AttendanceStatus.DINAS_LUAR })
                        }
                    }
                }

                // Group filter strip for Admin monitoring
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = groupFilter == null,
                        onClick = { groupFilter = null },
                        label = { Text("Semua") }
                    )
                    StaffGroup.entries.forEach { group ->
                        FilterChip(
                            selected = groupFilter == group,
                            onClick = { groupFilter = group },
                            label = { Text(group.shortLabel) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                // Quick Admin Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenOfficeSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("GPS (${officeConfig.radiusMeters.toInt()} m)")
                    }
                    OutlinedButton(
                        onClick = { CsvExportUtils.shareLogsCsv(context, allLogs, "Log Absensi Desa Sukawangi") },
                        enabled = allLogs.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor Log")
                    }
                    OutlinedButton(
                        onClick = { CsvExportUtils.shareRecapCsv(context, monthDisplay, monthlyRecapRows) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor Rekap")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sub-section selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sectionIndex == 0,
                        onClick = { sectionIndex = 0; searchQuery = "" },
                        label = { Text("Belum Absen (${filteredAbsent.size})") },
                        modifier = Modifier.testTag("admin_tab_absent")
                    )
                    FilterChip(
                        selected = sectionIndex == 1,
                        onClick = { sectionIndex = 1; searchQuery = "" },
                        label = { Text("Kelola Log (${filteredLogs.size})") },
                        modifier = Modifier.testTag("admin_tab_logs")
                    )
                    FilterChip(
                        selected = sectionIndex == 2,
                        onClick = { sectionIndex = 2; searchQuery = "" },
                        label = { Text("Daftar Admin (${adminsList.size + 1})") },
                        modifier = Modifier.testTag("admin_tab_admins")
                    )
                }

                if (sectionIndex != 2) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                if (sectionIndex == 0) "Cari perangkat yang belum absen..."
                                else "Cari log untuk dikoreksi..."
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (sectionIndex) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredAbsent, key = { it.id }) { staff ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = staff.nama,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                GroupBadge(group = staff.group)
                                                Text(
                                                    text = staff.jabatan,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onQuickAttend(staff)
                                                onBack()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Absenkan")
                                        }
                                    }
                                }
                            }
                            if (filteredAbsent.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Semua perangkat yang dicari sudah tercatat hari ini.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredLogs, key = { it.id }) { log ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = log.nama,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StatusBadge(status = log.statusEnum)
                                            }
                                            Text(
                                                text = "${log.tanggal} • ${log.jam} • ${log.jabatan}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (log.catatan.isNotBlank()) {
                                                Text(
                                                    text = log.catatan,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = { editingLog = log }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Koreksi log",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { confirmDeleteLog = log }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus log",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                            if (filteredLogs.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Belum ada log absensi untuk dikelola.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kelola Akses Admin",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = { showAddAdminDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("add_admin_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah Admin")
                                    }
                                }
                            }

                            // Super Admin Bootstrap Card
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Super Admin Utama",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "maryono.skw@gmail.com",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Operator Pendukung / IT • Akses Permanen",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }

                            items(adminsList, key = { it.uid }) { admin ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = admin.nama.take(2),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = admin.nama,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = admin.jabatan,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = admin.email,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (admin.uid != currentUserId) {
                                            IconButton(onClick = { confirmRemoveAdmin = admin }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Cabut akses admin",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "UID Akun Anda Saat Ini",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = currentUserId,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingLog != null) {
        EditLogDialog(
            log = editingLog!!,
            onDismiss = { editingLog = null },
            onSave = { newStatus, newNote ->
                val target = editingLog!!
                onEditLog(target.userId, target.id, newStatus, newNote) {
                    editingLog = null
                }
            }
        )
    }

    if (confirmDeleteLog != null) {
        val target = confirmDeleteLog!!
        AlertDialog(
            onDismissRequest = { confirmDeleteLog = null },
            title = { Text("Hapus log absensi?") },
            text = { Text("Hapus catatan ${target.statusKehadiran} milik ${target.nama} (${target.tanggal} ${target.jam})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteLog(target.id)
                        confirmDeleteLog = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteLog = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showAddAdminDialog) {
        AddAdminDialog(
            onDismiss = { showAddAdminDialog = false },
            onAdd = { uid, email, nama, jabatan ->
                onAddAdmin(uid, email, nama, jabatan) {
                    showAddAdminDialog = false
                }
            }
        )
    }

    if (confirmRemoveAdmin != null) {
        val target = confirmRemoveAdmin!!
        AlertDialog(
            onDismissRequest = { confirmRemoveAdmin = null },
            title = { Text("Cabut akses admin?") },
            text = { Text("Hapus ${target.nama} (${target.email}) dari daftar admin?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveAdmin(target.uid)
                        confirmRemoveAdmin = null
                    }
                ) {
                    Text("Cabut", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveAdmin = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun MonitoringCounter(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun EditLogDialog(
    log: AttendanceLog,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, String) -> Unit
) {
    var selectedStatus by remember(log) { mutableStateOf(log.statusEnum) }
    var note by remember(log) { mutableStateOf(log.catatan) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Koreksi Log Absensi", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${log.nama} • ${log.tanggal}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Ubah Status Kehadiran", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AttendanceStatus.entries.forEach { st ->
                        val style = statusStyle(st)
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = style.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Catatan Koreksi") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedStatus, note) }) {
                Text("Simpan Koreksi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun AddAdminDialog(
    onDismiss: () -> Unit,
    onAdd: (uid: String, email: String, nama: String, jabatan: String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var nama by remember { mutableStateOf("") }
    var jabatan by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Admin Desa", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Masukkan UID Firebase Auth milik perangkat desa yang akan diberi akses admin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it.trim() },
                    label = { Text("UID Firebase") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Google") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jabatan,
                    onValueChange = { jabatan = it },
                    label = { Text("Jabatan") },
                    placeholder = { Text("Contoh: Sekretaris Desa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        uid.isBlank() || !uid.matches(Regex("^[a-zA-Z0-9_\\-]+$")) ->
                            error = "UID wajib diisi (huruf, angka, _, atau -)."
                        !email.contains("@") -> error = "Masukkan email Google yang valid."
                        nama.isBlank() -> error = "Nama lengkap wajib diisi."
                        jabatan.isBlank() -> error = "Jabatan wajib diisi."
                        else -> onAdd(uid, email, nama, jabatan)
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
