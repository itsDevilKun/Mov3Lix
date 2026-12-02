# Mov3Lix

An extension-based Android movie & series streaming platform built with **Kotlin**, **Jetpack Compose (Material You / Material 3)**, **AndroidX Media3 (ExoPlayer)**, and a **CloudStream-style dynamic plugin architecture**.

## Architecture

Mov3Lix is organized into three Gradle modules:

- `:extension-sdk` — Pure Kotlin/JVM contract module defining `Mov3LixPlugin`, `Mov3LixProvider`, `PluginHost`, `HttpHelper`, `CatalogItem`, `HomeSection`, `MediaDetails`, `Episode`, `VideoSource`, and `ExtensionRepositoryIndex`.
- `:app` — The Android host application featuring:
  - **Material You (Material 3)** dynamic theming (`dynamicDarkColorScheme` / `dynamicLightColorScheme` on Android 12+).
  - **Dynamic Extension Engine** (`ExtensionLoader` & `ExtensionManager`) that loads compiled `.apk` / `.m3x` / `.jar` plugins at runtime via `DexClassLoader` (with Android 14+ read-only file enforcement).
  - **Home & Multi-Provider Search** driven entirely by active extensions.
  - **Media Details** with seasons/episodes, watchlist bookmarking, and multi-source stream selection.
  - **Media3 ExoPlayer** with HLS/DASH/MP4 playback, custom request headers, subtitle track switching, adaptive quality selection, playback speed (`0.5x`–`2.0x`), aspect ratio modes, and automatic watch-progress persistence via **Room**.
  - **Built-in Starter Extension** (*Open Cinema*) for immediate out-of-the-box playback testing with Creative Commons open movies.
- `:sample-extension` — A standalone, dynamically loadable CloudStream-style plugin APK (`com.mov3lix.ext.opencinema`) compiled with `compileOnly(project(":extension-sdk"))` and `assets/manifest.json`.

## Building APKs

### GitHub Actions CI
Pushing to `main` or `master` triggers `.github/workflows/build-apk.yml`, which runs unit tests and produces two downloadable APK artifacts:
- `mov3lix-debug-apk` (`app-debug.apk`)
- `mov3lix-sample-extension-apk` (`sample-extension-debug.apk`)

### Local Build (Android Studio / JDK 17 + Android SDK 35)
```bash
gradle :app:assembleDebug :sample-extension:assembleDebug
```

## Writing a Mov3Lix Extension

1. Create an Android application module with **no Activities** and depend on `:extension-sdk` using `compileOnly`:
   ```kotlin
   dependencies {
       compileOnly(project(":extension-sdk"))
   }
   ```
2. Implement `Mov3LixPlugin` and one or more `Mov3LixProvider` classes:
   ```kotlin
   class MyPlugin : Mov3LixPlugin {
       override fun load(host: PluginHost) {
           host.registerProvider(MyProvider())
       }
   }
   ```
3. Add `src/main/assets/manifest.json` inside the plugin APK:
   ```json
   {
     "id": "my-provider",
     "name": "My Provider",
     "version": "1.0.0",
     "versionCode": 1,
     "description": "Custom streaming source",
     "author": "Your Name",
     "pluginClass": "com.example.MyPlugin",
     "language": "en",
     "types": ["MOVIE", "SERIES"]
   }
   ```
4. Sideload the compiled `.apk` directly in **Mov3Lix → Extensions → Install Local Plugin**, or host it alongside a repository index JSON:
   ```json
   {
     "name": "My Extension Repository",
     "manifestVersion": 1,
     "plugins": [
       {
         "id": "my-provider",
         "name": "My Provider",
         "version": "1.0.0",
         "versionCode": 1,
         "description": "Custom streaming source",
         "author": "Your Name",
         "downloadUrl": "https://example.com/my-provider.apk",
         "pluginClass": "com.example.MyPlugin",
         "language": "en",
         "types": ["MOVIE", "SERIES"]
       }
     ]
   }
   ```
