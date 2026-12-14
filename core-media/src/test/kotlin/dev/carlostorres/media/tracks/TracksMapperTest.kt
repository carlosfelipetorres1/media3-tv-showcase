package dev.carlostorres.media.tracks

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TracksMapperTest {

    private val english = audio("en", channels = 2)
    private val english51 = audio("en", channels = 6)
    private val german = audio("de", channels = 2)
    private val danishSubs = text("da")
    private val englishSubs = text("en")

    private val tracks = Tracks(
        listOf(
            group(video(), selected = true),
            group(english, selected = true),
            group(english51),
            group(german),
            group(danishSubs),
            group(englishSubs, selected = true),
        ),
    )

    @Test
    fun `maps only the requested track type`() {
        val audio = TracksMapper.options(tracks, TrackKind.AUDIO, Locale.ENGLISH)
        val text = TracksMapper.options(tracks, TrackKind.TEXT, Locale.ENGLISH)

        assertEquals(listOf("English", "English (5.1)", "German"), audio.map { it.label })
        assertEquals(listOf("Danish", "English"), text.map { it.label })
    }

    @Test
    fun `keeps group and track indices so a choice maps back to the player`() {
        val german = TracksMapper.options(tracks, TrackKind.AUDIO, Locale.ENGLISH).single { it.language == "de" }
        assertEquals(TrackId(groupIndex = 3, trackIndex = 0), german.id)
    }

    @Test
    fun `reports the selected track`() {
        val text = TracksMapper.options(tracks, TrackKind.TEXT, Locale.ENGLISH)
        assertTrue(text.single { it.language == "en" }.isSelected)
        assertFalse(text.single { it.language == "da" }.isSelected)
    }

    @Test
    fun `labels follow the display locale`() {
        val audio = TracksMapper.options(tracks, TrackKind.AUDIO, Locale.forLanguageTag("da"))
        assertEquals("Tysk", audio.single { it.language == "de" }.label)
    }

    @Test
    fun `hides tracks the device cannot decode`() {
        val unsupported = Tracks(listOf(group(audio("fr", 2), supported = false), group(german)))
        val audio = TracksMapper.options(unsupported, TrackKind.AUDIO, Locale.ENGLISH)
        assertEquals(listOf("German"), audio.map { it.label })
    }

    @Test
    fun `numbers duplicate labels`() {
        val duplicates = Tracks(listOf(group(audio("en", 2)), group(audio("en", 2))))
        val audio = TracksMapper.options(duplicates, TrackKind.AUDIO, Locale.ENGLISH)
        assertEquals(listOf("English 1", "English 2"), audio.map { it.label })
    }

    @Test
    fun `selecting a subtitle re-enables text and overrides only that type`() {
        val start = TracksMapper.disableText(TrackSelectionParameters.DEFAULT)
        val params = TracksMapper.select(start, tracks, TrackId(groupIndex = 4, trackIndex = 0))

        assertFalse(C.TRACK_TYPE_TEXT in params.disabledTrackTypes)
        val override = params.overrides.values.single()
        assertEquals(C.TRACK_TYPE_TEXT, override.type)
        assertEquals("da", override.mediaTrackGroup.getFormat(0).language)
    }

    @Test
    fun `selecting audio keeps the subtitle choice`() {
        val withSubs = TracksMapper.select(TrackSelectionParameters.DEFAULT, tracks, TrackId(4, 0))
        val params = TracksMapper.select(withSubs, tracks, TrackId(3, 0))

        assertEquals(setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_TEXT), params.overrides.values.map { it.type }.toSet())
    }

    @Test
    fun `turning subtitles off clears the text override`() {
        val withSubs = TracksMapper.select(TrackSelectionParameters.DEFAULT, tracks, TrackId(4, 0))
        val params = TracksMapper.disableText(withSubs)

        assertTrue(C.TRACK_TYPE_TEXT in params.disabledTrackTypes)
        assertTrue(params.overrides.values.none { it.type == C.TRACK_TYPE_TEXT })
    }

    @Test
    fun `an unknown group leaves parameters unchanged`() {
        val params = TracksMapper.select(TrackSelectionParameters.DEFAULT, tracks, TrackId(99, 0))
        assertEquals(TrackSelectionParameters.DEFAULT, params)
    }

    private fun video() = Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).setHeight(1080).build()

    private fun audio(language: String, channels: Int) = Format.Builder()
        .setSampleMimeType(MimeTypes.AUDIO_AAC)
        .setLanguage(language)
        .setChannelCount(channels)
        .build()

    private fun text(language: String) = Format.Builder()
        .setSampleMimeType(MimeTypes.TEXT_VTT)
        .setLanguage(language)
        .build()

    private fun group(format: Format, selected: Boolean = false, supported: Boolean = true) = Tracks.Group(
        TrackGroup(format),
        /* adaptiveSupported = */ false,
        intArrayOf(if (supported) C.FORMAT_HANDLED else C.FORMAT_UNSUPPORTED_SUBTYPE),
        booleanArrayOf(selected),
    )
}
