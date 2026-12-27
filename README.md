# VioTV Launcher

**VioTV Launcher** (`dev.tvhome.launcher`) is a fast, ad-free, R8-optimized custom Android TV / Google TV launcher built in Kotlin and Jetpack Compose with **zero Accessibility Service requirements**.

Current version: `2.3.0` (`versionCode = 8`).

Companion mobile remote: [https://github.com/elicondigital/viotv-remote](https://github.com/elicondigital/viotv-remote)

## Features

- Grouped app rows for Streaming, TV, Music, Games, Utilities, and Other
- D-pad reordering and moving apps between categories
- Hide bloat apps without uninstalling them
- Continue Watching from Plex On Deck plus local launch history
- Unified Discover and Universal Search across Netflix, Prime Video, Apple TV+ (via TMDB) and Plex, including shared Plex servers via PIN login
- Debounced dynamic backdrops and a compact quick preview while browsing titles
- Header weather, plus optional BTC price and F1 race countdown widgets
- JSON backup and restore of launcher setup (Plex and TMDB secrets are omitted)

Weather cities default to Cyprus. TMDB catalogs use watch region `CY` by default. Change the region with `TMDB_WATCH_REGION` in `local.properties` or the environment.

## Prerequisites

- JDK 17 or newer
- Android SDK 35
- A free TMDB API key from [https://www.themoviedb.org/settings/api](https://www.themoviedb.org/settings/api)

The project builds without TMDB credentials. Discover and streaming search stay empty until you add a key in `local.properties` or later in launcher Settings.

## Build from source

1. Copy the example properties file:

```bash
cp local.properties.example local.properties
```

2. Edit `local.properties` and set `sdk.dir` plus your TMDB credentials:

```properties
sdk.dir=/path/to/Android/sdk
TMDB_API_KEY=your_tmdb_api_key
TMDB_READ_ACCESS_TOKEN=your_tmdb_read_access_token
TMDB_WATCH_REGION=CY
```

You can also export `TMDB_API_KEY`, `TMDB_READ_ACCESS_TOKEN`, and `TMDB_WATCH_REGION` as environment variables. Gradle reads `local.properties` first, then the environment, then defaults to empty strings (region defaults to `CY`).

3. Run unit tests:

```bash
./gradlew test
```

4. Build the release APK:

```bash
./gradlew assembleRelease
```

The sideloadable APK is written to `app/build/outputs/apk/release/app-release.apk`.

## Install and set as the default Home launcher

Enable **Developer options** and **USB/network debugging** on the TV. You can use ADB directly or an ADB helper such as atvTools. Run one command at a time.

Connect to the TV (replace with the IP shown in Developer options):

```bash
adb connect TV_IP:5555
```

Install or upgrade the launcher:

```bash
adb install -r app-release.apk
```

Disable the stock Google TV launcher so HOME falls back to VioTV:

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
```

Disable the setup wizard package if the firmware still prefers it:

```bash
adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
```

Pin VioTV as HOME:

```bash
adb shell cmd package set-home-activity dev.tvhome.launcher/.MainActivity
```

Press the Home button. The TV should open VioTV Launcher.

## Revert to the stock launcher

```bash
adb shell pm enable com.google.android.apps.tv.launcherx
```

```bash
adb shell pm enable com.google.android.tungsten.setupwraith
```

```bash
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

If the stock HOME activity name differs on your firmware, list candidates with:

```bash
adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME
```

To remove this launcher later:

```bash
adb uninstall dev.tvhome.launcher
```

## Remote controls

- D-pad: move focus
- OK: open the focused app
- Hold OK, Menu, or Info: app options (reorder, move to category, hide)
- Edit in the header: short OK on a tile opens those options; Back or Edit again exits
- In reorder mode: Left/Right moves the app, OK or Back finishes
- Header tabs: Apps, Discover, Watchlist
- Search: find titles on Netflix, Prime Video, Apple TV+, and linked Plex servers
- Discover: filter pills including Plex, Shuffle, OK on a poster for details and Watch
- Plex: Sign in with plex.tv/link, including shared servers, or enter server URL and token in Settings
- Continue Watching: OK opens Resume, Dismiss, or Mark Seen
- Back: close title details, menus, search, Edit mode, Settings, or return to Apps

## License

MIT License. Copyright (c) 2026 Elicon Digital. See [LICENSE](LICENSE).
