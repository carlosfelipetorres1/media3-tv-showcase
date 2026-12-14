package dev.carlostorres.media.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.carlostorres.media.player.PlayerFactory
import dev.carlostorres.media.player.PlayerUiState
import dev.carlostorres.media.tracks.TrackId
import dev.carlostorres.media.tracks.TrackKind
import dev.carlostorres.media.tracks.TrackOption
import dev.carlostorres.media.ui.VideoSurface
import dev.carlostorres.media.ui.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerUiState,
    player: Player,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    onSelectTrack: (TrackId) -> Unit,
    onSubtitlesOff: () -> Unit,
) {
    var picker by remember { mutableStateOf<TrackKind?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.item?.title.orEmpty()) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                VideoSurface(player, Modifier.fillMaxSize())
                if (state.isBuffering) {
                    CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading" })
                }
                state.error?.let { error ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(16.dp)
                            // TalkBack announces the error as soon as it appears.
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(error.message, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        Text(error.codeName, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                    }
                }
            }

            Progress(state, onSeekTo)

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val seekSeconds = PlayerFactory.SEEK_INCREMENT_MS / 1000
                OutlinedButton(
                    onClick = { onSeekBy(-PlayerFactory.SEEK_INCREMENT_MS) },
                    enabled = !state.isLive,
                    modifier = Modifier.semantics { contentDescription = "Back $seekSeconds seconds" },
                ) { Text("−$seekSeconds s") }
                Button(onClick = onTogglePlay) { Text(if (state.isPlaying) "Pause" else "Play") }
                OutlinedButton(
                    onClick = { onSeekBy(PlayerFactory.SEEK_INCREMENT_MS) },
                    enabled = !state.isLive,
                    modifier = Modifier.semantics { contentDescription = "Forward $seekSeconds seconds" },
                ) { Text("+$seekSeconds s") }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val audio = state.audioTracks.firstOrNull { it.isSelected }?.label ?: "Default"
                val subtitles = state.textTracks.firstOrNull { it.isSelected }?.label ?: "Off"
                FilledTonalButton(
                    onClick = { picker = TrackKind.AUDIO },
                    enabled = state.audioTracks.size > 1,
                    modifier = Modifier.weight(1f),
                ) { Text("Audio: $audio") }
                FilledTonalButton(
                    onClick = { picker = TrackKind.TEXT },
                    enabled = state.textTracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("Subtitles: $subtitles") }
            }

            state.item?.let {
                Text(
                    it.description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }

    picker?.let { kind ->
        TrackPickerSheet(
            kind = kind,
            options = if (kind == TrackKind.AUDIO) state.audioTracks else state.textTracks,
            subtitlesOff = state.subtitlesOff,
            onSelect = { onSelectTrack(it); picker = null },
            onOff = { onSubtitlesOff(); picker = null },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun Progress(state: PlayerUiState, onSeekTo: (Long) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (state.isLive) {
            Text(
                "LIVE",
                color = MaterialTheme.colorScheme.onError,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.error, MaterialTheme.shapes.small)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            return@Column
        }
        var dragging by remember { mutableStateOf(false) }
        var dragValue by remember { mutableFloatStateOf(0f) }
        val duration = state.durationMs.coerceAtLeast(1)
        val value = if (dragging) dragValue else state.positionMs.toFloat() / duration
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = {
                onSeekTo((dragValue * duration).toLong())
                dragging = false
            },
            enabled = state.durationMs > 0,
            modifier = Modifier.semantics {
                contentDescription = "Playback position"
                stateDescription = "${formatTime(state.positionMs)} of ${formatTime(state.durationMs)}"
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelMedium)
            Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackPickerSheet(
    kind: TrackKind,
    options: List<TrackOption>,
    subtitlesOff: Boolean,
    onSelect: (TrackId) -> Unit,
    onOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            if (kind == TrackKind.AUDIO) "Audio" else "Subtitles",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(
            Modifier
                .selectableGroup()
                .navigationBarsPadding(),
        ) {
            if (kind == TrackKind.TEXT) {
                item { TrackRow(label = "Off", selected = subtitlesOff, onClick = onOff) }
            }
            items(options, key = { "${it.id.groupIndex}-${it.id.trackIndex}" }) { option ->
                TrackRow(label = option.label, selected = option.isSelected, onClick = { onSelect(option.id) })
            }
        }
    }
}

@Composable
private fun TrackRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            // The whole row is one radio button for TalkBack and has a 48dp+ touch target.
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}
