package dev.carlostorres.media.tracks

import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import java.util.Locale

/** Pure functions between Media3's track model and [TrackOption]; unit-tested on the JVM. */
object TracksMapper {

    fun options(tracks: Tracks, kind: TrackKind, displayLocale: Locale = Locale.getDefault()): List<TrackOption> {
        val type = kind.toC()
        return tracks.groups.flatMapIndexed { groupIndex, group ->
            if (group.type != type) return@flatMapIndexed emptyList()
            (0 until group.length)
                // Hide tracks the device cannot decode (for example E-AC-3 on some TVs).
                .filter { group.isTrackSupported(it) }
                .map { trackIndex ->
                    val format = group.getTrackFormat(trackIndex)
                    TrackOption(
                        id = TrackId(groupIndex, trackIndex),
                        kind = kind,
                        label = TrackLabels.label(format, kind, displayLocale),
                        language = format.language,
                        isSelected = group.isTrackSelected(trackIndex),
                    )
                }
        }.disambiguate()
    }

    /** Selects one track and keeps every other choice the user made. */
    fun select(params: TrackSelectionParameters, tracks: Tracks, id: TrackId): TrackSelectionParameters {
        val group = tracks.groups.getOrNull(id.groupIndex) ?: return params
        require(id.trackIndex in 0 until group.length) { "No track ${id.trackIndex} in group ${id.groupIndex}" }
        return params.buildUpon()
            .setTrackTypeDisabled(group.type, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, id.trackIndex))
            .build()
    }

    /** Turns subtitles off. A null choice in the picker maps here. */
    fun disableText(params: TrackSelectionParameters): TrackSelectionParameters =
        params.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()

    private fun TrackKind.toC(): Int = when (this) {
        TrackKind.AUDIO -> C.TRACK_TYPE_AUDIO
        TrackKind.TEXT -> C.TRACK_TYPE_TEXT
    }

    /** Two tracks called "English" are not useful in a picker: number the duplicates. */
    private fun List<TrackOption>.disambiguate(): List<TrackOption> {
        val counts = groupingBy { it.label }.eachCount()
        val seen = mutableMapOf<String, Int>()
        return map { option ->
            if (counts.getValue(option.label) == 1) {
                option
            } else {
                val n = (seen[option.label] ?: 0) + 1
                seen[option.label] = n
                option.copy(label = "${option.label} $n")
            }
        }
    }
}
