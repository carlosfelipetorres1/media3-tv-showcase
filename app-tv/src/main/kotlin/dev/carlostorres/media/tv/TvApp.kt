package dev.carlostorres.media.tv

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import dev.carlostorres.media.catalog.SampleCatalog
import dev.carlostorres.media.player.PlayerViewModel

@Composable
fun TvApp(viewModel: PlayerViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Remembered so focus goes back to the card the viewer came from, not the first card.
    var lastPlayedId by rememberSaveable { mutableStateOf<String?>(null) }

    // tv-material Surface sets the content colour, so Text is readable on the dark theme.
    Surface(
        modifier = Modifier.fillMaxSize(),
        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        if (state.item == null) {
            BrowseScreen(
                items = SampleCatalog.items,
                initiallyFocusedId = lastPlayedId,
                onPlay = { item ->
                    lastPlayedId = item.id
                    viewModel.play(item)
                },
            )
        } else {
            TvPlayerScreen(
                state = state,
                player = viewModel.player,
                onExit = viewModel::stop,
                onTogglePlay = viewModel::togglePlayPause,
                onSeekBy = viewModel::seekBy,
                onRetry = viewModel::retry,
                onSelectTrack = viewModel::selectTrack,
                onSubtitlesOff = viewModel::disableSubtitles,
            )
        }
    }
}
