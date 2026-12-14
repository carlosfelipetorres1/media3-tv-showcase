package dev.carlostorres.media.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.carlostorres.media.catalog.SampleCatalog
import dev.carlostorres.media.player.PlayerViewModel

@Composable
fun MobileApp(viewModel: PlayerViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.item == null) {
        CatalogScreen(items = SampleCatalog.items, onPlay = viewModel::play)
    } else {
        BackHandler(onBack = viewModel::stop)
        PlayerScreen(
            state = state,
            player = viewModel.player,
            onBack = viewModel::stop,
            onTogglePlay = viewModel::togglePlayPause,
            onSeekBy = viewModel::seekBy,
            onSeekTo = { viewModel.player.seekTo(it) },
            onRetry = viewModel::retry,
            onSelectTrack = viewModel::selectTrack,
            onSubtitlesOff = viewModel::disableSubtitles,
        )
    }
}
