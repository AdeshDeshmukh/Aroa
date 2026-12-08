package com.aroa.app.ui.splash

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ArchRiseMotionTest {
    @Test
    fun `launch exit starts with the original mark and ends clear`() {
        assertEquals(1f, launchMarkAlpha(0f))
        assertTrue(launchMarkAlpha(0.5f) in 0.01f..0.99f)
        assertEquals(0f, launchMarkAlpha(1f))
    }

    @Test
    fun `the mark never reappears once it starts fading`() {
        val frames = (0..20).map { launchMarkAlpha(it / 20f) }
        assertTrue(frames.zipWithNext().all { (first, next) -> next <= first })
    }
}
