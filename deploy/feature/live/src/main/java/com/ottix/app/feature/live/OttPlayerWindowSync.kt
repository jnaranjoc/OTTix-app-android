package com.ottix.app.feature.live

import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Sincroniza orientación e inmersivo con el reproductor (p. ej. pestaña Live).
 *
 * Origen del bug corregido: un [DisposableEffect] con claves `(immersive, landscape)` ejecutaba
 * `onDispose` al pasar a fullscreen y restauraba portrait **antes** de aplicar landscape.
 * Aquí: [SideEffect] aplica el estado actual en cada recomposición y un único
 * [DisposableEffect](Unit) solo restaura al **salir** del composable por completo.
 */
@Composable
fun OttPlayerWindowSync(
    immersive: Boolean,
    landscape: Boolean,
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity ?: return

    DisposableEffect(Unit) {
        onDispose {
            val window = activity.window
            val decor = window.decorView
            val controller = WindowCompat.getInsetsController(window, decor)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }

    SideEffect {
        val window = activity.window
        val decor = window.decorView
        val controller = WindowCompat.getInsetsController(window, decor)

        activity.requestedOrientation =
            if (landscape) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }

        if (immersive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }
}
