package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceLog
import com.example.data.AttendanceStatus
import com.example.data.StaffGroup
import com.example.data.UiState
import com.example.ui.components.EmptyLogState
import com.example.ui.components.GroupBadge
import com.example.ui.components.SelfieThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMono
import com.example.util.CsvExportUtils
import com.example.util.DateTimeUtils
import com.example.util.GeoUtils

@Composable
fun LogHarianScreen(
    logsState: UiState<List<AttendanceLog>>,
    isAdmin: Boolean = false,
    onEditLog: (ownerUserId: String, logId: String, status: AttendanceStatus, note: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteLog: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<StaffGroup?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<AttendanceStatus?>(null) }
    var onlyToday by remember { mutableStateOf(false) }
    var detailLog by remember { mutableStateOf<AttendanceLog?>(null) }
    var editingLog by remember { mutableStateOf<AttendanceLog?>(null) }
    var confirmDeleteLog by remember { mutableStateOf<AttendanceLog?>(null) }

    val todayKey = remember { DateTimeUtils.todayKey() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (logsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                EmptyLogState(
                    title = "Gagal memuat log absensi",
                    subtitle = logsState.message
                )
            }

            is UiState.Success -> {
                val allLogs = logsState.data
                val filteredLogs = remember(allLogs, searchQuery, selectedGroupFilter, selectedStatusFilter, onlyToday) {
                    allLogs.filter { log ->
                        val matchGroup = selectedGroupFilter == null || log.group == selectedGroupFilter
                        val matchToday = !onlyToday || log.tanggal == todayKey
                        val matchStatus = selectedStatusFilter == null || log.statusEnum == selectedStatusFilter
                        val q = searchQuery.trim().lowercase()
                        val matchSearch = q.isEmpty() ||
                            log.nama.lowercase().contains(q) ||
                            log.jabatan.lowercase().contains(q) ||
                            log.id.lowercase().contains(q) ||
                            log.catatan.lowercase().contains(q)
                        matchGroup && matchToday && matchStatus && matchSearch
                    }
                }
                val todayCount = remember(allLogs, todayKey, selectedGroupFilter) {
                    allLogs.count {
                        it.tanggal == todayKey && (selectedGroupFilter == null || it.group == selectedGroupFilter)
                    }
                }
                val groupCount = remember(allLogs, selectedGroupFilter) {
                    if (selectedGroupFilter == null) allLogs.size
                    else allLogs.count { it.group == selectedGroupFilter }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                ) {
                    // Kelompok Filter Tabs (Semua | Perangkat Desa | RT/RW dan Kadus | Lain-lain)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroupFilter == null,
                            onClick = { selectedGroupFilter = null },
                            label = { Text("Semua (${allLogs.size})") },
                            modifier = Modifier.testTag("log_group_all")
                        )
                        StaffGroup.entries.forEach { group ->
                            val cnt = allLogs.count { it.group == group }
                            FilterChip(
                                selected = selectedGroupFilter == group,
                                onClick = { selectedGroupFilter = group },
                                label = { Text("${group.shortLabel} ($cnt)") },
                                modifier = Modifier.testTag("log_group_${group.name.lowercase()}")
                            )
                        }
                    }

                    // Header Summary & Export
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryChipCard(
                            label = "Hari Ini",
                            value = todayCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryChipCard(
                            label = selectedGroupFilter?.shortLabel ?: "Total Log",
                            value = groupCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val title = if (selectedGroupFilter == null) {
                                    "Log Absensi Harian Desa Sukawangi"
                                } else {
                                    "Log Absensi ${selectedGroupFilter!!.label} - Desa Sukawangi"
                                }
                                CsvExportUtils.shareLogsCsv(context, filteredLogs, title)
                            },
                            enabled = filteredLogs.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("export_logs_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.export_csv),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                    }

                    // Search
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama, jabatan, atau ID absen...") },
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
                            .testTag("log_search_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = onlyToday,
                            onClick = { onlyToday = !onlyToday },
                            label = { Text("Hari Ini") }
                        )
                        FilterChip(
                            selected = selectedStatusFilter == null,
                            onClick = { selectedStatusFilter = null },
                            label = { Text("Semua") }
                        )
                        AttendanceStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatusFilter == st,
                                onClick = {
                                    selectedStatusFilter = if (selectedStatusFilter == st) null else st
                                },
                                label = { Text(st.label) }
                            )
                        }
                    }

                    if (filteredLogs.isEmpty()) {
                        EmptyLogState(
                            title = if (allLogs.isEmpty()) stringResource(R.string.empty_log_title)
                            else "Tidak ada log yang cocok",
                            subtitle = if (allLogs.isEmpty()) stringResource(R.string.empty_log_desc)
                            else "Coba ubah filter status atau kata kunci pencarian."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredLogs, key = { it.id }) { log ->
                                AttendanceLogCard(
                                    log = log,
                                    onClick = { detailLog = log },
                                    onDelete = { confirmDeleteLog = log }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (detailLog != null) {
        val log = detailLog!!
        AlertDialog(
            onDismissRequest = { detailLog = null },
            title = {
                Column {
                    Text(log.nama, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = log.jabatan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (log.fotoSelfieBase64.isNotBlank()) {
                        SelfieThumbnail(
                            base64 = log.fotoSelfieBase64,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                        )
                    }
                    StatusBadge(status = log.statusEnum)
                    DetailLine("ID Absen", log.id, mono = true)
                    DetailLine("Tanggal & Jam", "${log.tanggal} • ${log.jam}", mono = true)
                    DetailLine("Unit", log.divisi)
                    DetailLine(
                        "Lokasi GPS",
                        log.lokasiGps.ifBlank { "Tidak direkam" },
                        mono = true
                    )
                    DetailLine(
                        "Jarak Kantor",
                        if (log.lokasiGps.isBlank()) "-" else "${GeoUtils.formatDistance(log.jarakMeter)} (${if (log.dalamRadius) "Dalam radius" else "Di luar radius"})"
                    )
                    if (log.catatan.isNotBlank()) {
                        DetailLine("Catatan", log.catatan)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailLog = null }) {
                    Text("Tutup")
                }
            },
            dismissButton = if (isAdmin) {
                {
                    TextButton(
                        onClick = {
                            editingLog = log
                            detailLog = null
                        }
                    ) {
                        Text("Koreksi")
                    }
                }
            } else null
        )
    }

    if (editingLog != null) {
        val target = editingLog!!
        EditLogDialog(
            log = target,
            onDismiss = { editingLog = null },
            onSave = { newStatus, newNote ->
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
            title = { Text("Hapus catatan absensi?") },
            text = { Text("Hapus log ${target.statusKehadiran} milik ${target.nama} (${target.tanggal} ${target.jam})?") },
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
}

@Composable
private fun SummaryChipCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AttendanceLogCard(
    log: AttendanceLog,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelfieThumbnail(
                base64 = log.fotoSelfieBase64,
                modifier = Modifier.size(64.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = log.nama,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(status = log.statusEnum)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GroupBadge(group = log.group)
                    Text(
                        text = log.jabatan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${log.tanggal} • ${log.jam}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (log.lokasiGps.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = if (log.dalamRadius) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${GeoUtils.formatDistance(log.jarakMeter)} • ${if (log.dalamRadius) "Dalam radius" else "Luar radius"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (log.catatan.isNotBlank()) {
                    Text(
                        text = "\"${log.catatan}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, mono: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
            else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
