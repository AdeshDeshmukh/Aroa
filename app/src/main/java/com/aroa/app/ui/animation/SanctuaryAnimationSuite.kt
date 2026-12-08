package com.aroa.app.ui.animation

import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Each artwork sheet contains six rows of six frames at 240 × 249 pixels.
internal const val SANCTUARY_ATLAS_COLUMNS = 6
internal const val SANCTUARY_FRAME_COUNT = 36
internal const val SANCTUARY_FRAME_WIDTH = 240
internal const val SANCTUARY_FRAME_HEIGHT = 249

internal enum class SanctuaryScene(
    @StringRes val category: Int,
    @StringRes val title: Int,
    @DrawableRes val artwork: Int,
    val durationMillis: Int
) {
    HEARTH(R.string.sanctuary_hearth, R.string.sanctuary_pocket_penguin, R.drawable.sanctuary_pocket_penguin, 5_100),
    LUNAR(R.string.sanctuary_lunar, R.string.sanctuary_star_stitch, R.drawable.sanctuary_star_stitch, 5_500),
    COMPANION(
        R.string.sanctuary_companion,
        R.string.sanctuary_dumpling_twins,
        R.drawable.sanctuary_dumpling_twins,
        4_500
    ),
    SLEEP(R.string.sanctuary_sleep, R.string.sanctuary_cloud_yawn, R.drawable.sanctuary_cloud_yawn, 6_500)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SanctuaryAnimationCard(modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var scene by rememberSaveable { mutableStateOf(SanctuaryScene.HEARTH) }

    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(if (expanded) R.string.sanctuary_hide else R.string.sanctuary_open),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
            if (expanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    SanctuaryScene.entries.forEach { option ->
                        FilterChip(
                            selected = scene == option,
                            onClick = { scene = option },
                            label = { Text(stringResource(option.category)) }
                        )
                    }
                }
                key(scene) { SanctuaryAnimation(scene) }
            }
        }
    }
}

@Composable
private fun SanctuaryAnimation(scene: SanctuaryScene) {
    val resources = LocalContext.current.resources
    val artwork by produceState<ImageBitmap?>(null, scene) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, scene.artwork, BitmapFactory.Options().apply {
                inScaled = false
            })?.asImageBitmap()
        }
    }
    val frame = remember { Animatable(0f) }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        frame.snapTo(0f)
        if (playing && ValueAnimator.areAnimatorsEnabled()) {
            frame.animateTo(SANCTUARY_FRAME_COUNT.toFloat(), tween(scene.durationMillis, easing = LinearEasing))
        }
        if (playing) {
            playing = false
        }
    }

    Text(stringResource(scene.title), style = MaterialTheme.typography.titleSmall)
    val sheet = artwork
    if (sheet != null) {
        Canvas(
            Modifier
                .widthIn(max = 220.dp)
                .fillMaxWidth()
                .aspectRatio(SANCTUARY_FRAME_WIDTH.toFloat() / SANCTUARY_FRAME_HEIGHT)
                .clip(RoundedCornerShape(16.dp))
                .testTag("sanctuary-artwork")
        ) {
            val current = frame.value.toInt() % SANCTUARY_FRAME_COUNT
            val blend = frame.value - frame.value.toInt()
            val destination = IntSize(size.width.roundToInt(), size.height.roundToInt())
            drawSanctuaryFrame(sheet, current, destination)
            if (blend > 0f) {
                drawSanctuaryFrame(sheet, (current + 1) % SANCTUARY_FRAME_COUNT, destination, blend)
            }
        }
        if (ValueAnimator.areAnimatorsEnabled()) {
            TextButton(onClick = { if (playing || ValueAnimator.areAnimatorsEnabled()) playing = !playing }) {
                Text(stringResource(if (playing) R.string.sanctuary_stop else R.string.sanctuary_play))
            }
        }
    }
}

private fun DrawScope.drawSanctuaryFrame(
    sheet: ImageBitmap,
    frame: Int,
    destination: IntSize,
    alpha: Float = 1f
) {
    drawImage(
        image = sheet,
        srcOffset = IntOffset(
            (frame % SANCTUARY_ATLAS_COLUMNS) * SANCTUARY_FRAME_WIDTH,
            (frame / SANCTUARY_ATLAS_COLUMNS) * SANCTUARY_FRAME_HEIGHT
        ),
        srcSize = IntSize(SANCTUARY_FRAME_WIDTH, SANCTUARY_FRAME_HEIGHT),
        dstSize = destination,
        alpha = alpha
    )
}
