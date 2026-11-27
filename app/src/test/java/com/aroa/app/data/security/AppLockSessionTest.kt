package com.aroa.app.data.security

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppLockSessionTest {
    @Test
    fun `protected screens wait for the lock preference`() {
        val confirmed = AppLockSession(authenticating = true).finishAuthentication(true)
        assertFalse(AppLockSession().canShowApp(null))
        assertFalse(confirmed.canShowApp(null))
        assertTrue(AppLockSession().canShowApp(false))
    }

    @Test
    fun `enabled lock requires a successful pending authentication`() {
        val locked = AppLockSession()
        val pending = locked.copy(authenticating = true)

        assertFalse(locked.canShowApp(true))
        assertFalse(pending.canShowApp(true))
        assertFalse(locked.finishAuthentication(true).canShowApp(true))
        assertFalse(pending.finishAuthentication(false).canShowApp(true))
        assertTrue(pending.finishAuthentication(true).canShowApp(true))
    }

    @Test
    fun `a result after relocking cannot open protected screens`() {
        val pending = AppLockSession(authenticating = true)
        val relocked = pending.finishAuthentication(true).reset()

        assertFalse(relocked.finishAuthentication(true).canShowApp(true))
    }

    @Test
    fun `normal backgrounding expires only beyond the grace period`() {
        val unlocked = AppLockSession(authenticated = true)
        val stoppedAt = requireNotNull(unlocked.backgroundTimestamp(1_000))

        assertFalse(unlocked.shouldRelock(stoppedAt, 31_000))
        assertTrue(unlocked.shouldRelock(stoppedAt, 31_001))
    }

    @Test
    fun `a credential prompt never starts the background grace timer`() {
        val pending = AppLockSession(authenticating = true)

        assertNull(pending.backgroundTimestamp(1_000))
        assertFalse(pending.shouldRelock(1_000, 31_001))
        assertTrue(pending.finishAuthentication(true).canShowApp(true))
    }
}
