package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.AppLanguage
import com.example.domain.CurriculumCatalog
import com.example.domain.TransmissionType
import com.example.domain.UpgradePart
import com.example.domain.VehicleTuning
import com.example.gl.GaragePreviewRenderer
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CrimsonViolation
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass

@Composable
fun GarageScreen(
    language: AppLanguage,
    selectedVehicleId: String,
    coins: Int,
    tunings: Map<String, VehicleTuning>,
    onSelectVehicle: (String) -> Unit,
    onPurchaseVehicle: (String, Int) -> Unit,
    onSetPaint: (String, Int) -> Unit,
    onUpgradePart: (String, UpgradePart, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = language == AppLanguage.AR

    var inspectedId by remember { mutableStateOf(selectedVehicleId) }
    val baseCar = CurriculumCatalog.vehicles.find { it.id == inspectedId } ?: CurriculumCatalog.vehicles.first()
    val tuning = tunings[baseCar.id] ?: VehicleTuning(baseCar.id, owned = baseCar.priceCoins == 0)
    val tunedCar = CurriculumCatalog.applyTuning(baseCar, tuning)
    val isSelected = selectedVehicleId == baseCar.id

    val previewRenderer = remember { GaragePreviewRenderer(tunedCar) }
    LaunchedEffect(tunedCar) {
        previewRenderer.activeSpec = tunedCar
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Header with Coins Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (isAr) "المرآب 3D • شراء وتعديل السيارات" else "3D Garage • Buy & Tune Vehicles",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            Surface(
                color = AmberSignal.copy(alpha = 0.18f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AmberSignal)
            ) {
                Text(
                    text = if (isAr) "$coins عملة" else "$coins Coins",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberSignal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Live Interactive 3D Rotating Showroom + Buy/Select CTA
            Card(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    previewRenderer.addManualRotation(dragAmount * 0.45f)
                                }
                            }
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(3)
                                    setRenderer(previewRenderer)
                                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = CockpitObsidian.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (isAr) "اسحب لتدوير السيارة 3D" else "Drag to rotate 3D",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanTelemetry,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) tunedCar.nameAr else tunedCar.nameEn,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (tunedCar.transmission == TransmissionType.MANUAL) AmberSignal.copy(alpha = 0.2f) else CyanTelemetry.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (tunedCar.transmission == TransmissionType.MANUAL) {
                                        if (isAr) "مانيوال + كلتش" else "MANUAL"
                                    } else {
                                        if (isAr) "أوتوماتيك" else "AUTO"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tunedCar.transmission == TransmissionType.MANUAL) AmberSignal else CyanTelemetry,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        if (tuning.owned) {
                            Button(
                                onClick = { onSelectVehicle(baseCar.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) EmeraldPass else CyanTelemetry,
                                    contentColor = CockpitObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("select_car_btn_${baseCar.id}")
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (isSelected) {
                                        if (isAr) "السيارة المختارة للقيادة" else "Selected for Driving"
                                    } else {
                                        if (isAr) "اختيار هذه السيارة" else "Select Vehicle"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            val canAfford = coins >= baseCar.priceCoins
                            Button(
                                onClick = { onPurchaseVehicle(baseCar.id, baseCar.priceCoins) },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberSignal,
                                    contentColor = CockpitObsidian,
                                    disabledContainerColor = CockpitSurfaceVariant,
                                    disabledContentColor = CrimsonViolation
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("buy_car_btn_${baseCar.id}")
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (canAfford) {
                                        if (isAr) "شراء السيارة (${baseCar.priceCoins} عملة)" else "Buy Car (${baseCar.priceCoins} Coins)"
                                    } else {
                                        if (isAr) "تحتاج ${baseCar.priceCoins} عملة" else "Need ${baseCar.priceCoins} Coins"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Right: Fleet Selector + Paint Shop + Performance Upgrades + Stats
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 7 Vehicles Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 4.dp)) {
                    items(CurriculumCatalog.vehicles, key = { it.id }) { car ->
                        val carTuning = tunings[car.id]
                        val owned = carTuning?.owned ?: (car.priceCoins == 0)
                        val inspected = car.id == inspectedId
                        Surface(
                            onClick = { inspectedId = car.id },
                            color = if (inspected) CyanTelemetry.copy(alpha = 0.2f) else CockpitSlate,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (inspected) 1.5.dp else 1.dp, if (inspected) CyanTelemetry else CockpitBorder),
                            modifier = Modifier.testTag("garage_car_${car.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = if (isAr) car.nameAr else car.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (owned) {
                                        if (isAr) "مملوكة" else "Owned"
                                    } else {
                                        if (isAr) "${car.priceCoins} عملة" else "${car.priceCoins} Coins"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (owned) EmeraldPass else AmberSignal
                                )
                            }
                        }
                    }
                }

                // Paint Customization Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isAr) "تخصيص لون الطلاء" else "Paint Finish",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanTelemetry
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(CurriculumCatalog.paintSwatches, key = { it.index }) { swatch ->
                                val active = tuning.paintColorIndex == swatch.index
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch.r, swatch.g, swatch.b))
                                        .border(if (active) 3.dp else 1.dp, if (active) Color.White else CockpitBorder, CircleShape)
                                        .testTag("paint_${swatch.index}")
                                        .clickable(enabled = tuning.owned) {
                                            onSetPaint(baseCar.id, swatch.index)
                                        }
                                )
                            }
                        }
                    }
                }

                // Performance & Handling Upgrades Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isAr) "تعديلات وترقيات الأداء" else "Performance Tuning & Upgrades",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberSignal
                        )
                        UpgradeRow(
                            title = if (isAr) "ترقية المحرك والعزم" else "Engine & Torque",
                            level = tuning.engineLevel,
                            owned = tuning.owned,
                            coins = coins,
                            statFraction = (tunedCar.maxTorqueNm / 450f).coerceIn(0f, 1f),
                            accent = CyanTelemetry,
                            isAr = isAr,
                            testTag = "upgrade_engine_btn"
                        ) { cost -> onUpgradePart(baseCar.id, UpgradePart.ENGINE, cost) }

                        UpgradeRow(
                            title = if (isAr) "ترقية المكابح الرياضية" else "Sport Brake Calipers",
                            level = tuning.brakeLevel,
                            owned = tuning.owned,
                            coins = coins,
                            statFraction = (tunedCar.brakeForceN / 17000f).coerceIn(0f, 1f),
                            accent = EmeraldPass,
                            isAr = isAr,
                            testTag = "upgrade_brakes_btn"
                        ) { cost -> onUpgradePart(baseCar.id, UpgradePart.BRAKES, cost) }

                        UpgradeRow(
                            title = if (isAr) "ترقية نظام التعليق والثبات" else "Suspension & Grip",
                            level = tuning.suspensionLevel,
                            owned = tuning.owned,
                            coins = coins,
                            statFraction = (tunedCar.suspensionStiffness / 1.6f).coerceIn(0f, 1f),
                            accent = AmberSignal,
                            isAr = isAr,
                            testTag = "upgrade_suspension_btn"
                        ) { cost -> onUpgradePart(baseCar.id, UpgradePart.SUSPENSION, cost) }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    title: String,
    level: Int,
    owned: Boolean,
    coins: Int,
    statFraction: Float,
    accent: Color,
    isAr: Boolean,
    testTag: String,
    onUpgrade: (Int) -> Unit
) {
    val nextCost = level * 150
    val maxed = level >= 3
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                Text("Lv.$level/3", style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { statFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = CockpitSurfaceVariant
            )
        }

        OutlinedButton(
            onClick = { onUpgrade(nextCost) },
            enabled = owned && !maxed && coins >= nextCost,
            border = BorderStroke(1.dp, if (maxed) EmeraldPass else accent),
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = when {
                    maxed -> if (isAr) "أقصى" else "MAX"
                    !owned -> if (isAr) "اشترِ أولاً" else "Locked"
                    else -> "$nextCost"
                },
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
