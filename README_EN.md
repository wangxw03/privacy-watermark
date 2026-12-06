# Privacy Watermark

Stamp a translucent, tiled watermark — for example, "For Zhang San's XX application only, invalid otherwise" — across photos of ID cards, bank cards, and other sensitive documents, so the image is worthless if it gets reused elsewhere.

Built for Android phones that **don't ship a built-in privacy watermark** feature. Fully offline, zero permissions, zero uploads.

<img src="screenshots/app.jpg" width="340" alt="Privacy Watermark app">

*The watermark previews live on the selected photo; adjust the text or color and save.*

English | [简体中文](README.md)

> Some Chinese phone brands (Xiaomi, Huawei, etc.) include a "privacy watermark" option in their gallery. This app serves phones without that feature, packaged as a standalone, open-source, auditable utility.

## What it does

Pick a photo → type the intended use → save. The watermark is light gray, semi-transparent, tilted about -15°, and tiled in a staggered grid. Font size and spacing scale with the image width, so key details stay readable while every crop or repost carries the stated purpose.

| | |
|---|---|
| Requirements | Android 10+ (minSdk 29) |
| App size | ~1.7 MB (release build with R8 enabled) |
| Permissions | **None** — not a single one |
| Network | **None** — no `INTERNET` permission, it cannot connect |
| Data upload | **None** — no server, no analytics, no ad SDK |

## Features

- **Live preview** — preview and export call the same rendering function, so what you see is what you get.
- **Custom text** — defaults to a Chinese template; the `xx` placeholder is pre-selected for quick replacement; up to 40 characters.
- **Three watermark colors** — gray, black, white. White works well on dark photos.
- **Three font size tiers** — small, medium, large; grid spacing scales with the text so larger sizes never overlap.
- **Adjustable opacity** — a continuous 8%–100% slider, defaulting to 80%.
- **Auto orientation** — respects the EXIF orientation, so portrait shots aren't sideways.
- **Large images don't crash** — preview is downsampled to 2048 px on the long edge, export to 4096 px.
- **Save location** — `Pictures/隐私水印/` in the system gallery; filenames keep the original name plus a timestamp, and the original is never modified.
- **EXIF removed** — re-encoding to JPEG drops all metadata, including GPS location.
- **Dark mode** — follows the system setting.

## Privacy commitments

These are the whole point of the project, so they get their own section:

1. **No permissions requested.** There is no `uses-permission` entry in `AndroidManifest.xml`. Photos are picked through the system Photo Picker and saved through MediaStore; Android 10+ requires no storage permission for either.
2. **No network capability.** Without the `INTERNET` permission, the app physically cannot open a connection. This isn't "we promise not to upload" — it's "it couldn't upload even if it tried."
3. **No third-party SDKs.** The only dependencies are AndroidX / Jetpack Compose and `androidx.exifinterface` — no analytics, no crash reporting, no ads.
4. **No servers.** The author has none and doesn't plan to run any. Decoding, drawing, and saving all happen on-device.
5. **Fully open source.** Audit it, build it, compare the APK yourself.

A privacy tool that leaks privacy defeats its own purpose. All five points above can be checked against the source or the installed APK — you don't have to take the author's word for it.

## Install

Download the latest APK from [Releases](../../releases) and allow "install from unknown sources" when prompted.

Published APKs are **release builds** (R8 code shrinking and resource trimming enabled, ~1.7 MB) but signed with the debug key so they can be distributed as-is. For long-term use on your own device, build it yourself and sign with your own key as described below.

## Build from source

Requirements:

- JDK 17
- Android SDK (compileSdk 34)
- No extra dependencies

```bash
# from the project root
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`, about 1.7 MB.

The release build enables two shrinkers: `isMinifyEnabled` (R8 removes unused code) and `isShrinkResources` (drops unreferenced resources). `app/build.gradle.kts` currently points the release build at the debug signing config; swap in your own keystore before a real release (never commit `*.jks`).

> `settings.gradle.kts` prefers Aliyun Maven mirrors, which are fast in mainland China. Outside China, delete the `maven.aliyun.com` lines to use `google()` / `mavenCentral()` directly.

## Usage

1. Tap the preview area and pick a photo from the system gallery.
2. Edit the watermark text (`xx` is selected automatically).
3. Choose a color and tap **Save**.

A preview dialog appears after saving; the image is stored in `Pictures/隐私水印/` and the original is untouched.

## FAQ

**Can the watermark be removed with photo editors?**
Yes, but removing semi-transparent text that covers the whole image in a randomized staggered layout is neither cheap nor clean. A watermark raises the cost of misuse; it is not absolute protection — no visible watermark is.

**Does exporting reduce quality?**
The export is re-encoded as JPEG (quality 95, long edge capped at 4096 px), which is also what strips the EXIF data. The original file is left as-is.

**Batch processing?**
Not supported — one image at a time.

**Video watermarking?**
No, images only.

**Is the UI available in English?**
Not yet; the UI is Simplified Chinese only.

## Project layout

```
privacy-watermark/
├── app/src/main/
│   ├── AndroidManifest.xml          # zero permissions
│   └── java/com/pictool/privacywatermark/
│       ├── MainActivity.kt          # single-screen Compose UI
│       ├── WatermarkRenderer.kt     # drawing logic (preview + export)
│       ├── ImageProcessor.kt        # decode, EXIF rotation, scaling
│       └── ImageSaver.kt            # MediaStore output
├── screenshots/
├── LICENSE
├── README.md
└── README_EN.md
```

Stack: Kotlin 1.9 + Jetpack Compose (Material 3), AGP 8.2, Gradle 8.4.

## License

[MIT](LICENSE). Use it, change it, redistribute it — just keep the copyright notice.
