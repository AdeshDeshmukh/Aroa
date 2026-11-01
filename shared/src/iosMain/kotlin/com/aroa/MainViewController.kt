package com.aroa

import androidx.compose.ui.window.ComposeUIViewController
import com.aroa.ui.IosAppRoot
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController {
    IosAppRoot()
}
