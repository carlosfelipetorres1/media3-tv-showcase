package dev.carlostorres.media.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.tv.material3.Button
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.carlostorres.media.player.PlayerFactory
import dev.carlostorres.media.player.PlayerUiState
import dev.carlostorres.media.tracks.TrackId
import dev.carlostorres.media.tracks.TrackKind
import dev.carlostorres.media.ui.VideoSurface
import dev.carlostorres.media.ui.formatTime
import kotlinx.coroutines.delay

private const val CONTROLS_TIMEOUT_MS = 5_000L

/**
 * Full-screen TV player.
 *
 * Remote behaviour:
 * - Controls hidden: Left/Right seek 10 s, Centre toggles play/pause, Up/Down show controls.
 * - Controls shown: normal D-pad focus between buttons; they hide after 5 s without input.
 * - Back closes the track panel, then the controls, then leaves the player.
 */
@Composable
fun TvPlayerScreen(
    state: PlayerUiState,
    player: Player,
    onExit: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onRetry: () -> Unit,
    onSelectTrack: (TrackId) -> Unit,
    onSubtitlesOff: () -> Unit,
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var panel by remember { mutableStateOf<TrackKind?>(null) }
    var lastInput by remember { mutableLongStateOf(0L) }

    val rootFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }

    // Auto-hide while playing; keep controls up when paused, in a panel or on error.
    LaunchedEffect(controlsVisible, panel, lastInput, state.isPlaying, state.error) {
        if (controlsVisible && panel == null && state.isPlaying && state.error == null) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }
    LaunchedEffect(controlsVisible, panel, state.error) {
        when {
            state.error != null -> retryFocus.requestFocus()
            panel != null -> Unit // the panel focuses its own selected row
            controlsVisible -> playFocus.requestFocus()
            else -> rootFocus.requestFocus()
        }
    }

    BackHandler {
        when {
            panel != null -> panel = null
            controlsVisible && state.error == null -> controlsVisible = false
            else -> onExit()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                lastInput = System.nanoTime()
                if (controlsVisible || state.error != null) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { onSeekBy(-PlayerFactory.SEEK_INCREMENT_MS); true }
                    Key.DirectionRight -> { onSeekBy(PlayerFactory.SEEK_INCREMENT_MS); true }
                    Key.DirectionCenter, Key.Enter -> { onTogglePlay(); controlsVisible = true; true }
                    Key.DirectionUp, Key.DirectionDown -> { controlsVisible = true; true }
                    else -> false
                }
            }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        VideoSurface(
            player = player,
            modifier = Modifier.fillMaxSize(),
            subtitleBottomPaddingFraction = if (controlsVisible) 0.38f else 0.08f,
        )

        AnimatedVisibility(
            visible = controlsVisible && state.error == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Controls(
                state = state,
                playFocus = playFocus,
                onTogglePlay = onTogglePlay,
                onSeekBy = onSeekBy,
                onOpenPanel = { panel = it },
            )
        }

        AnimatedVisibility(
            visible = panel != null,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            panel?.let { kind ->
                TrackPanel(
                    kind = kind,
                    state = state,
                    onSelect = { onSelectTrack(it); panel = null },
                    onOff = { onSubtitlesOff(); panel = null },
                )
            }
        }

        state.error?.let { error ->
            Column(
                Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(error.message, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(error.codeName, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onRetry, modifier = Modifier.focusRequester(retryFocus)) { Text("Try again") }
                    Button(onClick = onExit) { Text("Back") }
                }
            }
        }
    }
}

@Composable
private fun Controls(
    state: PlayerUiState,
    playFocus: FocusRequester,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onOpenPanel: (TrackKind) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
            .padding(horizontal = 48.dp, vertical = 27.dp),
    ) {
        Text(state.item?.title.orEmpty(), style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(Modifier.height(16.dp))
        if (state.isLive) {
            Text(
                "LIVE",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier
                    .background(Color(0xFFDC2626), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        } else {
            ProgressBar(state.positionMs, state.durationMs)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(state.positionMs), color = Color.White)
                Text(formatTime(state.durationMs), color = Color.White)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val seekSeconds = PlayerFactory.SEEK_INCREMENT_MS / 1000
            Button(onClick = { onSeekBy(-PlayerFactory.SEEK_INCREMENT_MS) }, enabled = !state.isLive) {
                Text("−$seekSeconds s")
            }
            Button(onClick = onTogglePlay, modifier = Modifier.focusRequester(playFocus)) {
                Text(if (state.isPlaying) "Pause" else "Play")
            }
            Button(onClick = { onSeekBy(PlayerFactory.SEEK_INCREMENT_MS) }, enabled = !state.isLive) {
                Text("+$seekSeconds s")
            }
            Spacer(Modifier.width(24.dp))
            val audio = state.audioTracks.firstOrNull { it.isSelected }?.label ?: "Default"
            val subtitles = state.textTracks.firstOrNull { it.isSelected }?.label ?: "Off"
            Button(onClick = { onOpenPanel(TrackKind.AUDIO) }, enabled = state.audioTracks.size > 1) {
                Text("Audio · $audio")
            }
            Button(onClick = { onOpenPanel(TrackKind.TEXT) }, enabled = state.textTracks.isNotEmpty()) {
                Text("Subtitles · $subtitles")
            }
        }
    }
}

@Composable
private fun ProgressBar(positionMs: Long, durationMs: Long) {
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(3.dp)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .background(Color.White, RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
private fun TrackPanel(
    kind: TrackKind,
    state: PlayerUiState,
    onSelect: (TrackId) -> Unit,
    onOff: () -> Unit,
) {
    val options = if (kind == TrackKind.AUDIO) state.audioTracks else state.textTracks
    // Row 0 is "Off" for subtitles; focus starts on whatever is selected now.
    val offset = if (kind == TrackKind.TEXT) 1 else 0
    val selectedRow = options.indexOfFirst { it.isSelected }.let { if (it >= 0) it + offset else 0 }
    val selectedFocus = remember(kind) { FocusRequester() }
    LaunchedEffect(kind) { selectedFocus.requestFocus() }

    Column(
        Modifier
            .fillMaxHeight()
            .width(380.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 27.dp, horizontal = 24.dp),
    ) {
        Text(if (kind == TrackKind.AUDIO) "Audio" else "Subtitles", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (kind == TrackKind.TEXT) {
                item(key = "off") {
                    ListItem(
                        selected = state.subtitlesOff,
                        onClick = onOff,
                        headlineContent = { Text("Off") },
                        modifier = if (selectedRow == 0) Modifier.focusRequester(selectedFocus) else Modifier,
                    )
                }
            }
            itemsIndexed(options, key = { _, o -> "${o.id.groupIndex}-${o.id.trackIndex}" }) { index, option ->
                ListItem(
                    selected = option.isSelected,
                    onClick = { onSelect(option.id) },
                    headlineContent = { Text(option.label) },
                    modifier = if (index + offset == selectedRow) Modifier.focusRequester(selectedFocus) else Modifier,
                )
            }
        }
    }
}
