package com.ottix.app.feature.live

import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.media3.ui.DefaultTimeBar
import androidx.media3.ui.PlayerView
import androidx.media3.ui.R as MediaUiR

/**
 * Aplica colores al layout estándar de Media3 [PlayerView] para alinearlos con Material 3
 * y evitar la **línea de progreso roja** por defecto del time bar (played/scrubber).
 *
 * [PlayerView] a veces infla el controlador más tarde o anida la [DefaultTimeBar] de forma que
 * `findViewById(exo_progress)` falla; por eso se recorre el árbol y se reaplica al mostrar controles.
 */
object OttPlayerViewTheme {

    private class Media3ThemeColors(
        var played: Int,
        var scrub: Int,
        var buffered: Int,
        var unplayed: Int,
        var label: Int,
    )

    fun applyToPlayerView(
        view: PlayerView,
        playedColor: Color,
        scrubberAndIcons: Color = Color.White,
        bufferedColor: Color = Color.White.copy(alpha = 0.45f),
        unplayedColor: Color = Color.White.copy(alpha = 0.22f),
        labelColor: Color = Color.White.copy(alpha = 0.92f),
    ) {
        val played = playedColor.toArgb()
        val scrub = scrubberAndIcons.toArgb()
        val buf = bufferedColor.toArgb()
        val unplayed = unplayedColor.toArgb()
        val label = labelColor.toArgb()

        @Suppress("UNCHECKED_CAST")
        var holder = view.getTag(R.id.ott_media3_theme_colors) as? Media3ThemeColors
        if (holder == null) {
            holder = Media3ThemeColors(played, scrub, buf, unplayed, label)
            view.setTag(R.id.ott_media3_theme_colors, holder)
            view.setControllerVisibilityListener(
                object : PlayerView.ControllerVisibilityListener {
                    override fun onVisibilityChanged(visibility: Int) {
                        val h = view.getTag(R.id.ott_media3_theme_colors) as? Media3ThemeColors
                        if (h != null) {
                            view.post { paintPlayerView(view, h) }
                        }
                    }
                },
            )
        } else {
            holder.played = played
            holder.scrub = scrub
            holder.buffered = buf
            holder.unplayed = unplayed
            holder.label = label
        }

        paintPlayerView(view, holder)
        view.post { paintPlayerView(view, holder) }
    }

    private fun paintPlayerView(view: PlayerView, c: Media3ThemeColors) {
        collectDefaultTimeBars(view).forEach { bar -> applyTimeBarColors(bar, c) }

        val tint = ColorStateList.valueOf(c.scrub)
        mediaUiControlIds.forEach { id ->
            view.findViewById<ImageButton>(id)?.imageTintList = tint
        }

        listOf(
            MediaUiR.id.exo_position,
            MediaUiR.id.exo_duration,
        ).forEach { id ->
            view.findViewById<TextView>(id)?.setTextColor(c.label)
        }
    }

    private fun applyTimeBarColors(bar: DefaultTimeBar, c: Media3ThemeColors) {
        bar.setPlayedColor(c.played)
        bar.setScrubberColor(c.scrub)
        bar.setBufferedColor(c.buffered)
        bar.setUnplayedColor(c.unplayed)
        bar.setAdMarkerColor(c.played)
        bar.setPlayedAdMarkerColor(c.played)
    }

    private fun collectDefaultTimeBars(root: View): List<DefaultTimeBar> {
        val out = ArrayList<DefaultTimeBar>(2)
        if (root is DefaultTimeBar) {
            out.add(root)
            return out
        }
        if (root !is ViewGroup) return out
        root.findViewById<DefaultTimeBar>(MediaUiR.id.exo_progress)?.let { out.add(it) }
        walkViews(root) { child ->
            if (child is DefaultTimeBar && !out.contains(child)) {
                out.add(child)
            }
        }
        return out
    }

    private fun walkViews(group: ViewGroup, onChild: (View) -> Unit) {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            onChild(child)
            if (child is ViewGroup) walkViews(child, onChild)
        }
    }

    private val mediaUiControlIds: IntArray =
        intArrayOf(
            MediaUiR.id.exo_play_pause,
            MediaUiR.id.exo_prev,
            MediaUiR.id.exo_next,
            MediaUiR.id.exo_rew,
            MediaUiR.id.exo_ffwd,
            MediaUiR.id.exo_shuffle,
            MediaUiR.id.exo_repeat_toggle,
            MediaUiR.id.exo_subtitle,
            MediaUiR.id.exo_settings,
            MediaUiR.id.exo_vr,
            MediaUiR.id.exo_fullscreen,
        )
}
