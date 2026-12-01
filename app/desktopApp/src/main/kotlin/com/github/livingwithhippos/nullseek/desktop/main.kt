package com.github.livingwithhippos.nullseek.desktop

import com.github.livingwithhippos.nullseek.platform.FileDialogParent
import com.github.livingwithhippos.nullseek.core.data.network.DohConfig
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.github.livingwithhippos.nullseek.BuildConfig
import com.github.livingwithhippos.nullseek.NullSeekDesktopApp
import com.github.livingwithhippos.nullseek.core.di.appModule
import com.github.livingwithhippos.nullseek.platform.BackDispatcher
import com.github.livingwithhippos.nullseek.resources.Res
import com.github.livingwithhippos.nullseek.resources.logo
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

/**
 * Sets the X11 WM_CLASS to "nullseek" so desktop environments match the window with
 * nullseek.desktop (StartupWMClass). Needs --add-opens java.desktop/sun.awt.X11=ALL-UNNAMED.
 */
private fun setLinuxWmClass() {
    runCatching {
        val toolkit = java.awt.Toolkit.getDefaultToolkit()
        if (toolkit.javaClass.name == "sun.awt.X11.XToolkit") {
            toolkit.javaClass.getDeclaredField("awtAppClassName").apply {
                isAccessible = true
                set(null, "nullseek")
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // name lookups wait for the DNS over HTTPS setting, read when the app starts
    DohConfig.expectSettings()
    setLinuxWmClass()
    application {
        val windowState = rememberWindowState(size = DpSize(1280.dp, 820.dp))
        // the app asks first when downloads are running, then calls exitApplication
        var closeRequested by remember { mutableStateOf(false) }
        Window(
            onCloseRequest = { closeRequested = true },
            title = "NullSeek",
            icon = painterResource(Res.drawable.logo),
            state = windowState,
            onPreviewKeyEvent = { event ->
                event.type == KeyEventType.KeyUp && event.key == Key.Escape && BackDispatcher.dispatch()
            },
        ) {
            window.minimumSize = java.awt.Dimension(800, 560)
            // the system file pickers open on top of this window
            FileDialogParent.window = window
            KoinApplication(configuration = koinConfiguration { modules(appModule(debug = BuildConfig.DEBUG)) }) {
                Box(
                    Modifier
                        .fillMaxSize()
                        // the "back" side button of the mouse
                        .onPointerEvent(PointerEventType.Release) { event ->
                            if (event.button == PointerButton.Back) BackDispatcher.dispatch()
                        },
                ) {
                    NullSeekDesktopApp(
                        closeRequested = closeRequested,
                        onCloseCancelled = { closeRequested = false },
                        onExit = ::exitApplication,
                    )
                }
            }
        }
    }
}
