package dev.carlostorres.media.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.carlostorres.media.catalog.CatalogItem

/** Overscan-safe horizontal margin: TVs can crop up to ~5% of each edge. */
private val OverscanH = 48.dp

private data class Shelf(val title: String, val items: List<CatalogItem>)

/**
 * Browse screen built for a 10-foot UI and a D-pad: a hero area that describes the
 * focused card, shelves that scroll horizontally, and focus restored when returning.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun BrowseScreen(items: List<CatalogItem>, initiallyFocusedId: String?, onPlay: (CatalogItem) -> Unit) {
    val shelves = remember(items) {
        listOf(
            Shelf("On demand", items.filterNot { it.isLive }),
            Shelf("Live", items.filter { it.isLive }),
        ).filter { it.items.isNotEmpty() }
    }
    val target = items.firstOrNull { it.id == initiallyFocusedId } ?: items.first()
    var focused by remember { mutableStateOf(target) }
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { initialFocus.requestFocus() }

    Column(Modifier.fillMaxSize()) {
        Hero(focused)
        LazyColumn(
            contentPadding = PaddingValues(bottom = 27.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(shelves, key = { it.title }) { shelf ->
                Column {
                    Text(shelf.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = OverscanH))
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        // Re-entering a shelf from above or below lands on the card last focused in it.
                        modifier = Modifier.focusRestorer(),
                        // Padding inside the row, not around it, so a focused card's scale-up
                        // isn't clipped at the screen edge.
                        contentPadding = PaddingValues(horizontal = OverscanH, vertical = 8.dp),
                    ) {
                        items(shelf.items, key = { it.id }) { item ->
                            CatalogCard(
                                item = item,
                                colors = gradientFor(items.indexOf(item)),
                                modifier = Modifier
                                    .then(if (item.id == target.id) Modifier.focusRequester(initialFocus) else Modifier)
                                    .onFocusChanged { if (it.isFocused) focused = item },
                                onClick = { onPlay(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(item: CatalogItem) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = OverscanH, end = OverscanH, top = 27.dp, bottom = 16.dp),
    ) {
        Text(item.title, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            item.description,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(0.6f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            item.features.joinToString("  ·  ") { it.label },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CatalogCard(item: CatalogItem, colors: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.width(260.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.BottomStart,
        ) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/** No artwork in the public test streams, so each card gets its own gradient. */
private fun gradientFor(index: Int): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF1E3A8A), Color(0xFF2563EB)),
        listOf(Color(0xFF7C2D12), Color(0xFFEA580C)),
        listOf(Color(0xFF14532D), Color(0xFF16A34A)),
        listOf(Color(0xFF581C87), Color(0xFF9333EA)),
        listOf(Color(0xFF7F1D1D), Color(0xFFDC2626)),
    )
    return palettes[Math.floorMod(index, palettes.size)]
}
