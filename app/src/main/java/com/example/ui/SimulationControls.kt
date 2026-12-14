package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.AppLanguage
import com.example.domain.ControlElementId
import com.example.domain.ControlPlacement
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CrimsonViolation
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun HoldPedalButton(
    label: String,
    accent: Color,
    width: Dp,
    height: Dp,
    testTag: String,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) accent.copy(alpha = 0.42f) else CockpitSlate.copy(alpha = 0.78f))
            .border(2.dp, if (pressed) accent else CockpitBorder, RoundedCornerShape(14.dp))
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val stillDown = event.changes.any { it.id == down.id && it.pressed }
                            if (!stillDown) break
                        }
                    } finally {
                        pressed = false
                        onPressChanged(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .width(width * 0.55f)
                        .height(3.dp)
                        .background(if (pressed) Color.White else accent.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) Color.White else accent
            )
        }
    }
}

@Composable
fun VirtualSteeringWheel(
    steeringValue: Float,
    modifier: Modifier = Modifier,
    onSteeringChange: (Float) -> Unit
) {
    var wheelAngleDeg by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(144.dp)
            .testTag("virtual_steering_wheel")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    var prevAngle = atan2(down.position.y - center.y, down.position.x - center.x)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val curAngle = atan2(change.position.y - center.y, change.position.x - center.x)
                            var delta = (curAngle - prevAngle) * 180f / PI.toFloat()
                            if (delta > 180f) delta -= 360f
                            if (delta < -180f) delta += 360f
                            prevAngle = curAngle
                            wheelAngleDeg = (wheelAngleDeg + delta).coerceIn(-160f, 160f)
                            onSteeringChange((wheelAngleDeg / 140f).coerceIn(-1f, 1f))
                        }
                    } finally {
                        wheelAngleDeg = 0f
                        onSteeringChange(0f)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val displayDeg = wheelAngleDeg.takeIf { it != 0f } ?: (steeringValue * 140f)
        Canvas(
            modifier = Modifier
                .size(136.dp)
                .graphicsLayer { rotationZ = displayDeg }
        ) {
            val radius = size.minDimension * 0.44f
            val c = Offset(size.width / 2f, size.height / 2f)
            // Outer grip rim
            drawCircle(color = Color(0xFF1E293B), radius = radius, center = c, style = Stroke(width = 22f))
            drawCircle(color = CyanTelemetry, radius = radius, center = c, style = Stroke(width = 4f))
            // Top center alignment stripe
            drawLine(
                color = AmberSignal,
                start = Offset(c.x, c.y - radius - 9f),
                end = Offset(c.x, c.y - radius + 9f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
            // 3 spokes
            for (deg in listOf(90f, 200f, 340f)) {
                val rad = deg * PI.toFloat() / 180f
                drawLine(
                    color = Color(0xFF475569),
                    start = c,
                    end = Offset(c.x + cos(rad) * radius, c.y + sin(rad) * radius),
                    strokeWidth = 14f,
                    cap = StrokeCap.Round
                )
            }
            // Center hub
            drawCircle(color = Color(0xFF0F172A), radius = 24f, center = c)
            drawCircle(color = CyanTelemetry, radius = 24f, center = c, style = Stroke(width = 3f))
        }
    }
}

@Composable
fun MiniNavigationRadar(
    playerX: Float,
    playerZ: Float,
    playerHeadingRad: Float,
    targetX: Float,
    targetZ: Float,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(86.dp)
            .clip(CircleShape)
            .background(CockpitObsidian.copy(alpha = 0.82f))
            .border(1.5.dp, CyanTelemetry.copy(alpha = 0.6f), CircleShape)
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f
        drawCircle(color = CockpitBorder, radius = r, center = c, style = Stroke(1.5f))
        drawCircle(color = CockpitBorder.copy(alpha = 0.5f), radius = r * 0.5f, center = c, style = Stroke(1f))

        // Target dot relative to player heading
        if (targetX != 0f || targetZ != 0f) {
            val dx = targetX - playerX
            val dz = targetZ - playerZ
            val cosH = cos(playerHeadingRad)
            val sinH = sin(playerHeadingRad)
            // Transform world delta into player local space (up = forward)
            val localX = dx * cosH + dz * sinH
            val localY = -dx * sinH + dz * cosH
            val dist = sqrt(localX * localX + localY * localY).coerceAtLeast(0.1f)
            val clampedDist = (dist / 85f).coerceAtMost(1f) * r
            val tx = c.x + (localX / dist) * clampedDist
            val ty = c.y + (localY / dist) * clampedDist
            drawCircle(color = EmeraldPass, radius = 7f, center = Offset(tx, ty))
        }

        // Player center arrow
        drawCircle(color = CyanTelemetry, radius = 5.5f, center = c)
        drawLine(
            color = AmberSignal,
            start = c,
            end = Offset(c.x, c.y - 14f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ControlCustomizerDialog(
    language: AppLanguage,
    layouts: Map<ControlElementId, ControlPlacement>,
    onSavePlacement: (ControlPlacement) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    var selectedId by remember { mutableStateOf(ControlElementId.STEERING) }
    var menuExpanded by remember { mutableStateOf(false) }

    val current = layouts[selectedId] ?: ControlPlacement(selectedId, 0f, 0f, 1.0f, 0.90f)
    var offX by remember(selectedId, layouts) { mutableFloatStateOf(current.offsetXFraction) }
    var offY by remember(selectedId, layouts) { mutableFloatStateOf(current.offsetYFraction) }
    var scale by remember(selectedId, layouts) { mutableFloatStateOf(current.scale) }
    var alpha by remember(selectedId, layouts) { mutableFloatStateOf(current.alpha) }

    fun elementLabel(id: ControlElementId): String = when (id) {
        ControlElementId.STEERING -> if (isAr) "التوجيه (المقود / الأسهم)" else "Steering Wheel / Arrows"
        ControlElementId.THROTTLE -> if (isAr) "دواسة الوقود" else "Throttle Pedal"
        ControlElementId.BRAKE -> if (isAr) "دواسة الفرامل" else "Brake Pedal"
        ControlElementId.CLUTCH -> if (isAr) "دواسة القابض (الكلتش)" else "Clutch Pedal"
        ControlElementId.GEAR_PANEL -> if (isAr) "ناقل الحركة (القير)" else "Gear Selector"
        ControlElementId.HANDBRAKE -> if (isAr) "فرامل اليد" else "Handbrake"
        ControlElementId.IGNITION -> if (isAr) "زر تشغيل المحرك" else "Engine Start/Stop"
        ControlElementId.INDICATORS -> if (isAr) "الإشارات الجانبية" else "Turn Indicators"
        ControlElementId.LIGHTS_WIPERS -> if (isAr) "المصابيح والمساحات" else "Lights & Wipers"
        ControlElementId.CAMERA_BTN -> if (isAr) "زر الكاميرا" else "Camera Switch"
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CockpitSlate),
            border = BorderStroke(1.dp, CyanTelemetry),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) "تخصيص مواقع وحجم وشفافية الأزرار" else "Customize Controls Position, Size & Opacity",
                    style = MaterialTheme.typography.titleLarge,
                    color = CyanTelemetry
                )

                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(elementLabel(selectedId))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        ControlElementId.entries.forEach { id ->
                            DropdownMenuItem(
                                text = { Text(elementLabel(id)) },
                                onClick = {
                                    selectedId = id
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(if (isAr) "الإزاحة الأفقية: ${(offX * 100).toInt()}%" else "Horizontal Offset: ${(offX * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = offX, onValueChange = { offX = it }, valueRange = -0.18f..0.18f)

                Text(if (isAr) "الإزاحة العمودية: ${(offY * 100).toInt()}%" else "Vertical Offset: ${(offY * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = offY, onValueChange = { offY = it }, valueRange = -0.18f..0.18f)

                Text(if (isAr) "الحجم: ${(scale * 100).toInt()}%" else "Scale: ${(scale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.70f..1.40f)

                Text(if (isAr) "الشفافية: ${(alpha * 100).toInt()}%" else "Opacity: ${(alpha * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.30f..1.00f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onResetAll()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isAr) "إعادة الضبط" else "Reset", color = CrimsonViolation)
                    }
                    Button(
                        onClick = {
                            onSavePlacement(
                                ControlPlacement(
                                    id = selectedId,
                                    offsetXFraction = offX,
                                    offsetYFraction = offY,
                                    scale = scale,
                                    alpha = alpha
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPass, contentColor = CockpitObsidian),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isAr) "حفظ التخصيص" else "Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
