package dev.carlostorres.media.ui

import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView

/**
 * Video and subtitle rendering, shared by phone and TV. Controls are drawn in Compose by
 * each app, so PlayerView's own controller is turned off.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: Player,
    modifier: Modifier = Modifier,
    // Raise subtitles while on-screen controls are showing so they are never covered.
    subtitleBottomPaddingFraction: Float = SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                keepScreenOn = true
                // Subtitle style follows the user's system caption preferences.
                subtitleView?.setUserDefaultStyle()
                subtitleView?.setUserDefaultTextSize()
                this.player = player
            }
        },
        update = {
            it.player = player
            it.subtitleView?.setBottomPaddingFraction(subtitleBottomPaddingFraction)
        },
        onRelease = { it.player = null },
    )
}
