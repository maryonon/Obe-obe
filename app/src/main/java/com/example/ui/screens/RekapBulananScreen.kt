package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceStatus
import com.example.data.MonthlyRecapRow
import com.example.data.MonthlyRecapTotals
import com.example.data.StaffGroup
import com.example.ui.components.GroupBadge
import com.example.ui.components.statusStyle
import com.example.ui.theme.JetBrainsMono
import com.example.util.CsvExportUtils
import com.example.util.DateTimeUtils

@Composable
fun RekapBulananScreen(
    monthKey: String,
    rows: List<MonthlyRecapRow>,
    totals: MonthlyRecapTotals,
    onShiftMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<StaffGroup?>(null) }
    var division by remember { mutableStateOf("Semua") }
    var onlyWithRecords by remember { mutableStateOf(false) }

    val monthDisplay = remember(monthKey) { DateTimeUtils.formatMonthDisplay(monthKey) }

    val groupRows = remember(rows, selectedGroupFilter) {
        if (selectedGroupFilter == null) rows else rows.filter { it.staff.group == selectedGroupFilter }
    }

    val activeTotals = remember(groupRows, totals, selectedGroupFilter) {
        if (selectedGroupFilter == null) {
            totals
        } else {
            MonthlyRecapTotals(
                masuk = groupRows.sumOf { it.masuk },
                pulang = groupRows.sumOf { it.pulang },
                izin = groupRows.sumOf { it.izin },
                sakit = groupRows.sumOf { it.sakit },
                dinasLuar = groupRows.sumOf { it.dinasLuar }
            )
        }
    }

    val availableDivisions = remember(groupRows) {
        listOf("Semua") + groupRows.map { it.staff.divisi }.distinct()
    }

    val filtered = remember(groupRows, searchQuery, division, onlyWithRecords) {
        groupRows.filter { row ->
            val matchDiv = division == "Semua" || row.staff.divisi == division
            val matchActive = !onlyWithRecords || row.totalCatatan > 0
            val q = searchQuery.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                row.staff.nama.lowercase().contains(q) ||
                row.staff.jabatan.lowercase().contains(q)
            matchDiv && matchActive && matchSearch
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Month Switcher Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Bulan sebelumnya"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedGroupFilter?.label ?: "Semua Kelompok"} • ${activeTotals.totalCatatan} catatan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onShiftMonth(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Bulan berikutnya"
                        )
                    }
                }
            }

            // Kelompok Selector (Semua | Perangkat Desa | RT/RW dan Kadus | Lain-lain)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedGroupFilter == null,
                    onClick = { selectedGroupFilter = null; division = "Semua" },
                    label = { Text("Semua (${rows.size})") },
                    modifier = Modifier.testTag("recap_group_all")
                )
                StaffGroup.entries.forEach { group ->
                    val count = rows.count { it.staff.group == group }
                    FilterChip(
                        selected = selectedGroupFilter == group,
                        onClick = { selectedGroupFilter = group; division = "Semua" },
                        label = { Text("${group.shortLabel} ($count)") },
                        modifier = Modifier.testTag("recap_group_${group.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // KPI Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val masukStyle = statusStyle(AttendanceStatus.MASUK)
                val pulangStyle = statusStyle(AttendanceStatus.PULANG)
                val izinStyle = statusStyle(AttendanceStatus.IZIN)
                val sakitStyle = statusStyle(AttendanceStatus.SAKIT)
                val dinasStyle = statusStyle(AttendanceStatus.DINAS_LUAR)

                RecapKpiPill("Masuk", activeTotals.masuk, masukStyle.fg, masukStyle.bg)
                RecapKpiPill("Pulang", activeTotals.pulang, pulangStyle.fg, pulangStyle.bg)
                RecapKpiPill("Izin", activeTotals.izin, izinStyle.fg, izinStyle.bg)
                RecapKpiPill("Sakit", activeTotals.sakit, sakitStyle.fg, sakitStyle.bg)
                RecapKpiPill("Dinas", activeTotals.dinasLuar, dinasStyle.fg, dinasStyle.bg)
                OutlinedButton(
                    onClick = {
                        CsvExportUtils.shareRecapCsv(
                            context,
                            monthDisplay,
                            filtered,
                            selectedGroupFilter?.label ?: "Semua"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(58.dp)
                        .testTag("export_recap_csv_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Ekspor CSV", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search + filters
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama atau jabatan perangkat...") },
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
                    .testTag("recap_search_input")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = onlyWithRecords,
                    onClick = { onlyWithRecords = !onlyWithRecords },
                    label = { Text("Ada catatan saja") }
                )
                availableDivisions.forEach { div ->
                    FilterChip(
                        selected = division == div,
                        onClick = { division = div },
                        label = { Text(div, maxLines = 1) }
                    )
                }
            }

            // Staff Monthly Recap List
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.staff.id }) { row ->
                    RecapRowCard(row = row)
                }
                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada perangkat dengan catatan di bulan $monthDisplay.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapKpiPill(
    label: String,
    count: Int,
    fg: Color,
    bg: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.height(58.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.85f)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RecapRowCard(row: MonthlyRecapRow) {
    val masukStyle = statusStyle(AttendanceStatus.MASUK)
    val pulangStyle = statusStyle(AttendanceStatus.PULANG)
    val izinStyle = statusStyle(AttendanceStatus.IZIN)
    val sakitStyle = statusStyle(AttendanceStatus.SAKIT)
    val dinasStyle = statusStyle(AttendanceStatus.DINAS_LUAR)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.staff.nama,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GroupBadge(group = row.staff.group)
                        Text(
                            text = row.staff.jabatan,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (row.totalCatatan > 0) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${row.totalCatatan} total",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = if (row.totalCatatan > 0) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniCountCell("M", row.masuk, masukStyle.fg, masukStyle.bg, Modifier.weight(1f))
                MiniCountCell("P", row.pulang, pulangStyle.fg, pulangStyle.bg, Modifier.weight(1f))
                MiniCountCell("I", row.izin, izinStyle.fg, izinStyle.bg, Modifier.weight(1f))
                MiniCountCell("S", row.sakit, sakitStyle.fg, sakitStyle.bg, Modifier.weight(1f))
                MiniCountCell("DL", row.dinasLuar, dinasStyle.fg, dinasStyle.bg, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniCountCell(
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (count > 0) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (count > 0) fg else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                color = if (count > 0) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
