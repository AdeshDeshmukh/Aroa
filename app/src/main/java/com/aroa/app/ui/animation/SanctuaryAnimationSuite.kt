package com.aroa.app.ui.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.ui.theme.AroaRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SanctuaryTab(val title: String, val emoji: String) {
    HEARTH("Hearth", "☕"),
    LUNAR("Lunar", "🌙"),
    COMPANION("Companion", "🧸"),
    SLEEPY_CAT("Sleepy Cat", "🐱")
}

@Composable
fun SanctuaryAnimationCard(
    modifier: Modifier = Modifier,
    initialTab: SanctuaryTab = SanctuaryTab.SLEEPY_CAT
) {
    var selectedTab by remember { mutableStateOf(initialTab) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Somatic Sanctuary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Calming cycle rhythms & companions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AroaRose.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Breathing 4-7-8",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AroaRose,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Tabs Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SanctuaryTab.values().forEach { tab ->
                    val isSelected = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) AroaRose else Color.Transparent
                            )
                            .clickable { selectedTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${tab.emoji} ${tab.title}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animation Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFAF7F8),
                                Color(0xFFF4ECEE)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                    label = "SanctuaryAnimationTransition"
                ) { target ->
                    when (target) {
                        SanctuaryTab.HEARTH -> HearthAnimation()
                        SanctuaryTab.LUNAR -> LunarAnimation()
                        SanctuaryTab.COMPANION -> CompanionAnimation()
                        SanctuaryTab.SLEEPY_CAT -> SleepyCatAnimation()
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Caption / Psychological Grounding Tip
            Text(
                text = when (selectedTab) {
                    SanctuaryTab.HEARTH -> "Somatic Warmth: Aromatic chamomile steam in 4-second cycles to soothe visceral cramping."
                    SanctuaryTab.LUNAR -> "Circalunar Calm: Reflective water ripples matching biological 28-day rhythms."
                    SanctuaryTab.COMPANION -> "Gentle Joy: Aroa Petal in cozy knitwear holding space for daily rejuvenation."
                    SanctuaryTab.SLEEPY_CAT -> "Cramp Relief: Purring calico kitten cuddling a warm hot-water bottle to ease pelvic tension."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 1. THE COZY CERAMIC HEARTH (Steaming Chamomile Cup & Warm Radiance)
// ---------------------------------------------------------------------------
@Composable
fun HearthAnimation() {
    val transition = rememberInfiniteTransition(label = "HearthTransition")
    val steamOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "SteamMovement"
    )
    val heatPulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "HeatPulse"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 15f

        // Warm Radiant Glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF7C59F).copy(alpha = 0.65f),
                    Color(0xFFE27B88).copy(alpha = 0.2f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = 90f * heatPulse
            ),
            radius = 90f * heatPulse,
            center = Offset(cx, cy)
        )

        // Rising Steam Trails
        for (i in 0..2) {
            val phase = (steamOffset + i * 0.33f) % 1f
            val steamY = cy - 40f - (phase * 55f)
            val steamAlpha = (sin(phase * PI.toFloat())).coerceIn(0f, 1f) * 0.75f
            val waveX = cx + (sin(phase * 4f * PI.toFloat() + i) * 12f) - 10f + (i * 10f)

            drawCircle(
                color = Color(0xFFC49BBD).copy(alpha = steamAlpha),
                radius = 3.5f + (phase * 5f),
                center = Offset(waveX, steamY)
            )
        }

        // Saucer
        drawOval(
            color = Color(0xFFE4D3D0),
            topLeft = Offset(cx - 52f, cy + 28f),
            size = Size(104f, 20f)
        )
        drawOval(
            color = Color(0xFFFDF3EB),
            topLeft = Offset(cx - 46f, cy + 26f),
            size = Size(92f, 16f)
        )

        // Ceramic Mug
        val mugPath = Path().apply {
            moveTo(cx - 32f, cy - 25f)
            lineTo(cx - 26f, cy + 25f)
            quadraticBezierTo(cx, cy + 32f, cx + 26f, cy + 25f)
            lineTo(cx + 32f, cy - 25f)
            close()
        }
        drawPath(mugPath, Brush.verticalGradient(listOf(Color(0xFFFFF9F5), Color(0xFFEBDDD7))))
        drawPath(mugPath, Color(0xFFD4BEB8), style = Stroke(width = 2.5f))

        // Mug Handle
        val handlePath = Path().apply {
            moveTo(cx + 28f, cy - 10f)
            cubicTo(cx + 52f, cy - 10f, cx + 52f, cy + 18f, cx + 24f, cy + 18f)
        }
        drawPath(handlePath, Color(0xFFD4BEB8), style = Stroke(width = 4.5f, cap = StrokeCap.Round))

        // Tea Liquid Surface & Dried Chamomile Blossom
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFC98B68), Color(0xFF9C5A38))),
            topLeft = Offset(cx - 28f, cy - 30f),
            size = Size(56f, 14f)
        )
        drawCircle(color = Color(0xFFF5C04A), radius = 4f, center = Offset(cx - 4f, cy - 23f))
        drawCircle(color = Color(0xFFE27B88), radius = 2f, center = Offset(cx + 6f, cy - 22f))
    }
}

// ---------------------------------------------------------------------------
// 2. THE CIRCALUNAR TIDE (Pearl Crescent Moon & Calming Ripple Pools)
// ---------------------------------------------------------------------------
@Composable
fun LunarAnimation() {
    val transition = rememberInfiniteTransition(label = "LunarTransition")
    val moonPulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "MoonPulse"
    )
    val rippleProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "RippleProgress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val moonY = size.height / 2f - 24f
        val waterY = size.height / 2f + 48f

        // Moon Aura Halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF5E4).copy(alpha = 0.85f),
                    Color(0xFFF7C59F).copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = Offset(cx, moonY),
                radius = 55f * moonPulse
            ),
            radius = 55f * moonPulse,
            center = Offset(cx, moonY)
        )

        // Crescent Moon
        drawCircle(
            color = Color(0xFFFCE9D8),
            radius = 28f * moonPulse,
            center = Offset(cx, moonY)
        )
        drawCircle(
            color = Color(0xFFFAF7F8),
            radius = 25f * moonPulse,
            center = Offset(cx + 9f, moonY - 5f)
        )

        // Water Reflection Horizon
        drawLine(
            color = Color(0xFFE27B88).copy(alpha = 0.3f),
            start = Offset(cx - 90f, waterY),
            end = Offset(cx + 90f, waterY),
            strokeWidth = 1.5f
        )

        // Concentric Breathing Water Ripples
        for (i in 0..2) {
            val progress = (rippleProgress + i * 0.33f) % 1f
            val rx = 20f + (progress * 75f)
            val ry = 5f + (progress * 18f)
            val alpha = (1f - progress).coerceIn(0f, 1f) * 0.7f

            drawOval(
                color = when (i) {
                    0 -> AroaRose.copy(alpha = alpha)
                    1 -> Color(0xFF9E829C).copy(alpha = alpha)
                    else -> Color(0xFF85B79D).copy(alpha = alpha)
                },
                topLeft = Offset(cx - rx, waterY + 6f - ry),
                size = Size(rx * 2, ry * 2),
                style = Stroke(width = 1.8f)
            )
        }

        // Floating Starlight Sparkles
        drawCircle(color = Color(0xFFF7C59F), radius = 2.5f, center = Offset(cx - 55f, moonY - 15f))
        drawCircle(color = Color(0xFFE27B88), radius = 2f, center = Offset(cx + 62f, moonY - 10f))
    }
}

// ---------------------------------------------------------------------------
// 3. AROA PETAL COMPANION (Squishy Mascot in Oversized Cozy Knit)
// ---------------------------------------------------------------------------
@Composable
fun CompanionAnimation() {
    val transition = rememberInfiniteTransition(label = "CompanionTransition")
    val bounceY by transition.animateFloat(
        initialValue = 0f,
        targetValue = -12f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "SquishBounce"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 10f + bounceY

        // Shadow on Floor
        drawOval(
            color = Color(0x1A000000),
            topLeft = Offset(cx - 38f, size.height / 2f + 52f),
            size = Size(76f, 14f)
        )

        // Chubby Petal Body
        val bodyPath = Path().apply {
            moveTo(cx, cy - 50f)
            cubicTo(cx + 42f, cy - 35f, cx + 48f, cy + 25f, cx, cy + 42f)
            cubicTo(cx - 48f, cy + 25f, cx - 42f, cy - 35f, cx, cy - 50f)
            close()
        }
        drawPath(bodyPath, Brush.verticalGradient(listOf(Color(0xFFFFD6DD), Color(0xFFF4A2B0))))

        // Sprout on Head
        val sproutPath = Path().apply {
            moveTo(cx, cy - 48f)
            quadraticBezierTo(cx - 10f, cy - 65f, cx - 18f, cy - 60f)
            quadraticBezierTo(cx - 10f, cy - 54f, cx, cy - 48f)
            quadraticBezierTo(cx + 10f, cy - 68f, cx + 18f, cy - 62f)
            quadraticBezierTo(cx + 10f, cy - 54f, cx, cy - 48f)
        }
        drawPath(sproutPath, Color(0xFF85B79D))

        // Cozy Sweater/Blanket wrap
        val sweaterPath = Path().apply {
            moveTo(cx - 40f, cy + 6f)
            quadraticBezierTo(cx, cy + 20f, cx + 40f, cy + 6f)
            cubicTo(cx + 44f, cy + 36f, cx + 25f, cy + 44f, cx, cy + 44f)
            cubicTo(cx - 25f, cy + 44f, cx - 44f, cy + 36f, cx - 40f, cy + 6f)
            close()
        }
        drawPath(sweaterPath, Brush.verticalGradient(listOf(Color(0xFFE8F4EC), Color(0xFFC5DFD0))))
        drawPath(sweaterPath, Color(0xFF9BBFA9), style = Stroke(width = 1.5f))

        // Blushing Cheeks
        drawOval(color = Color(0xFFE25B71).copy(alpha = 0.55f), topLeft = Offset(cx - 28f, cy - 4f), size = Size(12f, 7f))
        drawOval(color = Color(0xFFE25B71).copy(alpha = 0.55f), topLeft = Offset(cx + 16f, cy - 4f), size = Size(12f, 7f))

        // Big Anime Eyes with White Glisten
        drawOval(color = Color(0xFF2C1930), topLeft = Offset(cx - 20f, cy - 14f), size = Size(8f, 12f))
        drawCircle(color = Color.White, radius = 2.2f, center = Offset(cx - 18f, cy - 12f))

        drawOval(color = Color(0xFF2C1930), topLeft = Offset(cx + 12f, cy - 14f), size = Size(8f, 12f))
        drawCircle(color = Color.White, radius = 2.2f, center = Offset(cx + 14f, cy - 12f))

        // Sweet Smile
        val mouthPath = Path().apply {
            moveTo(cx - 4f, cy + 2f)
            quadraticBezierTo(cx, cy + 6f, cx + 4f, cy + 2f)
        }
        drawPath(mouthPath, Color(0xFF2C1930), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------------------
// 4. THE PURRING SLEEPY CAT & HOT-WATER BOTTLE (Cramp Relief & Somatic Comfort)
// ---------------------------------------------------------------------------
@Composable
fun SleepyCatAnimation() {
    val transition = rememberInfiniteTransition(label = "SleepyCatTransition")
    val breatheScale by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "CatBreathing"
    )
    val tailAngle by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "TailSwish"
    )
    val bottleWarmth by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "BottleWarmth"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 14f

        // Soft Fleece Bed Cushion
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFFDEEF0), Color(0xFFF2D7DC))),
            topLeft = Offset(cx - 72f, cy + 18f),
            size = Size(144f, 36f)
        )
        drawOval(
            color = Color(0xFFE8CCD2),
            topLeft = Offset(cx - 72f, cy + 18f),
            size = Size(144f, 36f),
            style = Stroke(width = 1.5f)
        )

        // Swishing Cat Tail in Back
        val tailPath = Path().apply {
            moveTo(cx + 42f, cy + 10f)
            quadraticBezierTo(cx + 70f + tailAngle, cy + 2f, cx + 65f + tailAngle, cy - 14f)
        }
        drawPath(tailPath, Color(0xFFF4D3BC), style = Stroke(width = 9f, cap = StrokeCap.Round))

        // Curled Calico Dough-ball Body
        val bodyWidth = 98f * breatheScale
        val bodyHeight = 58f * breatheScale
        drawOval(
            brush = Brush.horizontalGradient(listOf(Color(0xFFFFFDF9), Color(0xFFF9E8DC))),
            topLeft = Offset(cx - (bodyWidth / 2f) + 8f, cy - (bodyHeight / 2f) + 2f),
            size = Size(bodyWidth, bodyHeight)
        )

        // Peach Spot on Back
        drawOval(
            color = Color(0xFFF7C59F).copy(alpha = 0.8f),
            topLeft = Offset(cx + 12f, cy - 22f),
            size = Size(28f, 22f)
        )

        // Sleeping Head
        val headCx = cx - 30f
        val headCy = cy - 4f
        drawCircle(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFFDF9), Color(0xFFF9E8DC))),
            radius = 24f,
            center = Offset(headCx, headCy)
        )

        // Left & Right Cat Ears with Pink Inside
        val leftEar = Path().apply {
            moveTo(headCx - 16f, headCy - 16f)
            lineTo(headCx - 24f, headCy - 34f)
            lineTo(headCx - 5f, headCy - 22f)
            close()
        }
        drawPath(leftEar, Color(0xFFF9E8DC))
        val leftEarInner = Path().apply {
            moveTo(headCx - 14f, headCy - 18f)
            lineTo(headCx - 20f, headCy - 30f)
            lineTo(headCx - 7f, headCy - 22f)
            close()
        }
        drawPath(leftEarInner, Color(0xFFFFBCC6))

        val rightEar = Path().apply {
            moveTo(headCx + 6f, headCy - 22f)
            lineTo(headCx + 18f, headCy - 34f)
            lineTo(headCx + 22f, headCy - 16f)
            close()
        }
        drawPath(rightEar, Color(0xFFF9E8DC))
        val rightEarInner = Path().apply {
            moveTo(headCx + 8f, headCy - 22f)
            lineTo(headCx + 16f, headCy - 30f)
            lineTo(headCx + 19f, headCy - 18f)
            close()
        }
        drawPath(rightEarInner, Color(0xFFFFBCC6))

        // Sleeping Happy Eyes (^ . ^)
        val leftEye = Path().apply {
            moveTo(headCx - 15f, headCy + 1f)
            quadraticBezierTo(headCx - 10f, headCy - 6f, headCx - 5f, headCy + 1f)
        }
        drawPath(leftEye, Color(0xFF5C3B43), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

        val rightEye = Path().apply {
            moveTo(headCx + 2f, headCy + 1f)
            quadraticBezierTo(headCx + 7f, headCy - 6f, headCx + 12f, headCy + 1f)
        }
        drawPath(rightEye, Color(0xFF5C3B43), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

        // Tiny Nose & Smile
        drawCircle(color = Color(0xFFE25B71), radius = 2f, center = Offset(headCx - 1.5f, headCy + 6f))
        val mouth = Path().apply {
            moveTo(headCx - 4f, headCy + 9f)
            quadraticBezierTo(headCx - 1.5f, headCy + 12f, headCx + 1f, headCy + 9f)
        }
        drawPath(mouth, Color(0xFF5C3B43), style = Stroke(width = 1.6f, cap = StrokeCap.Round))

        // Blushing Cheeks
        drawCircle(color = Color(0xFFFF99A8).copy(alpha = 0.65f), radius = 4f, center = Offset(headCx - 15f, headCy + 7f))
        drawCircle(color = Color(0xFFFF99A8).copy(alpha = 0.65f), radius = 4f, center = Offset(headCx + 12f, headCy + 7f))

        // Cute Pastel-Pink Rubber Hot-Water Bottle Hugged by Tummy
        val bottleX = cx + 2f
        val bottleY = cy - 6f
        // Warm bottle glow
        drawCircle(
            color = Color(0xFFE27B88).copy(alpha = 0.25f * bottleWarmth),
            radius = 26f,
            center = Offset(bottleX + 16f, bottleY + 16f)
        )
        // Bottle stopper
        drawRoundRect(
            color = Color(0xFFD64860),
            topLeft = Offset(bottleX + 11f, bottleY - 6f),
            size = Size(10f, 7f),
            cornerRadius = CornerRadius(2f)
        )
        // Bottle body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFF99A8), Color(0xFFE25B71))),
            topLeft = Offset(bottleX, bottleY),
            size = Size(32f, 30f),
            cornerRadius = CornerRadius(9f)
        )
        // White heart on bottle
        val bottleHeart = Path().apply {
            moveTo(bottleX + 16f, bottleY + 11f)
            cubicTo(bottleX + 11f, bottleY + 6f, bottleX + 6f, bottleY + 14f, bottleX + 16f, bottleY + 22f)
            cubicTo(bottleX + 26f, bottleY + 14f, bottleX + 21f, bottleY + 6f, bottleX + 16f, bottleY + 11f)
            close()
        }
        drawPath(bottleHeart, Color.White.copy(alpha = 0.85f))

        // Kitten Paws Hugging the Bottle
        drawOval(
            color = Color(0xFFFFFDF9),
            topLeft = Offset(bottleX - 7f, bottleY + 12f),
            size = Size(11f, 8f)
        )
        drawOval(
            color = Color(0xFFE6D3C8),
            topLeft = Offset(bottleX - 7f, bottleY + 12f),
            size = Size(11f, 8f),
            style = Stroke(width = 1f)
        )

        drawOval(
            color = Color(0xFFFFFDF9),
            topLeft = Offset(bottleX + 26f, bottleY + 13f),
            size = Size(11f, 8f)
        )
        drawOval(
            color = Color(0xFFE6D3C8),
            topLeft = Offset(bottleX + 26f, bottleY + 13f),
            size = Size(11f, 8f),
            style = Stroke(width = 1f)
        )

        // Gentle Purr Sparkle
        drawCircle(color = Color(0xFFFFBCC6), radius = 2.5f, center = Offset(cx - 52f, cy - 25f))
        drawCircle(color = Color(0xFFF7C59F), radius = 2f, center = Offset(cx + 56f, cy - 20f))
    }
}

