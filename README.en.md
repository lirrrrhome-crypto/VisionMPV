# VisionMPV · Dolby Vision player for every platform

**Language**: [简体中文](README.md) · [繁體中文](README.zh-Hant.md) · English

A media player made for TVs, projectors and home theaters, on computers, phones, tablets and TVs alike: **Windows, macOS (Apple silicon), Android phones / tablets, iOS and Android TV**, plus a Linux test build (AppImage). Built on mpv, it focuses on Dolby Vision, HDR, Blu-ray discs and Dolby Atmos; your library becomes a poster wall you can drive with a remote, keyboard and mouse, or your phone. Free to use.

> Current release: **v1.38.14** (Windows, macOS, Android, Android TV, Apple TV, Linux test build; iOS stays on v1.38.13). This repository only publishes the app's introduction and installers; the source code is planned to be tidied up and uploaded later. No open-source license is attached yet; how the software and its assets may be used is subject to the author's later statement.
>
> The interface is available in Simplified Chinese, Traditional Chinese and English. Some online services it works with (certain cloud drives, subtitle sites and danmaku sources) are mainly used in mainland China.

## Main features

- **Poster wall library**: films, shows and music from local folders, NAS and cloud drives come together in one poster wall, reading NFO files and artwork, remembering watch progress, playing shows episode after episode and skipping intros and credits.
- **Media servers**: add several Emby, Jellyfin, Plex or fnOS TV servers into one library, with progress, watched status and favorites synced back to the servers; when a film has several versions, you choose.
- **Cloud drives and NAS**: add 115, Quark, UC, Aliyun Drive, Baidu, 123 and other cloud drives by QR code or sign-in, and play straight from the library through generated STRM files; add SMB, WebDAV or NFS NAS shares by entering an IP address.
- **Blu-ray and DVD**: plays ISO, BDMV and VIDEO_TS directly, with disc menus (including BD-J), chapters and multi-version discs.
- **Dolby Vision and HDR**: native or CB1 mapping, dual-layer Dolby Vision FEL composition, and A/B picture comparison (switch in one click or split screen); on Windows, Dolby Vision can be sent to the TV with compatible graphics cards and TVs.
- **Enhancement**: AI upscaling, GPU video super resolution, motion interpolation, SDR to HDR, display calibration, and optional madVR (Windows).
- **Sound**: Atmos / DTS:X rendering, bitstream passthrough to your receiver, bass EQ restoration (BEQ).
- **Subtitles and danmaku**: online subtitle downloads, bilingual subtitles, subtitles in the black bars, custom fonts; danmaku from Bilibili and others.
- **Live TV and music**: import channel lists and program guides, with catch-up; music albums and lyrics.
- **Remote and multiple devices**: TV remotes, phone remote on the same local network, settings backup, and watch progress synced across devices.

## Screenshots

| Home | Poster wall |
| --- | --- |
| ![Home](screenshots/应用首页.png) | ![Poster wall](screenshots/海报墙主页面1.png) |

![Live TV](screenshots/电视直播页.png)

## Download

Download from [Releases](../../releases), or from the website <https://mpv.xiuzhentang.com/?lang=en>.

| Platform | File | Release page | Notes |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.38.14.exe` | [v1.38.14](../../releases/latest) | Installer |
| Windows 10 / 11 x64 | `VisionMPV_v1.38.14.zip` | [v1.38.14](../../releases/latest) | Portable zip, unzip and run |
| macOS (Apple silicon) | `VisionMPV_v1.38.14_macOS_arm64.dmg` | [v1.38.14](../../releases/latest) | Notarized by Apple |
| Android phones / tablets | `VisionMPV-Android-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | arm64-v8a + armeabi-v7a |
| iOS (arm64) | `VisionMPV-iOS-arm64-v1.38.13-unsigned.ipa` | [mobile-v1.38.13](../../releases/tag/mobile-v1.38.13) | Unsigned; sign it yourself or use TrollStore / SideStore |
| Android TV | `VisionMPV-AndroidTV-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | Big-screen TV app with a native 4K interface |
| Apple TV (tvOS) | `VisionMPV-tvOS-arm64-v1.38.14-b13-unsigned.ipa` | [v1.38.14](../../releases/tag/v1.38.14) | Unsigned; sign it yourself or use TrollStore / SideStore |
| Linux x86_64 | `VisionMPV_v1.38.14_Linux_x86_64.AppImage` | [v1.38.14](../../releases/tag/v1.38.14) | Test build, AppImage (glibc 2.39+, e.g. Ubuntu 24.04; needs WebKitGTK 4.1), not verified on a real desktop |

Installed Windows and Mac versions tell you about updates and can upgrade in one click inside the app.

### Platform notes

#### Windows

Settings for the installer version and the portable version are kept separate. Dolby Vision to the TV, RTX HDR, ASIO and madVR are Windows-only.

#### macOS (Apple silicon)

Requires an M-series chip and macOS 26 or later; Intel Macs are not supported. Open the dmg and drag VisionMPV.app into Applications, then open it. Dolby Vision to the TV, RTX HDR, ASIO and TrueHD / DTS-HD bitstream passthrough aren't supported yet. Most Ctrl shortcuts become ⌘ (for example ⌘O to open a file); single keys such as W, T, K and F work the same as on Windows.

#### Android / iOS / Android TV

They work as standalone players, or connect to VisionMPV on your PC to browse the PC's poster wall library directly.

### Verifying files

Each file's SHA-256 is shown next to its name under Assets on the release page; check that it matches after downloading. Use PowerShell on Windows and Terminal on Mac:

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.14.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.14_macOS_arm64.dmg
```

Whether features such as Dolby Vision to the TV, Atmos and disc menus work depends on your hardware, system and source; press **I** during playback to see the actual output.

## Common keys (PC)

| Key | Action | Key | Action |
| --- | --- | --- | --- |
| W | Poster wall | T | Live TV |
| O | Open file | H | Recently played |
| A | Choose audio track | J | Choose subtitles |
| I | Info panel | K | Settings |
| F | Full screen / window | Ctrl+K (⌘K on Mac) | Search settings |

All keys can be changed in settings. See [Features](docs/功能介绍.en.md) for what each platform offers, and the [user guide](https://mpv.xiuzhentang.com/guide?lang=en) for how to use them.

## Feedback

The source code is planned to be uploaded later; for now this repository publishes the app's introduction and installers. If something goes wrong, export logs in the app under “Feedback & Diagnostics” and send them along with the version, kind of source, graphics card and display device; before sending, check the logs for any personal information you'd rather hide.
