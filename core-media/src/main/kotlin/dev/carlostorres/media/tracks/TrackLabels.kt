package dev.carlostorres.media.tracks

import androidx.media3.common.C
import androidx.media3.common.Format
import java.util.Locale

/**
 * Builds human-readable track names. Manifests often carry useless labels such as
 * "stream_5", so the language name is preferred and qualifiers are appended.
 */
object TrackLabels {

    fun label(format: Format, kind: TrackKind, displayLocale: Locale = Locale.getDefault()): String {
        val language = languageName(format.language, displayLocale)
        val base = language ?: format.label?.takeUnless { it.isGenericLabel() } ?: "Unknown"
        val qualifiers = buildList {
            if (kind == TrackKind.AUDIO) channelLabel(format.channelCount)?.let(::add)
            if (kind == TrackKind.TEXT) {
                if (format.roleFlags and C.ROLE_FLAG_CAPTION != 0 ||
                    format.roleFlags and C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND != 0
                ) {
                    add("CC")
                }
                if (format.selectionFlags and C.SELECTION_FLAG_FORCED != 0) add("Forced")
            }
            if (format.roleFlags and C.ROLE_FLAG_DESCRIBES_VIDEO != 0) add("Audio description")
        }
        return if (qualifiers.isEmpty()) base else "$base (${qualifiers.joinToString(", ")})"
    }

    private fun languageName(tag: String?, displayLocale: Locale): String? {
        if (tag.isNullOrBlank() || tag == C.LANGUAGE_UNDETERMINED) return null
        val locale = Locale.forLanguageTag(tag)
        val name = locale.getDisplayName(displayLocale)
        return name.takeIf { it.isNotBlank() && it != tag }
            ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(displayLocale) else it.toString() }
    }

    private fun channelLabel(channels: Int): String? = when (channels) {
        Format.NO_VALUE, 1, 2 -> null
        6 -> "5.1"
        8 -> "7.1"
        else -> "$channels ch"
    }

    private fun String.isGenericLabel(): Boolean = matches(Regex("""(?i)(stream|track)[_\s-]?\d+"""))
}
