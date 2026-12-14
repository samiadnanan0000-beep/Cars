package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttemptRecordEntity
import com.example.data.LevelProgressEntity
import com.example.data.SettingsEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.GraphicsQuality
import com.example.domain.SteeringMode
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CrimsonViolation
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass

@Composable
fun AchievementsScreen(
    language: AppLanguage,
    levelsProgress: List<LevelProgressEntity>,
    recentAttempts: List<AttemptRecordEntity>,
    certificateEarned: Boolean,
    onOpenCertificate: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR
    val completed = levelsProgress.count { it.completed }
    val avgMastery = if (levelsProgress.isEmpty()) 0 else levelsProgress.map { it.bestMasteryPercent }.average().toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("achievements_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(AppStrings.achievements(language), style = MaterialTheme.typography.headlineMedium)
            }
            if (certificateEarned) {
                Button(
                    onClick = onOpenCertificate,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberSignal, contentColor = CockpitObsidian),
                    modifier = Modifier.testTag("achievements_cert_btn")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "عرض الشهادة" else "View Certificate", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isAr) "إحصائيات التقدم" else "Academy Stats", style = MaterialTheme.typography.titleLarge, color = CyanTelemetry)
                    Text("${if (isAr) "المراحل المنجزة" else "Levels Completed"}: $completed / 10", style = MaterialTheme.typography.bodyLarge)
                    Text("${if (isAr) "متوسط الإتقان" else "Average Mastery"}: $avgMastery%", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (certificateEarned) {
                            if (isAr) "حالة الشهادة: مُصدرة بنجاح!" else "Certificate: Earned!"
                        } else {
                            if (isAr) "أكمل المستوى 10 (الاختبار النهائي) لفتح الشهادة الافتراضية." else "Pass Level 10 Final Exam to unlock your virtual certificate."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (certificateEarned) EmeraldPass else AmberSignal
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(if (isAr) "سجل الجلسات الأخيرة" else "Recent Sessions Log", style = MaterialTheme.typography.titleMedium, color = CyanTelemetry)
                    Spacer(Modifier.height(8.dp))
                    if (recentAttempts.isEmpty()) {
                        Text(
                            text = if (isAr) "لا توجد جلسات مسجلة بعد. ابدأ أول درس في مدرسة القيادة!" else "No sessions yet. Start your first driving lesson!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            items(recentAttempts, key = { it.id }) { a ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CockpitObsidian),
                                    border = BorderStroke(1.dp, CockpitBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (a.levelNumber > 0) "${if (isAr) "المستوى" else "Level"} ${a.levelNumber} • ${a.modeName}" else a.modeName,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "${if (isAr) "المدة" else "Duration"}: ${a.durationSec}s • ${if (isAr) "المخالفات" else "Violations"}: ${a.violationCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${a.score} pts (${a.masteryPercent}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (a.passed) EmeraldPass else CrimsonViolation
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    language: AppLanguage,
    settings: SettingsEntity,
    onToggleLanguage: () -> Unit,
    onSetSteeringMode: (SteeringMode) -> Unit,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetGyroSensitivity: (Float) -> Unit,
    onSetDriverName: (String) -> Unit,
    onResetControlLayout: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR
    val currentSteer = runCatching { SteeringMode.valueOf(settings.steeringMode) }.getOrDefault(SteeringMode.WHEEL)
    val currentQual = runCatching { GraphicsQuality.valueOf(settings.graphicsQuality) }.getOrDefault(GraphicsQuality.MEDIUM)
    var nameInput by remember(settings.driverName) { mutableStateOf(settings.driverName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(AppStrings.settings(language), style = MaterialTheme.typography.headlineMedium)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Column: Graphics, Steering, Sensitivity
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isAr) "إعدادات الرسوميات والأداء" else "Graphics & Performance", style = MaterialTheme.typography.titleMedium, color = CyanTelemetry)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val lbl = when (q) {
                                GraphicsQuality.LOW -> if (isAr) "منخفضة" else "Low"
                                GraphicsQuality.MEDIUM -> if (isAr) "متوسطة" else "Medium"
                                GraphicsQuality.HIGH -> if (isAr) "عالية" else "High"
                            }
                            FilterChip(
                                selected = currentQual == q,
                                onClick = { onSetGraphicsQuality(q) },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("quality_${q.name}")
                            )
                        }
                    }

                    Text(if (isAr) "طريقة توجيه السيارة" else "Steering Control Mode", style = MaterialTheme.typography.titleMedium, color = AmberSignal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SteeringMode.entries.forEach { m ->
                            val lbl = when (m) {
                                SteeringMode.WHEEL -> if (isAr) "عجلة قيادة" else "Wheel"
                                SteeringMode.ARROWS -> if (isAr) "أسهم" else "Arrows"
                                SteeringMode.GYROSCOPE -> if (isAr) "جيروسكوب" else "Gyro"
                            }
                            FilterChip(
                                selected = currentSteer == m,
                                onClick = { onSetSteeringMode(m) },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("steer_${m.name}")
                            )
                        }
                    }

                    Text(
                        text = if (isAr) "حساسية الجيروسكوب: ${"%.1f".format(settings.gyroscopeSensitivity)}x"
                        else "Gyroscope Sensitivity: ${"%.1f".format(settings.gyroscopeSensitivity)}x",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.gyroscopeSensitivity,
                        onValueChange = onSetGyroSensitivity,
                        valueRange = 0.5f..2.0f
                    )
                }
            }

            // Right Column: Language, Audio, Driver Name, Layout Reset
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAr) "المؤثرات الصوتية للمحرك" else "Engine & Alert SFX", style = MaterialTheme.typography.titleMedium)
                        Switch(checked = settings.sfxEnabled, onCheckedChange = onSetSfxEnabled)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAr) "لغة الواجهة (RTL / LTR)" else "Interface Language", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onToggleLanguage, modifier = Modifier.testTag("settings_lang_btn")) {
                            Text(if (isAr) "التحويل إلى English" else "Switch to العربية")
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isAr) "اسم المتدرب في الشهادة" else "Trainee Name on Certificate") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSetDriverName(nameInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPass, contentColor = CockpitObsidian),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isAr) "حفظ الاسم" else "Save Name", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onResetControlLayout,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isAr) "إعادة ضبط الأزرار" else "Reset Controls", color = CrimsonViolation)
                        }
                    }
                }
            }
        }
    }
}
