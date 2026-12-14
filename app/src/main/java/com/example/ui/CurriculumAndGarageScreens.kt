package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LevelProgressEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.CurriculumCatalog
import com.example.domain.GameMode
import com.example.domain.TimeOfDay
import com.example.domain.TransmissionType
import com.example.domain.WeatherType
import com.example.domain.WorldType
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass

@Composable
fun CurriculumScreen(
    language: AppLanguage,
    initialFilter: GameMode?,
    levelsProgress: List<LevelProgressEntity>,
    onStartLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR
    var selectedMode by remember(initialFilter) { mutableStateOf(initialFilter) }

    val progressMap = remember(levelsProgress) { levelsProgress.associateBy { it.levelNumber } }
    val filteredLevels = remember(selectedMode) {
        if (selectedMode == null) CurriculumCatalog.levels
        else CurriculumCatalog.levels.filter { it.mode == selectedMode }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("curriculum_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (isAr) "المنهج التدريبي والمراحل (10 مستويات)" else "Training Curriculum & 10 Levels",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Spacer(Modifier.height(6.dp))

        // 6 Game Mode Filters
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedMode == null,
                    onClick = { selectedMode = null },
                    label = { Text(if (isAr) "الكل (10)" else "All (10)") },
                    modifier = Modifier.testTag("mode_filter_all")
                )
            }
            items(GameMode.entries) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(AppStrings.modeName(mode, language)) },
                    modifier = Modifier.testTag("mode_filter_${mode.name}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(filteredLevels, key = { it.levelNumber }) { level ->
                val prog = progressMap[level.levelNumber]
                val unlocked = prog?.unlocked ?: (level.levelNumber == 1)
                val completed = prog?.completed ?: false
                val stars = prog?.stars ?: 0
                val bestMastery = prog?.bestMasteryPercent ?: 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("level_card_${level.levelNumber}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (unlocked) CockpitSlate else Color(0xFF10151F)
                    ),
                    border = BorderStroke(1.dp, if (completed) EmeraldPass.copy(alpha = 0.6f) else CockpitBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    color = if (unlocked) CyanTelemetry.copy(alpha = 0.16f) else CockpitSurfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = AppStrings.modeName(level.mode, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) CyanTelemetry else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (completed) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        repeat(3) { idx ->
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = if (idx < stars) AmberSignal else CockpitSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("$bestMastery%", style = MaterialTheme.typography.labelLarge, color = EmeraldPass)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isAr) level.titleAr else level.titleEn,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isAr) level.subtitleAr else level.subtitleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        if (unlocked) {
                            Button(
                                onClick = { onStartLevel(level.levelNumber) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = CockpitObsidian),
                                modifier = Modifier.testTag("play_level_${level.levelNumber}")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "ابدأ" else "Start")
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "مقفل" else "Locked", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FreeDriveSetupScreen(
    language: AppLanguage,
    onLaunchFreeDrive: (WorldType, WeatherType, TimeOfDay) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR
    var selectedWorld by remember { mutableStateOf(WorldType.OPEN_CITY) }
    var selectedWeather by remember { mutableStateOf(WeatherType.CLEAR) }
    var selectedTime by remember { mutableStateOf(TimeOfDay.DAY) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("freedrive_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(AppStrings.freeDrive(language), style = MaterialTheme.typography.headlineMedium)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // World Selection
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "اختر البيئة الثلاثية الأبعاد" else "Select 3D Environment", style = MaterialTheme.typography.titleMedium, color = CyanTelemetry)
                    WorldType.entries.forEach { wt ->
                        val label = when (wt) {
                            WorldType.SCHOOL_YARD -> if (isAr) "ساحة التدريب والأقماع" else "Closed Training Yard"
                            WorldType.OPEN_CITY -> if (isAr) "المدينة المفتوحة والدوارات" else "Open UK City"
                            WorldType.MOTORWAY -> if (isAr) "الطريق السريع (Motorway)" else "Motorway / Highway"
                            WorldType.MOUNTAIN_HARSH -> if (isAr) "الطرق الجبلية الضيقة" else "Mountain Pass"
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_${wt.name}")
                                .clickable { selectedWorld = wt },
                            color = if (selectedWorld == wt) CyanTelemetry.copy(alpha = 0.2f) else CockpitSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (selectedWorld == wt) BorderStroke(1.dp, CyanTelemetry) else null
                        ) {
                            Text(label, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            // Weather & Time of Day
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isAr) "الطقس وحالة الطريق" else "Weather & Surface", style = MaterialTheme.typography.titleMedium, color = AmberSignal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeatherType.entries.forEach { w ->
                            val lbl = when (w) {
                                WeatherType.CLEAR -> if (isAr) "صحو" else "Clear"
                                WeatherType.RAIN -> if (isAr) "مطر" else "Rain"
                                WeatherType.FOG -> if (isAr) "ضباب" else "Fog"
                            }
                            FilterChip(
                                selected = selectedWeather == w,
                                onClick = { selectedWeather = w },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("weather_${w.name}")
                            )
                        }
                    }

                    Text(if (isAr) "دورة الليل والنهار" else "Time of Day", style = MaterialTheme.typography.titleMedium, color = CyanTelemetry)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeOfDay.entries.forEach { t ->
                            val lbl = when (t) {
                                TimeOfDay.DAY -> if (isAr) "نهار" else "Day"
                                TimeOfDay.NIGHT -> if (isAr) "ليل" else "Night"
                                TimeOfDay.DYNAMIC -> if (isAr) "تلقائي" else "Dynamic"
                            }
                            FilterChip(
                                selected = selectedTime == t,
                                onClick = { selectedTime = t },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("time_${t.name}")
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onLaunchFreeDrive(selectedWorld, selectedWeather, selectedTime) },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPass, contentColor = CockpitObsidian),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("launch_freedrive_btn")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isAr) "انطلق الآن في القيادة الحرة" else "Start Free Drive", fontWeight = FontWeight.Bold)
        }
    }
}
