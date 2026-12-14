package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.SimulationResult
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CrimsonViolation
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultReportScreen(
    language: AppLanguage,
    result: SimulationResult,
    onRetry: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onViewCertificate: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler(onBack = onHome)
    val isAr = language == AppLanguage.AR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (result.passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (result.passed) EmeraldPass else CrimsonViolation,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (result.passed) {
                            if (isAr) "تم اجتياز المرحلة بنجاح" else "Stage Passed Successfully"
                        } else {
                            if (isAr) "تحتاج إلى مزيد من التدريب" else "Additional Practice Needed"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (result.passed) EmeraldPass else AmberSignal
                    )
                    Text(
                        text = AppStrings.modeName(result.mode, language) +
                            if (result.levelNumber > 0) " • ${if (isAr) "المستوى" else "Level"} ${result.levelNumber}" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(if (isAr) "النقاط" else "Score", "${result.score}/100", CyanTelemetry)
                MetricPill(if (isAr) "الإتقان" else "Mastery", "${result.masteryPercent}%", EmeraldPass)
                MetricPill(if (isAr) "العملات" else "Coins", "+${result.coinsEarned}", AmberSignal)
                MetricPill(if (isAr) "المخالفات" else "Violations", "${result.violations.size}", if (result.violations.isEmpty()) EmeraldPass else CrimsonViolation)
            }
        }

        // Body: Strengths / Improvements & Detailed Violation Breakdown
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Strengths & Skills to Improve
            Card(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                LazyColumn(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(
                            text = if (isAr) "نقاط القوة" else "Strengths",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldPass
                        )
                    }
                    val strengths = if (isAr) result.strengthsAr else result.strengthsEn
                    if (strengths.isEmpty()) {
                        item {
                            Text(
                                text = if (isAr) "حافظت على اكمال المحاولة" else "Completed session attempt",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        items(strengths) { s ->
                            Text("• $s", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    item { Spacer(Modifier.height(6.dp)) }
                    item {
                        Text(
                            text = if (isAr) "المهارات التي تحتاج لتحسين" else "Skills to Improve",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberSignal
                        )
                    }
                    val imps = if (isAr) result.improvementsAr else result.improvementsEn
                    if (imps.isEmpty()) {
                        item {
                            Text(
                                text = if (isAr) "أداء ممتاز دون أخطاء حرجة!" else "Excellent clean driving!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldPass
                            )
                        }
                    } else {
                        items(imps) { imp ->
                            Text("• $imp", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Right: Violations Log with Educational Advice
            Card(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isAr) "تقرير المخالفات والتوجيه التعليمي" else "Violations & Instructor Advice",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanTelemetry
                    )
                    Spacer(Modifier.height(6.dp))
                    if (result.violations.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isAr) "قيادة مثالية! لم تُسجّل أي مخالفات مرورية." else "Clean Drive! Zero traffic violations recorded.",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPass
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(result.violations) { v ->
                                Surface(
                                    color = CockpitSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonViolation.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = AppStrings.violationTitle(v.type, language),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CrimsonViolation
                                            )
                                            Text(
                                                text = "-${v.type.penaltyPoints} pts",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AmberSignal
                                            )
                                        }
                                        Text(
                                            text = if (isAr) v.detailAr else v.detailEn,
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
        }

        // Bottom Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("report_home_btn")
            ) {
                Icon(Icons.Filled.Home, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "الرئيسية" else "Home")
            }

            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("report_retry_btn")
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "إعادة المحاولة" else "Retry")
            }

            if (result.passed && result.levelNumber in 1..9) {
                Button(
                    onClick = { onNextLevel(result.levelNumber + 1) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPass, contentColor = CockpitObsidian),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("report_next_level_btn")
                ) {
                    Text(if (isAr) "المستوى التالي (${result.levelNumber + 1})" else "Next Level (${result.levelNumber + 1})", fontWeight = FontWeight.Bold)
                }
            } else if (result.passed && result.levelNumber == 10) {
                Button(
                    onClick = onViewCertificate,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberSignal, contentColor = CockpitObsidian),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("report_certificate_btn")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "عرض الشهادة الافتراضية" else "View Virtual Certificate", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, accent: Color) {
    Surface(
        color = CockpitSlate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}

@Composable
fun CertificateScreen(
    language: AppLanguage,
    driverName: String,
    certificateDateMs: Long,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(if (certificateDateMs > 0L) certificateDateMs else System.currentTimeMillis()))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF18263C), CockpitObsidian), radius = 1100f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .testTag("certificate_back_btn")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }

        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.90f),
            colors = CardDefaults.cardColors(containerColor = CockpitSlate),
            border = BorderStroke(2.dp, AmberSignal)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_certificate_seal_1797228782045),
                    contentDescription = "Academy Seal",
                    modifier = Modifier
                        .size(135.dp)
                        .clip(CircleShape)
                        .border(2.dp, AmberSignal, CircleShape),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isAr) "شهادة إتمام برنامج التدريب الافتراضي" else "Virtual Driving Academy Completion Certificate",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AmberSignal
                    )
                    Text(
                        text = if (isAr) "تُمنح إلى المتدرب:" else "Awarded to Trainee:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = driverName,
                        style = MaterialTheme.typography.titleLarge,
                        color = CyanTelemetry
                    )
                    Text(
                        text = if (isAr) "لإتمامه جميع المراحل التدريبية الـ 10 واجتيازه الاختبار العملي الشامل للقيادة على اليسار وفق الأنظمة المرورية."
                        else "For successfully completing all 10 training levels and passing the comprehensive UK left-hand traffic practical simulator exam.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = if (isAr) "تاريخ الإصدار: $dateStr" else "Issued: $dateStr",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPass
                    )
                    Surface(
                        color = CrimsonViolation.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonViolation.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isAr) "تنبيه هام: هذه الشهادة افتراضية تعليمية داخل المحاكي وليست رخصة قيادة رسمية."
                            else "Disclaimer: This is a virtual simulator training certificate and NOT an official government driving license.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFCA5A5),
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}
