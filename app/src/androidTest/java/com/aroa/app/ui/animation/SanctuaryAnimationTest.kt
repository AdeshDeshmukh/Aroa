package com.aroa.app.ui.animation

import android.graphics.BitmapFactory
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SanctuaryAnimationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun thePackagedArtworkDecodesAndContainsEveryFrame() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        for (scene in SanctuaryScene.entries) {
            val bitmap = requireNotNull(BitmapFactory.decodeResource(resources, scene.artwork))
            try {
                assertEquals(scene.name, SANCTUARY_FRAME_WIDTH * SANCTUARY_ATLAS_COLUMNS, bitmap.width)
                assertEquals(
                    scene.name,
                    SANCTUARY_FRAME_HEIGHT * (SANCTUARY_FRAME_COUNT / SANCTUARY_ATLAS_COLUMNS),
                    bitmap.height
                )
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test
    fun eachCategoryOpensTheChosenCharacter() {
        compose.setContent { SanctuaryAnimationCard() }
        compose.onNodeWithText("Pocket Penguin").assertDoesNotExist()

        compose.onNodeWithText("Explore Sanctuary").performClick()
        compose.onNodeWithText("Pocket Penguin").assertExists()
        awaitArtwork()
        compose.onNodeWithText("Lunar").performClick()
        compose.onNodeWithText("Star Stitch").assertExists()
        awaitArtwork()
        compose.onNodeWithText("Companion").performClick()
        compose.onNodeWithText("Dumpling Twins").assertExists()
        awaitArtwork()
        compose.onNodeWithText("Sleep").performClick()
        compose.onNodeWithText("Cloud Yawn").assertExists()
        awaitArtwork()
    }

    private fun awaitArtwork() {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithTag("sanctuary-artwork").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
