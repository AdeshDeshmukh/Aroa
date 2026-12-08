package com.aroa.app.ui.splash

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ArchRiseMotionTest {
    @Test
    fun `the arch rises before the dot and wordmark appear`() {
        val first = archRiseFrame(0f)
        val rising = archRiseFrame(0.35f)
        assertEquals(1f, first.launcherAlpha)
        assertEquals(0f, rising.launcherAlpha)
        assertEquals(0f, first.reveal)
        assertEquals(0f, first.dotAlpha)
        assertTrue(rising.reveal in 0f..1f && rising.reveal > 0f)
        assertEquals(0f, rising.dotAlpha)
        assertEquals(0f, rising.titleAlpha)
    }

    @Test
    fun `the finished mark is readable before the handoff and fades away`() {
        val settled = archRiseFrame(0.80f)
        assertEquals(1f, settled.reveal)
        assertEquals(1f, settled.dotAlpha)
        assertEquals(1f, settled.titleAlpha)
        assertEquals(1f, settled.screenAlpha)
        assertEquals(0f, archRiseFrame(1f).screenAlpha)
    }
}
