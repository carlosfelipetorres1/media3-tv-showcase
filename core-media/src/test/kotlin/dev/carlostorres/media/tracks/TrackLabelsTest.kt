package dev.carlostorres.media.tracks

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TrackLabelsTest {

    @Test
    fun `prefers the language name over a generic manifest label`() {
        val format = Format.Builder().setLanguage("fr").setLabel("stream_7").build()
        assertEquals("French", TrackLabels.label(format, TrackKind.AUDIO, Locale.ENGLISH))
    }

    @Test
    fun `falls back to a meaningful manifest label when there is no language`() {
        val format = Format.Builder().setLabel("Director's commentary").build()
        assertEquals("Director's commentary", TrackLabels.label(format, TrackKind.AUDIO, Locale.ENGLISH))
    }

    @Test
    fun `marks closed captions and forced subtitles`() {
        val cc = Format.Builder()
            .setSampleMimeType(MimeTypes.APPLICATION_CEA608)
            .setLanguage("en")
            .setRoleFlags(C.ROLE_FLAG_CAPTION)
            .build()
        val forced = Format.Builder().setLanguage("da").setSelectionFlags(C.SELECTION_FLAG_FORCED).build()

        assertEquals("English (CC)", TrackLabels.label(cc, TrackKind.TEXT, Locale.ENGLISH))
        assertEquals("Danish (Forced)", TrackLabels.label(forced, TrackKind.TEXT, Locale.ENGLISH))
    }

    @Test
    fun `marks audio description tracks`() {
        val ad = Format.Builder().setLanguage("da").setRoleFlags(C.ROLE_FLAG_DESCRIBES_VIDEO).build()
        assertEquals("Danish (Audio description)", TrackLabels.label(ad, TrackKind.AUDIO, Locale.ENGLISH))
    }

    @Test
    fun `undetermined language with no label is unknown`() {
        val format = Format.Builder().setLanguage(C.LANGUAGE_UNDETERMINED).build()
        assertEquals("Unknown", TrackLabels.label(format, TrackKind.TEXT, Locale.ENGLISH))
    }
}
