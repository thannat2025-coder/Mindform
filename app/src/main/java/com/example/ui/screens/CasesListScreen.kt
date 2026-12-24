package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ClinicalCaseRecord
import com.example.data.InputMode
import com.example.ui.components.EncryptionBadge
import com.example.ui.theme.AlertContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageProtective
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CasesListScreen(
    cases: List<ClinicalCaseRecord>,
    searchQuery: String,
    filterRedFlagOnly: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleRedFlagFilter: () -> Unit,
    onOpenCase: (String) -> Unit,
    onNewCaseClick: () -> Unit,
    onLockVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredCases = remember(cases, searchQuery, filterRedFlagOnly) {
        val q = searchQuery.trim().lowercase()
        cases.filter { record ->
            val matchFlag = !filterRedFlagOnly || record.hasRedFlag
            val matchQuery = q.isEmpty() ||
                record.caseCode.lowercase().contains(q) ||
                record.payload.input.pseudonym.lowercase().contains(q) ||
                record.payload.formulation?.focusQuestion?.lowercase()?.contains(q) == true ||
                record.ageBand.labelTh.lowercase().contains(q)
            matchFlag && matchQuery
        }
    }

    val redFlagCount = remember(cases) { cases.count { it.hasRedFlag } }
    val formulatedCount = remember(cases) { cases.count { it.hasFormulation } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewCaseClick,
                modifier = Modifier.testTag("new_case_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "สร้างเคสวิเคราะห์ใหม่")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "คลังเคสผู้ป่วย",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(4.dp))
                            EncryptionBadge(label = "AES-256-GCM • ล็อกอัตโนมัติ")
                        }
                        IconButton(
                            onClick = onLockVault,
                            modifier = Modifier.testTag("quick_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "ล็อกคลังเคสทันที",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // KPI Summary Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VaultStatCard(
                            label = "เคสทั้งหมด",
                            value = "${cases.size}",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        VaultStatCard(
                            label = "สรุปแล้ว",
                            value = "$formulatedCount",
                            accentColor = SageProtective,
                            modifier = Modifier.weight(1f)
                        )
                        VaultStatCard(
                            label = "Red Flags",
                            value = "$redFlagCount",
                            accentColor = AlertCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Search & Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("ค้นหารหัสเคส นามแฝง หรือ Focus Question") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("case_search_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !filterRedFlagOnly,
                                onClick = { if (filterRedFlagOnly) onToggleRedFlagFilter() },
                                label = { Text("ทั้งหมด (${cases.size})") },
                                modifier = Modifier.testTag("filter_all_chip")
                            )
                            FilterChip(
                                selected = filterRedFlagOnly,
                                onClick = { if (!filterRedFlagOnly) onToggleRedFlagFilter() },
                                label = { Text("มี Red Flags ($redFlagCount)") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = AlertCrimson,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("filter_red_flag_chip")
                            )
                        }
                    }
                }

                if (filteredCases.isEmpty()) {
                    item {
                        EmptyCasesState(
                            hasAnyCases = cases.isNotEmpty(),
                            onNewCaseClick = onNewCaseClick
                        )
                    }
                } else {
                    items(filteredCases, key = { it.id }) { record ->
                        CaseSummaryCard(
                            record = record,
                            onClick = { onOpenCase(record.id) }
                        )
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun VaultStatCard(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CaseSummaryCard(
    record: ClinicalCaseRecord,
    onClick: () -> Unit
) {
    val dateText = remember(record.updatedAt) {
        SimpleDateFormat("dd MMM yy • HH:mm", Locale.forLanguageTag("th-TH")).format(Date(record.updatedAt))
    }
    val modeIcon = when (record.inputMode) {
        InputMode.TEXT -> Icons.Filled.Description
        InputMode.VOICE -> Icons.Filled.Mic
        InputMode.FILE -> Icons.Filled.UploadFile
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("case_card_${record.caseCode}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = record.caseCode,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = record.ageBand.labelTh,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (record.hasRedFlag) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AlertContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = "มีสัญญาณอันตราย",
                                tint = AlertCrimson,
                                modifier = Modifier.size(13.dp)
                            )
                            Text("Red Flag", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val displayTitle = record.payload.input.pseudonym.ifBlank { "เคสผู้ป่วยเด็ก/วัยรุ่น" }
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            val preview = record.payload.formulation?.focusQuestion?.takeIf { it.isNotBlank() }
                ?: record.payload.input.caregiverComplaint.takeIf { it.isNotBlank() }
                ?: record.payload.input.rawNarrative.ifBlank { "ยังไม่มีข้อความสรุป" }
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = record.inputMode.labelTh,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = record.inputMode.labelTh,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!record.hasFormulation) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "แบบร่าง",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (record.payload.revisionCount > 1) {
                        Surface(shape = RoundedCornerShape(6.dp), color = SageContainer) {
                            Text(
                                "Rev ${record.payload.revisionCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageProtective,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyCasesState(
    hasAnyCases: Boolean,
    onNewCaseClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_cases)
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = R.drawable.img_empty_cases,
            contentDescription = "ยังไม่มีเคสในคลัง",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(0.75f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(22.dp))
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (hasAnyCases) "ไม่พบเคสที่ตรงกับคำค้นหา" else "เริ่มบันทึกเคสแรกอย่างปลอดภัย",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasAnyCases) {
                "ลองปรับคำค้นหาหรือยกเลิกตัวกรอง Red Flag"
            } else {
                "พิมพ์ข้อมูล พูดบันทึก หรืออัปโหลดไฟล์ เพื่อให้ AI สรุป Case & Psychodynamic Formulation ตามรูปแบบมาตรฐาน"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        if (!hasAnyCases) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onNewCaseClick,
                modifier = Modifier.testTag("empty_new_case_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("วิเคราะห์เคสใหม่")
            }
        }
    }
}
