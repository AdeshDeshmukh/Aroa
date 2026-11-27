package com.aroa.app.data.security

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

internal class AppLockViewModel : ViewModel() {
    var session by mutableStateOf(AppLockSession())
    var lastBackgroundTimestamp: Long? = null
}
