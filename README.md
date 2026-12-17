# Miglycal TV

Android TV adaptation of [Miglycal](https://github.com/kwelfoz/miglycal), based on the original 1.2.8-preview codebase.

## Current port work

- Original Miglycal Compose interface and local artist / album screens.
- TV landscape launcher entry and D-pad focus feedback.
- OLED-black palette with four fixed accents: moss green, mustard yellow, burgundy red and sea blue.
- SAF tree access for USB drives and SD cards.
- Recursive media browsing for common audio and video formats.
- SMB folder browsing and an SMB Media3 data source.
- HTTP(S), HLS and RTSP playback support through Media3 modules.

## Build a development APK

1. Open the **Actions** tab in this repository.
2. Select **Build Miglycal TV APK**.
3. Press **Run workflow** and choose the branch `port/android-tv-from-miglycal-1.2.8`.
4. When the run finishes, open it and download the `Miglycal-TV-development` artifact.

The workflow creates a temporary signing key on the GitHub Actions runner, builds a signed release APK and uploads only the APK. The keystore is not committed or uploaded and is discarded with the runner. A new key is generated on each run, so a newer APK signed by a later run cannot update an installation signed by an earlier run: uninstall the older test build first.

## Status

Work in progress. This branch is not yet a tested release. DLNA discovery, video playback on target hardware, and compatibility/performance verification on the MEO Sagemcom DIW377 still need testing.
