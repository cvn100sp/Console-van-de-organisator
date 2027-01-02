package com.android.consolevandeorganisator

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() {
    InventoryStorage.initialize()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Console van de organisator"
        ) {
            App()
        }
    }
}
