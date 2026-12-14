# Media3 TV Showcase

A small Android streaming player with a **phone app** and an **Android TV app** that share one playback module. It is built on **Jetpack Media3 (ExoPlayer)** and **Compose for TV**.

It focuses on the parts of a streaming app that are easy to get wrong:

- HLS and DASH manifests, including live.
- Choosing audio and subtitle tracks.
- Widevine DRM.
- Decoder differences between devices.
- D-pad focus on a TV.
- Accessibility.

## What it covers

| Area | Where | What it does |
|---|---|---|
| HLS / DASH / live | `core-media/catalog` | Public test streams: multi-language HLS and DASH, Apple's fMP4 reference stream with CEA-608 captions, and a DASH-IF live simulator. Each `MediaItem` sets its MIME type explicitly. |
| Audio & subtitle tracks | `core-media/tracks` | Maps Media3 `Tracks` to plain UI models. Changes tracks through `TrackSelectionParameters` overrides, so changing audio keeps the subtitle choice. Unsupported tracks are hidden. Labels come from the language, in the user's locale, with 5.1 / CC / Forced / Audio description marked. |
| Accessibility defaults | `PlayerFactory` | Prefers the device language for audio. Subtitle language, role and style follow the system caption settings. |
| Widevine DRM | `CatalogItem.toMediaItem()` | Sets `DrmConfiguration` with a licence URI and maps DRM errors to clear messages. |
| Live | `PlayerViewModel` | Recovers from `BEHIND_LIVE_WINDOW` by jumping to the live edge. Shows a LIVE badge, and seeking is disabled. |
| Device fragmentation | `FallbackMediaCodecSelector` | Media3's decoder fallback only covers decoder *initialisation*. When a hardware decoder fails *mid-stream*, the app blocks that decoder for the current item and retries on the next one. This came from a real failure: the emulator's `c2.goldfish.h264.decoder` failed on the HLS stream, and playback now recovers on the software decoder. |
| Observability | `PlaybackLogger`, `StructuredAnalyticsListener` | Structured `key=value` events: player errors, load errors, format switches, dropped frames and decoder blocks. It's a `fun interface`, so Crashlytics or Sentry can be plugged in. |
| MediaSession | `PlayerViewModel` | A `MediaSession` connects the player to TV remotes, headsets and Google Assistant. |
| Shared mobile/TV code | `:core-media` | The ViewModel, track logic, error mapping and video surface are written once. Each app only has its own UI. |
| Compose for TV | `:app-tv` | TV-specific UI; details in [TV UX](#tv-ux) below. |
| Phone UI | `:app-mobile` | Material 3 UI. Track pickers use bottom sheets with `selectable(role = RadioButton)` rows. Errors are announced via a live region, and the slider has a spoken position. |
| Tests & CI | `core-media/src/test`, `.github/workflows/ci.yml` | 16 JVM unit tests for track mapping, labelling and selection, with no Robolectric. CI runs tests, lint and both APK builds on every push. |

## Modules

```
:core-media   Media3 player, tracks, DRM, error mapping, logging, shared VideoSurface (Android library)
:app-mobile   Phone app (Compose Material 3)
:app-tv       Android TV app (Compose for TV)
```

Each app talks to `PlayerViewModel` through a single `StateFlow<PlayerUiState>`. Every user action, such as play, seek or selecting a track, is a ViewModel function call.

## TV UX

- **Browse:** The hero area describes whichever card is focused. Shelves are `LazyRow`s with `focusRestorer()`. When you leave the player, focus returns to the card you opened.
- **Overscan:** Content keeps 48 dp / 27 dp from the edges. The padding is inside each row, so a focused card's scale-up isn't clipped.
- **Remote, controls hidden:** Left/Right seek 10 s, Centre toggles play/pause, Up/Down show the controls.
- **Remote, controls shown:** Normal D-pad focus between buttons. Controls auto-hide after 5 s while playing.
- **Back:** Closes the track panel first, then the controls, then the player.
- **Subtitles:** Lifted above the controls while they're showing, so they are never covered.
- **Manifest:** Uses `LEANBACK_LAUNCHER`, a 16:9 banner, and `touchscreen required=false`, so Play Store shows the app on TVs.

## Run it

Requirements: Android Studio with SDK 37, and JDK 17 or newer.

```bash
./gradlew testDebugUnitTest lintDebug
./gradlew :app-mobile:installDebug   # phone or emulator
./gradlew :app-tv:installDebug       # Android TV device or TV emulator
```

The Widevine stream needs a device with Widevine. Most emulators report `ERROR_CODE_DRM_SYSTEM_ERROR`, and the app shows that as a clear error.

## Stack

Kotlin 2.4, AGP 9.5 with built-in Kotlin, Compose BOM 2026.09, Media3 1.11.1 (ExoPlayer, HLS, DASH, UI, Session), tv-material 1.1, lifecycle 2.11 and Gradle version catalogs.

## Next steps

- **Background playback:** a `MediaSessionService`, for audio-only and picture-in-picture.
- **Google Cast:** a `CastPlayer` that hands off playback with the same track choices.
- **Offline downloads:** `DownloadManager` with Widevine offline licences.
- **Startup and scrolling performance:** Baseline Profiles and a Macrobenchmark covering TV browse and the start of playback.
- **TV UI tests:** Compose UI tests for D-pad focus paths on TV.
- **Bitrate control:** a quality picker, and capping resolution to the display or to data-saver settings.

## Test content

All streams are public test assets from Google (Shaka and Widevine test media), Apple and DASH-IF. They are used only to exercise playback.

## License

Apache 2.0
