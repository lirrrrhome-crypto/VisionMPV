# VisionMPV · Dolby Vision player for every platform

**Language**: [简体中文](README.md) · [繁體中文](README.zh-Hant.md) · English

A media player made for TVs, projectors and home theaters, on computers, phones, tablets and TVs alike: **Windows, macOS (Apple silicon / Intel), Android phones / tablets, iOS and Android TV**, plus a Linux test build (AppImage). Built on mpv, it focuses on Dolby Vision, HDR, Blu-ray discs and Dolby Atmos; your library becomes a poster wall you can drive with a remote, keyboard and mouse, or your phone. Free to use.

> Current release: **v1.38.15** (Windows, macOS, Android, Android TV, Apple TV, Linux test build; iOS stays on v1.38.13). This repository only publishes the app's introduction and installers; the source code is planned to be tidied up and uploaded later. No open-source license is attached yet; how the software and its assets may be used is subject to the author's later statement.
>
> The interface is available in Simplified Chinese, Traditional Chinese and English. Some online services it works with (certain cloud drives, subtitle sites and danmaku sources) are mainly used in mainland China.
>
> **Beta QQ group: 1134179548** ([join](https://qm.qq.com/q/QIf2d5pU4Y)) — new features land there first; report problems right in the group. See [Beta group](#beta-group).

## Main features

**Turn the films at home into a poster wall, then play them with the best picture and sound.** The PC version has everything; the phone, tablet and TV versions play on their own and can also connect to the PC to share its library and act as remotes. Items marked “PC” are on Windows and macOS only; “Windows” means Windows only.

### Library and discovery

- **Poster wall**: films, shows and music from local folders, external drives, NAS and cloud drives in one poster wall, with posters, plots and cast downloaded automatically; local NFO files and artwork are read too.
- Categories, search, favorites, filters by year, tag, region and language, and a random “what to watch tonight” pick; big libraries load in batches with cached posters, so browsing stays smooth.
- Mismatched films and missing posters show up in a “needs attention” list and a library check-up, where you can match them again.
- When a film has several versions (4K, 1080p, Dolby Vision…), you choose, and your choice is remembered.
- Resume, episode-after-episode playback (audio and subtitle choices remembered per season), and automatic intro and credits skipping, which you can mark by hand for a whole season.
- “Wrap up”: stop playback, sync progress, then put the PC to sleep or shut it down on a timer. (PC)

### Cloud drives, NAS and media servers

- **Cloud drives**: 115, Aliyun Drive, Quark, UC, Baidu, 123 and others; sign in or scan a QR code and they go straight into the poster wall without downloading first. New films sync on a schedule, and 115 can be watched live.
- **NAS**: just enter an IP address; SMB, WebDAV and NFS are detected automatically.
- **Media servers**: connect Emby, Jellyfin, Plex and fnOS TV directly, several at once in one library, with progress, watched status and favorites synced back.
- **Finding and following**: find films by charts and filters, search shared cloud links and save them in one click; followed shows have new episodes saved to the cloud drive and library automatically, with Mikan for new anime. (PC)
- Mount a cloud drive as a local disk, or share it to other devices at home over WebDAV. (PC)

### Dolby Vision and HDR

- **Dolby Vision**: Profiles 5, 7 and 8, with full dual-layer FEL composition. On Windows with an NVIDIA, AMD or Intel graphics card (AMD and Intel are experimental) connected to a Dolby Vision TV, Dolby Vision can be sent to the TV, which switches to Dolby mode.
- Otherwise it is mapped to HDR10 or SDR to suit your screen, never a black screen; the optional CB1 mapping supports L2 / L8 trims and L5-based black-bar cropping.
- HDR10, HDR10+ and HLG all play; SDR can be turned into HDR with RTX HDR (Windows · RTX cards) or CB1.
- Refresh rate (23.976 / 24 / 50 / 59.94 / 60 Hz) and resolution follow the source, falling back to an integer multiple when the display can't do it, and remembering that.
- **A/B picture comparison**: flip between two sets of settings in one click, or view them side by side. (PC)

### Picture enhancement

- AI upscaling (FSRCNNX, CB1 NScale, Anime4K and more), sharpening, denoising and debanding. (PC)
- GPU video super resolution: NVIDIA RTX and Intel. (Windows)
- Motion interpolation from 24 fps to 48 / 60 fps with RIFE, TensorRT RTX or AMD FRC, SVP compatible. (Windows · experimental)
- One-click display tuning, per-genre picture calibration, ICC / 3D LUT color management and a 2.35:1 scope screen mode. (PC)
- Optional madVR external renderer. (Windows · experimental)

### Sound

- **Speaker presets**: TV speakers, soundbar, home theater, headphones or AV receiver, set up in one click.
- **HDMI bitstream passthrough**: your receiver decodes Dolby Atmos and DTS:X itself.
- **Immersive rendering**: the PC renders Atmos, DTS:X and IAMF to your speaker layout, from 5.1 to 9.1.6, with placement calibration and VST3 plug-ins. (PC)
- Stereo upmixing to surround, height channels added to 5.1 / 7.1, and virtual surround for headphones. (PC)
- **BEQ bass restoration**: community-made bass EQ curves load automatically per film. (PC)
- Audio sync: delays per source type and per TV, with quick per-film adjustments.

### Playback, subtitles and danmaku

- Blu-ray ISO / BDMV and DVD VIDEO_TS play directly, with disc menus (including BD-J), chapters and multi-version discs.
- Side playlist, chapters, bookmarks, A-B loop and picture-in-picture; paste Bilibili, YouTube and other links to play them with the player's own picture and sound settings. (PC)
- External subtitles load automatically and are picked by your Simplified, Traditional, bilingual or English preference, with two subtitles on screen at once; missing subtitles are matched online, and upcoming episodes are fetched ahead.
- AI translation into bilingual subtitles (with your own translation service, local Ollama works too); subtitles in the black bars, custom fonts, and subtitles that aren't glaring in HDR.
- Danmaku from Bilibili and other sources, with adjustable style, filter words and screen coverage.

### Live TV and music

- Import M3U / TXT lists or subscribe to live sources: channel wall, multi-line checks, EPG guides and catch-up; Emby / Jellyfin live channels can be imported too.
- Browse music by album, with artwork and scrolling lyrics.

### Remote and multiple devices

- **Phone remote**: no app needed — scan the QR code on the PC to pick films, change channels and adjust picture and sound. (PC)
- Physical remotes, mouse side buttons and keyboard keys are all customizable.
- The phone and TV versions connect to the PC and share its library; progress and favorites sync across devices with anonymous cloud sync, WebDAV or Trakt.
- The TV version is fully remote-driven, with automatic frame-rate switching, HDMI audio passthrough and immersive rendering.

### Settings and privacy

- All settings in one searchable window; a 3-step wizard on first launch sets up your screen, speakers and sources.
- Interface in Simplified Chinese, Traditional Chinese and English.
- One-click updates on the stable or early-access channel; settings can be backed up and restored.
- Nothing is uploaded behind your back: update checks only read the version number, logs are uploaded only when you click, and anonymous diagnostics are off by default.

The full feature list is in [Features](docs/功能介绍.en.md).

## Screenshots

| Home | Poster wall |
| --- | --- |
| ![Home](screenshots/应用首页.png) | ![Poster wall](screenshots/海报墙主页面1.png) |

![Live TV](screenshots/电视直播页.png)

## Download

Download from [Releases](../../releases), or from the website <https://mpv.xiuzhentang.com/?lang=en>.

| Platform | File | Release page | Notes |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.38.15.exe` | [v1.38.15](../../releases/latest) | Installer |
| Windows 10 / 11 x64 | `VisionMPV_v1.38.15.zip` | [v1.38.15](../../releases/latest) | Portable zip, unzip and run |
| macOS (Apple silicon) | `VisionMPV_v1.38.15_macOS_arm64.dmg` | [v1.38.15](../../releases/latest) | Notarized by Apple |
| macOS (Intel) | `VisionMPV_v1.38.15_macOS_x86_64.dmg` | [v1.38.15](../../releases/latest) | Notarized by Apple |
| Android phones / tablets | `VisionMPV-Android-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | arm64-v8a + armeabi-v7a |
| iOS (arm64) | `VisionMPV-iOS-arm64-v1.38.13-unsigned.ipa` | [mobile-v1.38.13](../../releases/tag/mobile-v1.38.13) | Unsigned; sign it yourself or use TrollStore / SideStore |
| Android TV | `VisionMPV-AndroidTV-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | Big-screen TV app with a native 4K interface |
| Apple TV (tvOS) | `VisionMPV-tvOS-arm64-v1.38.14-b13-unsigned.ipa` | [v1.38.14](../../releases/tag/v1.38.14) | Unsigned; sign it yourself or use TrollStore / SideStore |
| Linux x86_64 | `VisionMPV_v1.38.15_Linux_x86_64.AppImage` | [v1.38.15](../../releases/tag/v1.38.15) | Test build, AppImage (glibc 2.39+, e.g. Ubuntu 24.04; needs WebKitGTK 4.1), not verified on a real desktop |

Installed Windows and Mac versions tell you about updates and can upgrade in one click inside the app.

### Platform notes

#### Windows

Settings for the installer version and the portable version are kept separate. Dolby Vision to the TV, RTX HDR, ASIO and madVR are Windows-only.

#### macOS

Requires macOS 14 or later; there is one installer for Apple silicon (M-series) Macs and one for Intel Macs. The Intel version doesn't include Atmos rendering (Omniphony) or the multichannel virtual sound card yet. Open the dmg and drag VisionMPV.app into Applications, then open it. Dolby Vision to the TV, RTX HDR, ASIO and TrueHD / DTS-HD bitstream passthrough aren't supported yet. Most Ctrl shortcuts become ⌘ (for example ⌘O to open a file); single keys such as W, T, K and F work the same as on Windows.

#### Android / iOS / Android TV

They work as standalone players, or connect to VisionMPV on your PC to browse the PC's poster wall library directly.

### Verifying files

Each file's SHA-256 is shown next to its name under Assets on the release page; check that it matches after downloading. Use PowerShell on Windows and Terminal on Mac:

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.15.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.15_macOS_arm64.dmg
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

## Beta group

Want to try new features first and talk to the developer directly? Join the beta QQ group. It gets frequent updates and new versions land there first; you can report problems or make suggestions right in the group.

**VisionMPV beta group: 1134179548** ([join](https://qm.qq.com/q/QIf2d5pU4Y))

## Feedback

The source code is planned to be uploaded later; for now this repository publishes the app's introduction and installers. If something goes wrong, use the [feedback page](https://mpv.xiuzhentang.com/feedback.html) on the website or just say so in the beta group; export logs in the app under “Feedback & Diagnostics” and send them along with the version, kind of source, graphics card and display device so the problem is easier to track down. Before sending, check the logs for any personal information you'd rather hide.
