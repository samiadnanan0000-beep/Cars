package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.GameMode
import com.example.domain.TransmissionType
import com.example.domain.VehicleSpec
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass

private data class HomeMenuCard(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    language: AppLanguage,
    selectedVehicle: VehicleSpec,
    levelsProgress: List<LevelProgressEntity>,
    coins: Int,
    certificateEarned: Boolean,
    onStartTraining: () -> Unit,
    onOpenDrivingSchool: () -> Unit,
    onOpenFreeDrive: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCertificate: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    val completedCount = levelsProgress.count { it.completed }
    val progressFraction = (completedCount / 10f).coerceIn(0f, 1f)

    val menuCards = listOf(
        HomeMenuCard(
            tag = "menu_driving_school",
            title = AppStrings.drivingSchool(language),
            subtitle = if (isAr) "10 مستويات تدريجية" else "10 Progressive Levels",
            icon = Icons.Filled.School,
            accent = CyanTelemetry,
            onClick = onOpenDrivingSchool
        ),
        HomeMenuCard(
            tag = "menu_free_drive",
            title = AppStrings.freeDrive(language),
            subtitle = if (isAr) "مدينة • طريق سريع • طقس" else "City • Motorway • Weather",
            icon = Icons.Filled.Explore,
            accent = EmeraldPass,
            onClick = onOpenFreeDrive
        ),
        HomeMenuCard(
            tag = "menu_tests",
            title = AppStrings.tests(language),
            subtitle = if (isAr) "اختبار الرخصة النهائي" else "Final License Exam",
            icon = Icons.AutoMirrored.Filled.Assignment,
            accent = AmberSignal,
            onClick = onOpenTests
        ),
        HomeMenuCard(
            tag = "menu_select_car",
            title = AppStrings.selectCar(language),
            subtitle = if (isAr) selectedVehicle.nameAr else selectedVehicle.nameEn,
            icon = Icons.Filled.DirectionsCar,
            accent = CyanTelemetry,
            onClick = onOpenGarage
        ),
        HomeMenuCard(
            tag = "menu_garage",
            title = AppStrings.garage(language),
            subtitle = if (isAr) "شراء وتعديل 7 سيارات" else "Buy & Tune 7 Cars",
            icon = Icons.Filled.Garage,
            accent = AmberSignal,
            onClick = onOpenGarage
        ),
        HomeMenuCard(
            tag = "menu_achievements",
            title = AppStrings.achievements(language),
            subtitle = if (isAr) "التقييمات والشهادة" else "Logs & Certificate",
            icon = Icons.Filled.EmojiEvents,
            accent = EmeraldPass,
            onClick = onOpenAchievements
        ),
        HomeMenuCard(
            tag = "menu_settings",
            title = AppStrings.settings(language),
            subtitle = if (isAr) "التحكم • الرسوميات • اللغة" else "Controls • Graphics • Lang",
            icon = Icons.Filled.Settings,
            accent = Color(0xFF94A3B8),
            onClick = onOpenSettings
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF132238), CockpitObsidian),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_academy_emblem_1797228781786),
                        contentDescription = AppStrings.appTitle(language),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = AppStrings.appTitle(language),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = AppStrings.appSubtitle(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = AmberSignal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (isAr) "$coins عملة" else "$coins Coins",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberSignal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    if (certificateEarned) {
                        OutlinedButton(
                            onClick = onOpenCertificate,
                            border = BorderStroke(1.dp, AmberSignal),
                            modifier = Modifier.testTag("view_certificate_btn")
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "الشهادة" else "Certificate", color = AmberSignal)
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleLanguage,
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.testTag("toggle_language_btn")
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "EN" else "عربي")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Main Split Landscape Content: Left Showcase + Primary CTA | Right Menu Grid
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Hero Panel (Start Training + Active Car & Curriculum Progress)
                Card(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Surface(
                                color = Color(0xFF0E3A47),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isAr) "مقود يميني • النظام البريطاني" else "RHD Cockpit • UK Rules",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanTelemetry,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isAr) selectedVehicle.nameAr else selectedVehicle.nameEn,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selectedVehicle.transmission == TransmissionType.MANUAL) {
                                    if (isAr) "ناقل حركة يدوي + قابض (كلتش)" else "Manual 5-Speed + Clutch"
                                } else {
                                    if (isAr) "ناقل حركة أوتوماتيكي (P/R/N/D)" else "Automatic Transmission"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberSignal
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isAr) "تقدم الأكاديمية" else "Academy Progress",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$completedCount / 10",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanTelemetry
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = CyanTelemetry,
                                trackColor = CockpitSurfaceVariant
                            )
                        }

                        Button(
                            onClick = onStartTraining,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = CockpitObsidian),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_training_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.startTraining(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Right Grid of Menu Sections
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 4.dp)
                ) {
                    items(menuCards, key = { it.tag }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag(item.tag)
                                .clickable(onClick = item.onClick),
                            colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(item.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
