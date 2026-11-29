package com.example.wardround.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.ui.theme.*

@Composable
fun PatientCard(
    patient: PatientEntity,
    lastSummary: String? = null,
    hasConflict: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(22.dp),
                color = when (patient.diseaseType) {
                    DiseaseType.UNKNOWN -> TextHint.copy(alpha = 0.16f)
                    DiseaseType.CEREBRAL_INFARCTION -> Primary.copy(alpha = 0.15f)
                    DiseaseType.JOINT_REPLACEMENT -> Secondary.copy(alpha = 0.15f)
                    DiseaseType.SPINAL_CORD_INJURY -> Warning.copy(alpha = 0.15f)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = patient.name.take(1),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (patient.diseaseType) {
                            DiseaseType.UNKNOWN -> TextHint
                            DiseaseType.CEREBRAL_INFARCTION -> Primary
                            DiseaseType.JOINT_REPLACEMENT -> Secondary
                            DiseaseType.SPINAL_CORD_INJURY -> Warning
                        }
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = patient.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    if (hasConflict) {
                        Spacer(Modifier.width(6.dp))
                        Text("🔴", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row {
                    Text(
                        text = "${patient.bedNumber}床",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = patient.diseaseType.displayName,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                if (!lastSummary.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = lastSummary,
                        fontSize = 12.sp,
                        color = TextHint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextHint
            )
        }
    }
}