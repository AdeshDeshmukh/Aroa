package com.aroa.app.ui.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.R
import kotlinx.coroutines.delay

@Composable
fun CycleCeremonyOverlay(
    ceremonyType: CeremonyType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hapticManager: SomaticHapticManager = org.koin.compose.koinInject()
) {
    // Play somatic haptic and auto-dismiss after 4.2 seconds
    LaunchedEffect(ceremonyType) {
        if (ceremonyType == CeremonyType.PERIOD_START) {
            hapticManager.playHeartbeat()
        } else {
            hapticManager.playGentleBloom()
        }
        delay(4200)
        onDismiss()
    }

    // Ripple wave animation
    val rippleScale = remember { Animatable(0.4f) }
    val rippleAlpha = remember { Animatable(0.9f) }

    LaunchedEffect(Unit) {
        rippleScale.animateTo(
            targetValue = 1.6f,
            animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        rippleAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
        )
    }

    // Breathing pulse
    val infiniteTransition = rememberInfiniteTransition(label = "ceremony_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Palette per ceremony
    val isStart = ceremonyType == CeremonyType.PERIOD_START
    val primaryColor = if (isStart) Color(0xFFE2738A) else Color(0xFFE08D79)
    val containerColor = if (isStart) Color(0xFF2B161B) else Color(0xFF261821)
    val accentGradient = if (isStart) {
        listOf(Color(0xFFE2738A).copy(alpha = 0.45f), Color(0xFF3E1620).copy(alpha = 0.85f))
    } else {
        listOf(Color(0xFFF7C59F).copy(alpha = 0.45f), Color(0xFF2A1C29).copy(alpha = 0.85f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer Expanding Thermal Ripple Wave
        Box(
            modifier = Modifier
                .size(280.dp)
                .scale(rippleScale.value)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = rippleAlpha.value * 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Main Somatic Sanctuary Card
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Petal Emblem with Breathing Glow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(110.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(accentGradient)
                            )
                    )

                    Icon(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Petal Drop",
                        tint = Color.Unspecified,
                        modifier = Modifier
                            .size(76.dp)
                            .scale(pulseScale)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title
                Text(
                    text = if (isStart) "New Cycle Reset" else "Menstrual Phase Complete",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Subtitle
                Text(
                    text = if (isStart) {
                        "Your period has begun. Flow is your body's innate renewal mechanism. Give yourself permission to slow down."
                    } else {
                        "Bleeding concluded. Entering your Follicular Renewal Phase. Your energy and neuroplasticity are ascending."
                    },
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Somatic Guidance Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = primaryColor.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (isStart) "🍵 Warmth • Hydration • Soft Rest" else "✨ Lightness • Focus • Rising Vitality",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Soft Dismiss Button
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(44.dp)
                ) {
                    Text(
                        text = if (isStart) "Enter Sanctuary" else "Continue Forward",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

