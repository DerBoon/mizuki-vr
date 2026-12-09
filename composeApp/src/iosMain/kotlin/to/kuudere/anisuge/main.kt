package com.r3ap3redit.anisurgex

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

@Suppress("unused")
fun MainViewController(): UIViewController = ComposeUIViewController {
    App(onAppExit = { })
}
