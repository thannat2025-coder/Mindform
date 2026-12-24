package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClinicalWorksheetData
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.theme.IndigoPlan
import com.example.ui.theme.PlumTertiary
import com.example.ui.theme.SageProtective
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealReview
import com.example.ui.theme.TerracottaSecondary

@Composable
fun WorksheetGuideScreen(modifier: Modifier = Modifier) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("หลักคิดพื้นฐาน", "Mindmap 6 แกน", "4 ขั้นตอน", "7 ขั้น BPS×5Ps")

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "คู่มืออ้างอิงทางคลินิก",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "สรุปจากเอกสาร Case Formulation & Psychodynamic Conceptualization (อ.นพ.ธันวรุจน์ บูรณสุขสกุล • จุฬาฯ 25 ธ.ค. 2569)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sections.size) { idx ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            label = { Text(sections[idx], maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            when (selectedSection) {
                0 -> items(ClinicalWorksheetData.comparisonRows) { row ->
                    ClinicalSectionCard(
                        title = row.dimension,
                        accentColor = TealPrimary
                    ) {
                        Text(
                            "Diagnostic Approach / Reporting",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(row.diagnosticApproach, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Case & Psychodynamic Formulation",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageProtective,
                            fontWeight = FontWeight.Bold
                        )
                        Text(row.formulationApproach, style = MaterialTheme.typography.bodySmall)
                    }
                }

                1 -> items(ClinicalWorksheetData.mindmapAxes) { axis ->
                    val accent = when (axis.number) {
                        1 -> TealPrimary
                        2 -> TealReview
                        3 -> SageProtective
                        4 -> TerracottaSecondary
                        5 -> PlumTertiary
                        else -> IndigoPlan
                    }
                    ClinicalSectionCard(
                        title = "${axis.number}. ${axis.title}",
                        subtitle = axis.subtitle,
                        accentColor = accent
                    ) {
                        axis.bullets.forEach { bullet ->
                            Text(
                                "• $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                2 -> items(ClinicalWorksheetData.workflowSteps) { step ->
                    val accent = when (step.stepNumber) {
                        1 -> TealPrimary
                        2 -> TealReview
                        3 -> PlumTertiary
                        else -> IndigoPlan
                    }
                    ClinicalSectionCard(
                        title = "STEP ${step.stepNumber}: ${step.code} — ${step.titleTh}",
                        subtitle = step.summary,
                        accentColor = accent
                    ) {
                        step.keyPoints.forEach { pt ->
                            Text("• $pt", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.1f)
                        ) {
                            Text(
                                step.outputLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }

                3 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                "ทิศทางการคิดที่ถูกต้อง (Campbell & Rohrbaugh, 2006):\nเริ่ม Bio (Step 1) → สังคมปัจจุบัน (Step 2) → สังคมเดิม (Step 3) → จิตใจ/พลศาสตร์ (Step 4→5→6→7)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            )
                        }
                    }
                    items(ClinicalWorksheetData.sevenStepMatrixGuide) { item ->
                        ClinicalSectionCard(
                            title = item.title,
                            subtitle = item.targetCell,
                            accentColor = when (item.step) {
                                1 -> TealPrimary
                                2, 3 -> TealReview
                                else -> PlumTertiary
                            }
                        ) {
                            Text(item.rationale, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
