package dev.carlostorres.media.tracks

/** Points at one track inside [androidx.media3.common.Tracks]: group index and track index. */
data class TrackId(val groupIndex: Int, val trackIndex: Int)

enum class TrackKind { AUDIO, TEXT }

/** A UI-ready track, free of Media3 types so screens and previews stay simple. */
data class TrackOption(
    val id: TrackId,
    val kind: TrackKind,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
)
