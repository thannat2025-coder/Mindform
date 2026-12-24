package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Bps5PsMatrix7Step
import com.example.data.DynamicAdjustmentChain
import com.example.data.MalansTriangles
import com.example.ui.theme.AlertContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IndigoPlan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlumContainer
import com.example.ui.theme.PlumTertiary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageProtective
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealPrimaryContainer
import com.example.ui.theme.TealReview
import com.example.ui.theme.TerracottaSecondary

@Composable
fun EncryptionBadge(
    label: String = "เข้ารหัส AES-256-GCM",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = SageContainer.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "สถานะการเข้ารหัสข้อมูล",
                tint = SageProtective,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = SageProtective,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ClinicalSectionCard(
    title: String,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun LabeledDetailBlock(
    label: String,
    value: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    if (value.isBlank()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun WorkflowRibbon(
    selectedStep: Int,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        Triple(0, "1. DESCRIBE", TealPrimary),
        Triple(1, "2. REVIEW", TealReview),
        Triple(2, "3. LINK", PlumTertiary),
        Triple(3, "4. PLAN", IndigoPlan)
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, (stepIndex, label, color) ->
            val selected = selectedStep == stepIndex
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onSelectStep(stepIndex) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = if (selected) 2.dp else 0.dp
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
            if (idx < steps.lastIndex) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun DynamicChainVisualizer(
    chain: DynamicAdjustmentChain,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ChainStepBox(
            stepBadge = "1",
            title = "พื้นฐาน & ตัวกระตุ้น (Premorbid + Triggers)",
            body = chain.premorbidAndTriggers,
            borderColor = TealPrimary,
            bgColor = TealPrimaryContainer.copy(alpha = 0.4f)
        )
        ChainArrow()
        ChainStepBox(
            stepBadge = "2",
            title = "Central Conflict / Deficit",
            body = chain.centralConflictOrDeficit,
            borderColor = TerracottaSecondary,
            bgColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        )
        ChainArrow()
        ChainStepBox(
            stepBadge = "3",
            title = "Signal Anxiety (ระดับจิตไร้สำนึก)",
            body = chain.signalAnxiety,
            borderColor = AmberCaution,
            bgColor = AmberContainer.copy(alpha = 0.65f)
        )
        ChainArrow()
        ChainStepBox(
            stepBadge = "4",
            title = "Defense Mechanisms ${if (chain.defenseCategory.isNotBlank()) "(${chain.defenseCategory})" else ""}",
            body = chain.defenseMechanisms,
            borderColor = PlumTertiary,
            bgColor = PlumContainer.copy(alpha = 0.6f)
        )
        ChainArrow()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = SageContainer.copy(alpha = 0.75f),
                border = androidx.compose.foundation.BorderStroke(1.dp, SageProtective.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "ปรับตัวสำเร็จ",
                            tint = SageProtective,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "ปรับตัวสำเร็จ",
                            style = MaterialTheme.typography.labelMedium,
                            color = SageProtective,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = chain.healthyAdjustmentPath.ifBlank { "ใช้ Mature Defenses เพื่อปรับเป้าหมาย" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = AlertContainer.copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = "กลไกป้องกันล้มเหลว",
                            tint = AlertCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Decompensation",
                            style = MaterialTheme.typography.labelMedium,
                            color = AlertCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = chain.decompensationSymptomAndGains.ifBlank { "เกิดอาการ + Primary/Secondary Gain" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ChainStepBox(
    stepBadge: String,
    title: String,
    body: String,
    borderColor: Color,
    bgColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(borderColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stepBadge,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = borderColor, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = body.ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ChainArrow() {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(width = 24.dp, height = 14.dp)) {
            drawLine(
                color = Color(0xFF9AA7AC),
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height - 3f),
                strokeWidth = 3f
            )
            val head = Path().apply {
                moveTo(size.width / 2f - 6f, size.height - 7f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width / 2f + 6f, size.height - 7f)
            }
            drawPath(head, color = Color(0xFF9AA7AC), style = Stroke(width = 3f))
        }
    }
}

@Composable
fun MalanTrianglesCard(
    triangles: MalansTriangles,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SingleTriangleDiagram(
            title = "Triangle of Conflict (D–A–F)",
            accentColor = PlumTertiary,
            topLeftLabel = "D • Defense",
            topLeftBody = triangles.conflictDefense,
            topRightLabel = "A • Anxiety",
            topRightBody = triangles.conflictAnxiety,
            bottomLabel = "F • Hidden Feeling",
            bottomBody = triangles.conflictHiddenFeeling
        )
        SingleTriangleDiagram(
            title = "Triangle of Person (O–T–P)",
            accentColor = TealPrimary,
            topLeftLabel = "O • Past / Other",
            topLeftBody = triangles.personPastOther,
            topRightLabel = "T • Therapist",
            topRightBody = triangles.personTherapist,
            bottomLabel = "P • Current / Parent",
            bottomBody = triangles.personCurrentParent
        )
    }
}

@Composable
private fun SingleTriangleDiagram(
    title: String,
    accentColor: Color,
    topLeftLabel: String,
    topLeftBody: String,
    topRightLabel: String,
    topRightBody: String,
    bottomLabel: String,
    bottomBody: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accentColor, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TriangleNode(topLeftLabel, topLeftBody, accentColor, Modifier.weight(1f))
                TriangleNode(topRightLabel, topRightBody, accentColor, Modifier.weight(1f))
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val left = Offset(size.width * 0.25f, 0f)
                val right = Offset(size.width * 0.75f, 0f)
                val bottom = Offset(size.width * 0.5f, size.height)
                val triPath = Path().apply {
                    moveTo(left.x, left.y)
                    lineTo(right.x, right.y)
                    lineTo(bottom.x, bottom.y)
                    close()
                }
                drawPath(triPath, color = accentColor.copy(alpha = 0.1f))
                drawPath(triPath, color = accentColor.copy(alpha = 0.6f), style = Stroke(width = 3f))
            }
            TriangleNode(bottomLabel, bottomBody, accentColor, Modifier.fillMaxWidth(0.86f))
        }
    }
}

@Composable
private fun TriangleNode(
    label: String,
    body: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(body.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun Bps5PsMatrixView(
    matrix: Bps5PsMatrix7Step,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        MatrixRowData(
            title = "Predisposing",
            hint = "Why me?",
            accent = TerracottaSecondary,
            cells = listOf(
                Triple("Step 1 • Bio", matrix.bioPredisposing, TealPrimary),
                Triple("Step 4 • Psych", matrix.psychPredisposing, PlumTertiary),
                Triple("Step 3 • Social (อดีต)", matrix.socialPastPredisposing, TealReview)
            )
        ),
        MatrixRowData(
            title = "Precipitating",
            hint = "Why now?",
            accent = AmberCaution,
            cells = listOf(
                Triple("Step 1 • Bio", matrix.bioPrecipitating, TealPrimary),
                Triple("Step 5 • Psych", matrix.psychPrecipitating, PlumTertiary),
                Triple("Step 2 • Social (ปัจจุบัน)", matrix.socialCurrentPrecipitating, TealReview)
            )
        ),
        MatrixRowData(
            title = "Perpetuating",
            hint = "Why continue?",
            accent = AlertCrimson,
            cells = listOf(
                Triple("Step 1 • Bio", matrix.bioPerpetuating, TealPrimary),
                Triple("Step 6 • Psych", matrix.psychPerpetuating, PlumTertiary),
                Triple("Step 2 • Social (ปัจจุบัน)", matrix.socialCurrentPerpetuating, TealReview)
            )
        ),
        MatrixRowData(
            title = "Protective",
            hint = "What to rely on?",
            accent = SageProtective,
            cells = listOf(
                Triple("Step 1 • Bio", matrix.bioProtective, TealPrimary),
                Triple("Step 7 • Psych", matrix.psychProtective, PlumTertiary),
                Triple("Step 2 • Social (ปัจจุบัน)", matrix.socialCurrentProtective, TealReview)
            )
        )
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "ทิศทางการคิด 7 ขั้น: Bio (Step 1) → สังคมปัจจุบัน (Step 2) → สังคมเดิม (Step 3) → จิตใจ (Step 4→5→6→7)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        rows.forEach { row ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, row.accent.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(row.accent)
                        )
                        Text(row.title, style = MaterialTheme.typography.titleSmall, color = row.accent, fontWeight = FontWeight.Bold)
                        Text("(${row.hint})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    row.cells.forEach { (stepLabel, value, stepColor) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(stepColor.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(6.dp), color = stepColor) {
                                Text(
                                    stepLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = value.ifBlank { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class MatrixRowData(
    val title: String,
    val hint: String,
    val accent: Color,
    val cells: List<Triple<String, String, Color>>
)
