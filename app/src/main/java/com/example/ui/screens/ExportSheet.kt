package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.export.ExportReportType
import com.example.ui.theme.SageProtective
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TerracottaSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    caseCode: String,
    onSelectExport: (ExportReportType) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("ส่งออกรายงานเคส $caseCode", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "เลือกรูปแบบเอกสารให้เหมาะกับกลุ่มผู้อ่าน (Sharing Formulation)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            ExportOptionCard(
                icon = Icons.Filled.PictureAsPdf,
                iconTint = TealPrimary,
                title = "รายงานฉบับเต็ม (A4 PDF)",
                subtitle = "ครบทั้ง 4 ขั้นตอน, แผนภาพ Dynamic Chain, ตาราง BPS×5Ps 7 ขั้น, Summers 4-Part และแผนการรักษา",
                tag = "export_full_pdf",
                onClick = {
                    onSelectExport(ExportReportType.FULL_CLINICAL_PDF)
                    onDismiss()
                }
            )
            ExportOptionCard(
                icon = Icons.Filled.Description,
                iconTint = SageProtective,
                title = "ฉบับสื่อสารโรงเรียน / ผู้ปกครอง (PDF)",
                subtitle = "ใช้ภาษาเข้าใจง่ายไม่ตีตรา ไม่รวมข้อมูลจิตพลศาสตร์เชิงลึกที่เป็นความลับ",
                tag = "export_consultation_pdf",
                onClick = {
                    onSelectExport(ExportReportType.CONSULTATION_LETTER_PDF)
                    onDismiss()
                }
            )
            ExportOptionCard(
                icon = Icons.Filled.Description,
                iconTint = TerracottaSecondary,
                title = "สรุปข้อความ (Markdown / TXT)",
                subtitle = "สะดวกต่อการคัดลอกหรือนำเข้าบันทึกอิเล็กทรอนิกส์",
                tag = "export_markdown_text",
                onClick = {
                    onSelectExport(ExportReportType.MARKDOWN_TEXT)
                    onDismiss()
                }
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = SageProtective)
                    Text(
                        "ไฟล์ส่งออกถูกสร้างในพื้นที่แคชชั่วคราวเฉพาะแอป และแชร์ผ่าน FileProvider ที่ปลอดภัย",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
