package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.security.VaultAuthManager
import com.example.ui.VaultUiState
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.theme.AlertContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageProtective

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    vault: VaultUiState,
    caseCount: Int,
    onSuppressNextAutoLock: () -> Unit,
    onLockNow: () -> Unit,
    onChangePin: (oldPin: String, newPin: String) -> String?,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetAutoScrub: (Boolean) -> Unit,
    onSetScreenProtection: (Boolean) -> Unit,
    onExportEncryptedBackup: (passphrase: String) -> Unit,
    onImportEncryptedBackup: (Uri, passphrase: String) -> Unit,
    onWipeVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showExportBackupDialog by remember { mutableStateOf(false) }
    var showImportBackupDialog by remember { mutableStateOf<Uri?>(null) }
    var showWipeDialog by remember { mutableStateOf(false) }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) showImportBackupDialog = uri
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "ความปลอดภัย & การเข้ารหัส",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "ข้อมูลผู้ป่วยถูกเข้ารหัสก่อนบันทึกลงฐานข้อมูลในเครื่องเสมอ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SageContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = SageProtective)
                            Column {
                                Text("สถานะคลังข้อมูลเข้ารหัส", style = MaterialTheme.typography.titleMedium, color = SageProtective, fontWeight = FontWeight.Bold)
                                Text(
                                    vault.encryptionStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = SageProtective
                                )
                            }
                        }
                        Text(
                            "• จัดเก็บเฉพาะในเครื่อง ($caseCount เคส) ปิด Android Cloud Backup ถาวร\n• ใช้คีย์ AES-256-GCM พร้อม Random 12-byte IV แยกทุกเคส\n• รหัส PIN เก็บเป็น Salted PBKDF2 (100,000 รอบ)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onLockNow,
                                colors = ButtonDefaults.buttonColors(containerColor = SageProtective),
                                modifier = Modifier.weight(1f).testTag("settings_lock_now_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ล็อกทันที")
                            }
                            OutlinedButton(
                                onClick = { showChangePinDialog = true },
                                modifier = Modifier.weight(1f).testTag("settings_change_pin_button")
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("เปลี่ยน PIN")
                            }
                        }
                    }
                }
            }

            item {
                ClinicalSectionCard(title = "การป้องกันความเป็นส่วนตัว", accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("ปิดบังข้อมูลส่วนบุคคล (PII) อัตโนมัติ", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "ซ่อนเลขบัตร 13 หลัก เบอร์โทร อีเมล และ HN ก่อนส่งวิเคราะห์ AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = vault.autoScrubEnabled,
                            onCheckedChange = onSetAutoScrub,
                            modifier = Modifier.testTag("toggle_auto_scrub")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("ป้องกันการจับภาพหน้าจอ (FLAG_SECURE)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "บล็อก Screenshot และการแสดงผลในหน้าสลับแอป",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = vault.screenProtectionEnabled,
                            onCheckedChange = onSetScreenProtection,
                            modifier = Modifier.testTag("toggle_screen_protection")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text("ระยะเวลาล็อกคลังอัตโนมัติเมื่อสลับแอป", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0 to "ทันที", 2 to "2 นาที", 5 to "5 นาที", 15 to "15 นาที").forEach { (min, label) ->
                            FilterChip(
                                selected = vault.autoLockMinutes == min,
                                onClick = { onSetAutoLockMinutes(min) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                ClinicalSectionCard(
                    title = "สำรอง & กู้คืนคลังข้อมูลเข้ารหัส (.mfenc)",
                    subtitle = "ไฟล์สำรองถูกเข้ารหัสเพิ่มด้วยรหัสผ่านที่คุณกำหนดเอง",
                    accentColor = MaterialTheme.colorScheme.secondary
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showExportBackupDialog = true },
                            enabled = caseCount > 0,
                            modifier = Modifier.weight(1f).testTag("export_encrypted_backup_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ส่งออกสำรอง")
                        }
                        OutlinedButton(
                            onClick = {
                                onSuppressNextAutoLock()
                                importPicker.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier.weight(1f).testTag("import_encrypted_backup_button")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("นำเข้าไฟล์")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AlertContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("พื้นที่อันตราย — ล้างข้อมูลทั้งหมด", style = MaterialTheme.typography.titleSmall, color = AlertCrimson, fontWeight = FontWeight.Bold)
                        Text(
                            "ลบเคสทั้งหมด ทำลาย Master Key ใน Android Keystore และรีเซ็ต PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = { showWipeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                            modifier = Modifier.testTag("wipe_vault_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ล้างคลังข้อมูลอย่างถาวร")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showChangePinDialog) {
        var oldPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = { Text("เปลี่ยนรหัสผ่าน PIN (${VaultAuthManager.PIN_LENGTH} หลัก)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = oldPin,
                        onValueChange = {
                            oldPin = it.filter(Char::isDigit).take(VaultAuthManager.PIN_LENGTH)
                            pinError = null
                        },
                        label = { Text("PIN เดิม") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            newPin = it.filter(Char::isDigit).take(VaultAuthManager.PIN_LENGTH)
                            pinError = null
                        },
                        label = { Text("PIN ใหม่ (${VaultAuthManager.PIN_LENGTH} หลัก)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = onChangePin(oldPin, newPin)
                        if (err == null) {
                            showChangePinDialog = false
                        } else {
                            pinError = err
                        }
                    },
                    enabled = oldPin.length == VaultAuthManager.PIN_LENGTH && newPin.length == VaultAuthManager.PIN_LENGTH
                ) { Text("บันทึก") }
            },
            dismissButton = { TextButton(onClick = { showChangePinDialog = false }) { Text("ยกเลิก") } }
        )
    }

    if (showExportBackupDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExportBackupDialog = false },
            title = { Text("ตั้งรหัสผ่านไฟล์สำรอง .mfenc") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ใช้รหัสผ่านนี้อีกครั้งเมื่อนำเข้าไฟล์ (อย่างน้อย 6 ตัวอักษร)", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("รหัสผ่านเข้ารหัส") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExportEncryptedBackup(pass)
                        showExportBackupDialog = false
                    },
                    enabled = pass.length >= 6
                ) { Text("เข้ารหัส & แชร์") }
            },
            dismissButton = { TextButton(onClick = { showExportBackupDialog = false }) { Text("ยกเลิก") } }
        )
    }

    showImportBackupDialog?.let { uri ->
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportBackupDialog = null },
            title = { Text("ปลดล็อกไฟล์สำรอง .mfenc") },
            text = {
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("รหัสผ่านไฟล์สำรอง") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportEncryptedBackup(uri, pass)
                        showImportBackupDialog = null
                    },
                    enabled = pass.length >= 6
                ) { Text("นำเข้าข้อมูล") }
            },
            dismissButton = { TextButton(onClick = { showImportBackupDialog = null }) { Text("ยกเลิก") } }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("ยืนยันการล้างข้อมูลถาวร") },
            text = { Text("เคสทั้งหมดและคีย์เข้ารหัสในเครื่องจะถูกทำลายทันที ไม่สามารถกู้คืนได้ เว้นแต่คุณมีไฟล์สำรอง .mfenc") },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeDialog = false
                        onWipeVault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson)
                ) { Text("ยืนยันล้างทั้งหมด") }
            },
            dismissButton = { TextButton(onClick = { showWipeDialog = false }) { Text("ยกเลิก") } }
        )
    }
}
