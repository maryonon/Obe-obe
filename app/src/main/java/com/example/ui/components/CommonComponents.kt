package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AttendanceStatus
import com.example.data.OfficeConfig
import com.example.data.StaffGroup
import com.example.data.SukawangiStaffDirectory
import com.example.ui.GpsReading
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDinasBg
import com.example.ui.theme.StatusDinasBgDark
import com.example.ui.theme.StatusDinasFg
import com.example.ui.theme.StatusDinasFgDark
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinBgDark
import com.example.ui.theme.StatusIzinFg
import com.example.ui.theme.StatusIzinFgDark
import com.example.ui.theme.StatusMasukBg
import com.example.ui.theme.StatusMasukBgDark
import com.example.ui.theme.StatusMasukFg
import com.example.ui.theme.StatusMasukFgDark
import com.example.ui.theme.StatusPulangBg
import com.example.ui.theme.StatusPulangBgDark
import com.example.ui.theme.StatusPulangFg
import com.example.ui.theme.StatusPulangFgDark
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitBgDark
import com.example.ui.theme.StatusSakitFg
import com.example.ui.theme.StatusSakitFgDark
import com.example.util.SelfieImageUtils
import java.util.Locale

data class StatusColors(val fg: Color, val bg: Color, val icon: ImageVector)

@Composable
fun statusStyle(status: AttendanceStatus): StatusColors {
    val dark = isSystemInDarkTheme()
    return when (status) {
        AttendanceStatus.MASUK -> StatusColors(
            fg = if (dark) StatusMasukFgDark else StatusMasukFg,
            bg = if (dark) StatusMasukBgDark else StatusMasukBg,
            icon = Icons.Rounded.Login
        )
        AttendanceStatus.PULANG -> StatusColors(
            fg = if (dark) StatusPulangFgDark else StatusPulangFg,
            bg = if (dark) StatusPulangBgDark else StatusPulangBg,
            icon = Icons.Rounded.Logout
        )
        AttendanceStatus.IZIN -> StatusColors(
            fg = if (dark) StatusIzinFgDark else StatusIzinFg,
            bg = if (dark) StatusIzinBgDark else StatusIzinBg,
            icon = Icons.Rounded.EventBusy
        )
        AttendanceStatus.SAKIT -> StatusColors(
            fg = if (dark) StatusSakitFgDark else StatusSakitFg,
            bg = if (dark) StatusSakitBgDark else StatusSakitBg,
            icon = Icons.Rounded.MedicalServices
        )
        AttendanceStatus.DINAS_LUAR -> StatusColors(
            fg = if (dark) StatusDinasFgDark else StatusDinasFg,
            bg = if (dark) StatusDinasBgDark else StatusDinasBg,
            icon = Icons.Rounded.DirectionsWalk
        )
    }
}

@Composable
fun StatusBadge(
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val style = statusStyle(status)
    Surface(
        modifier = modifier,
        color = style.bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = style.fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun GroupBadge(
    group: StaffGroup,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (group) {
        StaffGroup.PERANGKAT_DESA ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) to MaterialTheme.colorScheme.onPrimaryContainer
        StaffGroup.RT_RW ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f) to MaterialTheme.colorScheme.onSecondaryContainer
        StaffGroup.LAINNYA ->
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f) to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = group.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SelfieThumbnail(
    base64: String,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.cd_selfie_preview)
) {
    val bitmap = remember(base64) { SelfieImageUtils.base64ToBitmap(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(14.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun EmptyLogState(
    title: String = stringResource(R.string.empty_log_title),
    subtitle: String = stringResource(R.string.empty_log_desc),
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_log)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_log,
            contentDescription = stringResource(R.string.cd_empty_log),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun OfficeSettingsDialog(
    currentConfig: OfficeConfig,
    currentGps: GpsReading?,
    onDismiss: () -> Unit,
    onSave: (name: String, lat: Double, lng: Double, radius: Double, strictLeave: Boolean) -> Unit
) {
    var name by remember(currentConfig) { mutableStateOf(currentConfig.officeName) }
    var latText by remember(currentConfig) {
        mutableStateOf(String.format(Locale.US, "%.6f", currentConfig.officeLat))
    }
    var lngText by remember(currentConfig) {
        mutableStateOf(String.format(Locale.US, "%.6f", currentConfig.officeLng))
    }
    var radiusText by remember(currentConfig) {
        mutableStateOf(currentConfig.radiusMeters.toInt().toString())
    }
    var strictLeave by remember(currentConfig) { mutableStateOf(currentConfig.strictGpsForLeave) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pengaturan Kantor & GPS",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Atur koordinat akurat Kantor Desa Sukawangi untuk validasi jarak absensi (rumus AppSheet <= 0.1 km = 100 m).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kantor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = radiusText,
                    onValueChange = { radiusText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Radius Maksimum (meter)") },
                    supportingText = { Text("100 m = 0,1 km sesuai standar AppSheet") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (currentGps != null) {
                    OutlinedButton(
                        onClick = {
                            latText = String.format(Locale.US, "%.6f", currentGps.latitude)
                            lngText = String.format(Locale.US, "%.6f", currentGps.longitude)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("use_current_gps_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gunakan Lokasi GPS Saya")
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wajib GPS untuk Izin & Sakit",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Jika nonaktif, Izin/Sakit bisa dikirim dari rumah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = strictLeave,
                            onCheckedChange = { strictLeave = it }
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.replace(",", ".").toDoubleOrNull()
                    val lng = lngText.replace(",", ".").toDoubleOrNull()
                    val radius = radiusText.toDoubleOrNull()
                    when {
                        name.isBlank() -> validationError = "Nama kantor tidak boleh kosong."
                        lat == null || lat !in -90.0..90.0 -> validationError = "Latitude tidak valid."
                        lng == null || lng !in -180.0..180.0 -> validationError = "Longitude tidak valid."
                        radius == null || radius !in 10.0..5000.0 -> validationError = "Radius harus 10 - 5000 meter."
                        else -> onSave(name, lat, lng, radius, strictLeave)
                    }
                },
                modifier = Modifier.testTag("save_office_settings_button")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomStaffDialog(
    onDismiss: () -> Unit,
    onAdd: (nik: String, nama: String, jabatan: String, divisi: String) -> Unit
) {
    var nik by remember { mutableStateOf("") }
    var nama by remember { mutableStateOf("") }
    var jabatan by remember { mutableStateOf("") }
    val divisions = remember { SukawangiStaffDirectory.defaultDivisions.filter { it != "Semua" } }
    var divisi by remember { mutableStateOf(divisions.first()) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Tambah Perangkat Desa", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nik,
                    onValueChange = { nik = it.filter { ch -> ch.isDigit() }.take(16) },
                    label = { Text("NIK (opsional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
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
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = divisi,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unit / Kewilayahan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        divisions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    divisi = option
                                    expanded = false
                                }
                            )
                        }
                    }
                }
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
                        nama.isBlank() -> error = "Nama lengkap wajib diisi."
                        jabatan.isBlank() -> error = "Jabatan wajib diisi."
                        else -> onAdd(nik, nama, jabatan, divisi)
                    }
                }
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
