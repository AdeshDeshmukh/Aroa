package com.aroa.app.data.security

internal data class AppLockSession(
    val authenticated: Boolean = false,
    val authenticating: Boolean = false
) {
    fun canShowApp(lockEnabled: Boolean?): Boolean =
        lockEnabled == false || (lockEnabled == true && authenticated)

    fun finishAuthentication(success: Boolean): AppLockSession =
        if (authenticating) AppLockSession(authenticated = success) else this

    fun backgroundTimestamp(now: Long): Long? = if (authenticating) null else now

    fun shouldRelock(backgroundSince: Long, now: Long): Boolean =
        !authenticating && now - backgroundSince > BACKGROUND_GRACE_MILLIS

    fun reset(): AppLockSession = AppLockSession()

    private companion object {
        const val BACKGROUND_GRACE_MILLIS = 30_000L
    }
}
