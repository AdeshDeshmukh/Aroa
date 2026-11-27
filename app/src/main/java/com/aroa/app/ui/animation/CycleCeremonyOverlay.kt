package com.aroa.app.ui.animation

import android.provider.Settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val isStart = ceremonyType == CeremonyType.PERIOD_START
    val contentResolver = LocalContext.current.contentResolver
    var isContentVisible by remember { mutableStateOf(false) }

    // Somatic Haptic & Auto-Dismiss Lifespan
    LaunchedEffect(ceremonyType) {
        val hapticsEnabled = runCatching {
            Settings.System.getInt(contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 0) != 0
        }.getOrDefault(false)
        if (hapticsEnabled) {
            if (isStart) {
                hapticManager.playHeartbeat()
                delay(400)
                hapticManager.playDeepResetRipple()
            } else {
                hapticManager.playAscendingBloom()
            }
        }
        isContentVisible = true
        delay(4800)
        onDismiss()
    }

    // Breathing pulse for emblem
    val infiniteTransition = rememberInfiniteTransition(label = "ceremony_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Palette & Theme Tone
    val primaryColor = if (isStart) Color(0xFFE2738A) else Color(0xFFE08D79)
    val containerColor = if (isStart) Color(0xFF2B161B) else Color(0xFF261821)
    val accentGradient = if (isStart) {
        listOf(Color(0xFFE2738A).copy(alpha = 0.5f), Color(0xFF3E1620).copy(alpha = 0.9f))
    } else {
        listOf(Color(0xFFF7C59F).copy(alpha = 0.5f), Color(0xFF2A1C29).copy(alpha = 0.9f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isStart) 0.78f else 0.70f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        // Background Somatic Canvas Animation
        if (isStart) {
            // Thermal Water Ripple radiating across the screen
            MenstrualResetRipple(baseColor = primaryColor)
        } else {
            // Ascending Follicular Stardust Particles
            FollicularBloomCanvas()
        }

        // Slide-in Somatic Sanctuary Card
        AnimatedVisibility(
            visible = isContentVisible,
            enter = fadeIn(tween(400)) + slideInVertically(tween(500, easing = FastOutSlowInEasing)) { it / 4 },
            exit = fadeOut(tween(300)) + slideOutVertically(tween(400)) { it / 4 }
        ) {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 28.dp, vertical = 32.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Petal Emblem with Breathing Ambient Aura
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(112.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(accentGradient))
                        )

                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Aroa Emblem",
                            tint = Color.Unspecified,
                            modifier = Modifier
                                .size(80.dp)
                                .scale(pulseScale)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Ceremony Title
                    Text(
                        text = if (isStart) "New Cycle Reset" else "Follicular Renewal Phase",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Somatic Message
                    Text(
                        text = if (isStart) {
                            "Your period has begun. Flow is your body's innate renewal mechanism. Give yourself radical permission to slow down and rest."
                        } else {
                            "Bleeding concluded. Entering Follicular Renewal. Your natural mental focus, verbal fluency, and energy are ascending."
                        },
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Somatic Guidance Pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = primaryColor.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = if (isStart) "🍵 Warmth • Hydration • Soft Rest" else "✨ Lightness • Focus • Rising Vitality",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Soft Dismiss Button
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        modifier = Modifier
                            .fillMaxWidth(0.80f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = if (isStart) "Enter Sanctuary" else "Continue Forward",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
