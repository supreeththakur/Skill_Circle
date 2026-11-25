package com.skillcircle

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val container = document.getElementById("ComposeTarget") ?: document.body ?: return
    ComposeViewport(container) {
        SkillCircleApp()
    }
}
