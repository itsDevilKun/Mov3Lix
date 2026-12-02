# Mov3Lix

An extension-based Android movie & series streaming platform built with **Kotlin**, **Jetpack Compose (Material You / Material 3)**, **AndroidX Media3 (ExoPlayer)**, and support for both **Mov3Lix native plugins** and **CloudStream 3 (`.cs3` / `repo.json`) extensions**.

## Architecture

Mov3Lix is organized into three Gradle modules:

- `:extension-sdk` — Pure Kotlin/JVM contract module defining `Mov3LixPlugin`, `Mov3LixProvider`, `PluginHost`, `HttpHelper`, `CatalogItem`, `HomeSection`, `MediaDetails`, `Episode`, `VideoSource`, and `ExtensionRepositoryIndex`.
- `:app` — The Android host application featuring:
  - **Material You (Material 3)** dynamic theming (`dynamicDarkColorScheme` / `dynamicLightColorScheme` on Android 12+).
  - **Dual Extension Engine** (`ExtensionLoader`, `ExtensionManager`, and `CloudStreamProviderAdapter`):
    - **CloudStream 3 Compatibility**: Powered by `com.github.recloudstream.cloudstream:library-android`, loads CloudStream `repo.json` (`pluginLists` → `plugins.json`) and `.cs3` plugin archives (`manifest.json` with `pluginClassName`, `BasePlugin` / `Plugin`, `MainAPI`, `ExtractorLink`, `SubtitleFile`, and built-in extractors).
    - **Mov3Lix Native Plugins**: Loads compiled `.apk` / `.m3x` / `.jar` plugins via `PathClassLoader` with Android 14+ read-only file enforcement.
  - **Home & Multi-Provider Search** driven entirely by active extensions.
  - **Media Details** with seasons/episodes, watchlist bookmarking, and multi-source stream selection.
  - **Media3 ExoPlayer** with HLS/DASH/MP4 playback, custom request headers (`Referer`, etc.), subtitle track switching, adaptive quality selection, playback speed (`0.5x`–`2.0x`), aspect ratio modes, and automatic watch-progress persistence via **Room**.
  - **Built-in Starter Extension** (*Open Cinema*) for immediate out-of-the-box playback testing with Creative Commons open movies.
- `:sample-extension` — A standalone, dynamically loadable plugin APK (`com.mov3lix.ext.opencinema`) compiled against `compileOnly(project(":extension-sdk"))`.

## Using CloudStream Extensions in Mov3Lix

1. Open **Extensions → Repositories → Add Repository URL** and paste any CloudStream 3 `repo.json` URL (or a Mov3Lix repo JSON URL).
2. Install providers directly from the fetched `pluginLists` index (SHA-256 `fileHash` verified when provided), or sideload a `.cs3` file via **Extensions → Installed → Install Local Plugin (.cs3 / .apk / .m3x)**.
3. Enable/disable or uninstall plugins anytime from the **Installed** tab.

## Building APKs

### GitHub Actions CI
Pushing to `main` or `master` triggers `.github/workflows/build-apk.yml`, which runs unit tests and produces two downloadable APK artifacts:
- `mov3lix-debug-apk` (`app-debug.apk`)
- `mov3lix-sample-extension-apk` (`sample-extension-debug.apk`)

### Local Build (Android Studio / JDK 17 + Android SDK 35)
```bash
gradle :app:assembleDebug :sample-extension:assembleDebug
```
