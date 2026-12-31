<div align="center">

<img src="screenshots/logo.png" width="96" alt="VisionMPV icon">

# VisionMPV

**A home-theater player for every screen in the house**

Dolby Vision · HDR · Dolby Atmos · Poster wall · Cloud drives / NAS / media servers

[![Latest release](https://img.shields.io/github/v/release/sunweike/VisionMPV?label=release&color=4f7cff)](../../releases)
[![Downloads](https://img.shields.io/github/downloads/sunweike/VisionMPV/total?label=downloads&color=2ea44f)](../../releases)
[![Stars](https://img.shields.io/github/stars/sunweike/VisionMPV?label=Stars&color=f5b400)](../../stargazers)
[![Free](https://img.shields.io/badge/price-free-26a269)](#download)
<br>
[![Platforms](https://img.shields.io/badge/platforms-Windows%20%7C%20macOS%20%7C%20Android%20%7C%20iOS%20%7C%20Apple%20TV%20%7C%20Android%20TV-6f42c1)](#platforms)
[![TestFlight](https://img.shields.io/badge/TestFlight-iPhone%20%2F%20Apple%20TV-0d96f6?logo=apple&logoColor=white)](https://testflight.apple.com/join/upbqMNuP)
[![QQ group](https://img.shields.io/badge/QQ%20group-1134179548-12b7f5?logo=tencentqq&logoColor=white)](https://qm.qq.com/q/QxBn8Zl2Eu)
[![Telegram](https://img.shields.io/badge/Telegram-VisionMPV-26a5e4?logo=telegram&logoColor=white)](https://t.me/VisionMPV)

[简体中文](README.md) · [繁體中文](README.zh-Hant.md) · **English**

[Website](https://mpv.xiuzhentang.com/?lang=en) · [Download](#download) · [User guide](https://mpv.xiuzhentang.com/guide?lang=en) · [Features](docs/功能介绍.en.md) · [Voice & assistant API](docs/语音与助手接口.en.md) · [Community](#community)

<img src="screenshots/hero.jpg" width="100%" alt="VisionMPV on a PC, an Apple TV and a phone">

</div>

VisionMPV is a home-theater player built on mpv, and it is **free to use**. It runs on computers, TVs and phones: **Windows, macOS (Apple silicon / Intel), Android TV, Apple TV, iPhone / iPad and Android phones / tablets**, and Xbox through the Microsoft Store. It turns the films at home into a poster wall and plays them with the best picture and sound your setup allows; drive it with a remote, keyboard and mouse, or your phone. Every platform shares one version number and keeps getting updates.

> Current release: **v1.39.7** (Windows, macOS v1.39.6; see [Download](#download) for the phone and TV apps). This repository only publishes the app's introduction and installers; the source code is planned to be tidied up and uploaded later. No open-source license is attached yet; how the software and its assets may be used is subject to the author's later statement.
>
> The interface is available in Simplified Chinese, Traditional Chinese and English. Some online services it works with (certain cloud drives, subtitle sites and danmaku sources) are mainly used in mainland China.

## Highlights

| | |
| --- | --- |
| **Dolby Vision** | Dual-layer Profile 7 FEL is composited on the device by the VisionMPV CB1 Dolby Cinema engine, keeping L2 / L8 dynamic metadata and cropping black bars from L5; single-layer Profile 5 / 8 is passed through, so the TV gets a native Dolby Vision signal. |
| **HDR and Atmos** | HDR10, HDR10+ and HLG are output or converted to match your screen; Dolby Atmos and DTS:X can be bitstreamed over HDMI to your receiver, and the PC can also render them to 5.1 – 9.1.6 speaker layouts. |
| **Cloud drive hub** | 115, Aliyun Drive, Quark, UC, Baidu, 123, Tianyi, China Mobile Cloud, China Unicom Cloud, Xunlei, Google Drive and more: scan a QR code or sign in, and the films go straight onto the poster wall with no need to download first. |
| **NAS and media servers** | Add SMB, WebDAV or NFS by entering an IP address; AList / OpenList and STRM play directly; Emby, Jellyfin, Plex, fnOS TV and UGREEN Video connect directly, and several servers can form one library. |
| **Poster wall and metadata** | Posters, plots and cast are downloaded automatically and local NFO files are read; 4K / HDR / Dolby Vision badges, version picking, episodes left on show posters, and one-click rematching of misidentified films. You can arrange every row of the home page yourself. |
| **Music library** | Music has its own page with five looks: cover wall, record shelf, track list, record player and Cover Flow. Songs from PC folders, cloud drives, NAS, Emby / Jellyfin / Plex and music servers with the Subsonic interface all fit in, and you can keep browsing while they play. Lyrics light up word by word, and you can build your own player page. (PC) |
| **Karaoke** | Sing at home to your own songs and music videos. Friends scan a code to pick songs; turn the vocals down, switch the original voice on or off and change the key. Works on computers, Android TV and phones. AI backing tracks are made on your own devices, so songs are not uploaded. |
| **Picture Workshop** | Too dark, too bright, colors off? Tune it while the film plays, save it as your own, and it is applied next time. (PC) |
| **Live TV, remotes and languages** | Import M3U / TXT live sources with program guide and catch-up; scan a QR code and your phone is the remote; the interface comes in Simplified Chinese, Traditional Chinese and English. |

## Platforms

| Platform | Status | Install | Notes |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | Stable | [Installer / portable](#download) | The full version: Dolby Vision to the TV, RTX HDR, Atmos rendering, ASIO, Blu-ray disc menus |
| macOS 14+ (Apple silicon) | Stable | [dmg, notarized by Apple](#download) | The same interface and library as on Windows |
| macOS 14+ (Intel) | Stable | [dmg, notarized by Apple](#download) | No Atmos rendering or multichannel virtual sound card yet |
| Android TV / TV boxes | Stable | [APK](#download) | Native 4K interface for the remote, Dolby Vision compositing and passthrough, frame rate matching; Blu-ray menus built in, including Java menus, with no add-on to install |
| Apple TV (tvOS) | TestFlight beta | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | Built-in standalone engine, works without a PC |
| iPhone / iPad | TestFlight beta | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | Plays films on its own and works as a remote for the TV and PC |
| Android phones / tablets | Stable | [APK](#download) | Plays films on its own and works as a remote |
| Xbox | Stable | [Microsoft Store](https://apps.microsoft.com/detail/9mz46148jjqs) | Big-screen interface for the controller |
| Linux x86_64 | Test build | [AppImage](#download) | Not verified on a real desktop |

The phone and TV apps work as standalone players, or connect to VisionMPV on your PC to share its poster wall library and act as remotes for each other.

## Screenshots

### TV (screen recording on a real Apple TV 4K)

<img src="screenshots/appletv-coverflow.webp" width="100%" alt="3D cover flow on Apple TV">

| Home | Poster wall |
| --- | --- |
| <img src="screenshots/tv-home.jpg" alt="TV app home screen"> | <img src="screenshots/tv-poster-wall.jpg" alt="TV poster wall with genre, year and region filters"> |
| **Details** | **Playback controls** |
| <img src="screenshots/tv-detail.jpg" alt="TV details page showing the source format"> | <img src="screenshots/tv-player.jpg" alt="TV playback control bar"> |

### PC (Windows / macOS)

| Poster wall home | Details |
| --- | --- |
| <img src="screenshots/pc-poster-home.jpg" alt="PC poster wall home"> | <img src="screenshots/pc-detail.jpg" alt="PC details page"> |
| **Library** | **Playback and settings** |
| <img src="screenshots/pc-poster-grid.jpg" alt="PC library"> | <img src="screenshots/pc-player-settings.jpg" alt="Settings opened during playback on the PC"> |
| **Live TV** | **Blu-ray disc menu** |
| <img src="screenshots/pc-live-tv.jpg" alt="Live TV channel wall"> | <img src="screenshots/pc-bluray-menu.jpg" alt="Blu-ray disc menu"> |
| **Music library** | **Now playing** |
| <img src="screenshots/pc-music.jpg" alt="Cover wall of the music library"> | <img src="screenshots/pc-music-now.jpg" alt="Now playing: large cover with lyrics"> |
| **Picture Workshop** | **Effects Subtitle Workshop** (sample scene, position adjusted by hand) |
| <img src="screenshots/pc-studio.jpg" alt="Picture Workshop: the curve, the sliders and the film side by side"> | <img src="screenshots/pc-assfx.jpg" alt="Effects subtitles: foreign text in the picture, translated"> |

### Phone remote

<img src="screenshots/phone-remote.jpg" width="100%" alt="Phone remote: arrow keys, picking films, tuning picture and sound">

Screenshots show the Chinese interface; English and Traditional Chinese are a setting away.

## Dolby Vision and HDR

<table>
<tr>
<td width="50%"><img src="screenshots/tv-dolby-vision.jpg" alt="Apple TV settings: VisionMPV CB1 Dolby Cinema engine and Profile 7 dual-layer FEL"></td>
<td width="50%"><img src="screenshots/pc-dv-settings.jpg" alt="Press K during playback on the PC to change every Dolby Vision option"></td>
</tr>
</table>

- **Dual-layer Dolby Vision (Profile 7 FEL / MEL) composited on the device**: the VisionMPV CB1 Dolby Cinema engine rebuilds the enhancement layer, keeps L2 / L8 dynamic metadata and crops black bars from L5. Works on Windows, macOS, Android TV and Apple TV.
- **Both layers on Android TV, with the Dolby Vision logo** (experimental): the TV's own Dolby decoder puts the base layer and the enhancement layer together. On by default; if it can't be done, the film plays in single-layer Dolby Vision and you are told why. It depends on the TV and the film.
- **Single-layer Dolby Vision (Profile 5 / 8) passthrough**: the TV apps hand the native Dolby Vision signal to the TV; on Windows, an NVIDIA graphics card (some AMD cards are experimental) connected to a Dolby Vision TV also outputs it directly and the TV switches to Dolby mode.
- An Apple silicon Mac connected to a Dolby Vision TV can also make the TV enter Dolby Vision (experimental; it depends on the TV and the connection).
- Otherwise it's converted to HDR10 or a standard picture to suit the screen, with no black screen; HDR10, HDR10+ and HLG all play, and standard films can be turned into HDR with RTX HDR (Windows · RTX cards) or CB1.
- Refresh rate (23.976 / 24 / 50 / 59.94 / 60 Hz) and dynamic range follow the source automatically; press **I** during playback to see the actual output.

Whether Dolby Vision to the TV, Atmos and disc menus work depends on your hardware, system and source. CB1 is a compatible implementation, not a Dolby-certified decoder.

## Features

Features marked “PC” are in both Windows and macOS; those marked “Windows” are Windows-only.

<details open>
<summary><b>Library and discovery</b></summary>

- **Poster wall**: films and shows from local folders, external drives, NAS and cloud drives come together in one poster wall, with posters, plots and cast downloaded automatically; local NFO files and covers are read too.
- Categories, search and favorites, filters by year, tag, region and language, and a random “What to Watch” pick; even a big library loads in batches with cached posters.
- When adding a folder, choose movies, shows, anime, variety, documentary, concerts, home videos or a custom type, and the poster wall sorts itself into rows. (PC)
- **Arrange the home page yourself**: reorder, show or hide every row, or start from a preset; change nothing and it stays as it was. (PC, Android TV, phone)
- Hide films you don't want to see and bring them back any time from “Hidden titles”. (PC)
- Misidentified films or missing posters show up in a “Needs attention” list and the Library Checkup, where you can match them again; folders made by the app are renamed to match, and your original files are not touched.
- When a film comes in several versions (4K, 1080p, Dolby Vision and so on) you can choose one, and your choice is remembered.
- Resume and binge-watching (audio and subtitle tracks remembered per season), with intros and credits detected and skipped automatically; with automatic skipping off, the PC version shows a skip button.
- “Wrap Up”: stops playback and syncs progress, then can put the PC to sleep or shut it down on a timer. (PC)
- **Watch diary**: every film you finish is noted for you. Add half stars and thoughts, or enter films you saw at the cinema; monthly and yearly reports can be saved as one long picture.

</details>

<details open>
<summary><b>Cloud drives, NAS and media servers</b></summary>

- **Cloud drive hub**: 115, Aliyun Drive, Quark, UC, Baidu, 123, Tianyi, China Mobile Cloud, China Unicom Cloud, Xunlei, Google Drive and more — scan a QR code or sign in and the films go straight onto the poster wall; new films sync on a schedule, and 115 can be watched in real time.
- **NAS**: just enter the IP address; SMB, WebDAV and NFS are detected automatically.
- **AList / OpenList**: mounted folders and STRM files play the cloud drive address directly.
- **Media servers**: Emby, Jellyfin, Plex, fnOS TV and UGREEN Video connect directly; several servers can be combined into one library, with progress, watched state and favorites synced back.
- **Organizing and metadata**: cloud drive films are sorted and renamed automatically, touching only the index files on your PC, never the original files on the drive. (PC)
- Mount a cloud drive as a local disk, or share it with other devices at home over WebDAV. (PC)
- One address for home, one for when you're out: NAS and servers can have a second address, used by itself when the home one can't be reached. (PC)

</details>

<details>
<summary><b>Picture enhancement</b></summary>

- AI upscaling (FSRCNNX, CB1 NScale, Anime4K and more), sharpening, denoising and debanding. (PC)
- GPU video super resolution: NVIDIA RTX, Intel. (Windows)
- Frame interpolation from 24 fps to 48 / 60 fps with RIFE, TensorRT RTX or AMD FRC, SVP compatible. (Windows · experimental)
- One-click display tuning, picture calibration by type of film, ICC / 3D LUT color management and a 2.35:1 scope screen. (PC)
- **A/B picture comparison** and **live picture tuning**: flip between two sets of settings or split the screen, and adjust brightness, color and HDR mapping while you watch. (PC)
- **Picture Workshop**: a window of its own for tuning the brightness curve, exposure, shadows, highlights and color while the film plays, with a plain note on what each control does; flip to the original or split the screen, save the look as your own profile, and have it applied by type of film and screen. Works from the phone too. (PC)

</details>

<details>
<summary><b>Sound</b></summary>

- **Speaker presets**: TV speakers, soundbar, home theater, headphones or AV receiver, set up in one click.
- **HDMI bitstream passthrough**: your receiver decodes Dolby Atmos and DTS:X itself.
- **DSD passthrough (DoP)**: DSD songs go unchanged to a DAC or receiver that supports DoP; off by default. (PC)
- **Atmos rendering**: Atmos, DTS:X and IAMF rendered to your speaker layout, with 5.1 to 9.1.6 placement calibration, room correction for each speaker and VST3 plugins. (PC)
- Upmix stereo to surround, add height channels to 5.1 / 7.1, and virtual surround for headphones; the optional Vision Smart Upmix keeps dialogue mostly in the center and is off by default. (PC)
- Over an optical cable, multichannel sound can be turned into AC-3 5.1 for your receiver (off by default); 4.0 speakers without a center or subwoofer are supported too. (PC)
- **BEQ bass EQ**: per-film bass curves made by enthusiasts load automatically. (PC)
- Audio sync: delays per source type and per TV, plus a temporary tweak for the current film.

</details>

<details>
<summary><b>Playback, subtitles and danmaku</b></summary>

- Blu-ray ISO / BDMV and DVD VIDEO_TS play directly, with disc menus (including BD-J), chapters and multi-version discs; ISOs and Blu-ray folders on a NAS or cloud drive open their menus too (PC). Encrypted discs need your own key database.
- TV shows with several episodes on one disc are listed by episode; pick one and it plays. (PC)
- If the connection drops, playback stops where it was; “Retry” goes on from there and the film is not marked as watched. (PC)
- Side playlist, chapters, bookmarks, A-B loop and picture-in-picture; paste a Bilibili or YouTube link to play it with the player's picture and sound settings. (PC)
- External subtitles load automatically by your Simplified / Traditional / bilingual / English preference, with two subtitles on screen at once and a choice of font weight (PC); when there are none, they're matched online.
- AI translation of subtitles into bilingual ones (with your own translation service and your own AI quota; a local Ollama works too); subtitles stay comfortable in HDR films.
- **Subtitle translation without AI**: a local model you download once, or the translation built into macOS, so nothing is sent to an AI service. Text subtitles of foreign live TV can be translated as you watch (on Windows with your own AI service). (PC)
- **AI effect subtitles** (experimental): text on signs, letters and screens in the picture is recognized and turned into translated effect subtitles that follow the picture, with names translated the way you ask, generated while you watch if you like. (PC)
- Danmaku with adjustable style, filter words and screen coverage.

</details>

<details>
<summary><b>Live TV, remotes and multiple devices</b></summary>

- Import M3U / TXT or subscribe to live sources: channel wall, multi-source checks, EPG and catch-up; Emby / Jellyfin live channels can be imported too.
- **Music library**: open it from the home card or with G and find songs by album, artist, song or playlist; switch between five looks, or fill the whole screen with covers and wander through them. Covers and lyrics in your files come first, and only what is missing is fetched online. (PC)
- **Lyrics word by word**: words light up as they are sung, or a whole line at a time. (PC, Android TV, phone)
- **Build your own player page**: vinyl, needle meters, spectrum, waveform and lyrics; show what you like and save your own sets. (PC)
- **Karaoke**: sing to the songs, concerts and music videos in your library; on the PC also to songs from YouTube and Bilibili. Friends scan a code to pick songs. (PC, Android TV, phone)
- **Phone as microphone, with scoring**: sing into the VisionMPV phone app and hear yourself from the speakers. Songs with an AI backing track can be scored. Nothing is recorded, saved or uploaded. (Windows, Android TV)
- **Phone remote**: scan the QR code on the PC to pick films, change channels and adjust picture and sound (PC); the phone app also controls the TV apps, and text typed on the phone is sent straight to the TV search.
- Physical remotes, mouse side buttons and keyboard keys are all customizable.
- **Voice and assistant API** (experimental): import ready-made Siri shortcuts on iPhone, or let Home Assistant, scripts or your own AI agent find, play and control films on the computer; see the [API guide](docs/语音与助手接口.en.md). (PC)
- Progress and favorites sync across devices through anonymous cloud sync, WebDAV or Trakt.
- The cloud drives, NAS and servers you added, and the library data you tidied, can sync too, so you set them up only once. Off by default; you sign in to each cloud drive once per device.

</details>

<details>
<summary><b>Settings, updates and privacy</b></summary>

- All settings in one window, with search; a 3-step wizard on first use sets things up from your screen, speakers and sources.
- Interface in Simplified Chinese, Traditional Chinese and English.
- One-click updates on the stable or early-access channel; settings can be backed up and restored.
- Nothing is uploaded behind your back: the update check only reads the version number, logs are uploaded only when you click, and anonymous diagnostics are off by default.

</details>

See [Features](docs/功能介绍.en.md) for the full list and the [user guide](https://mpv.xiuzhentang.com/guide?lang=en) for how to use them.

## Download

Download from [Releases](../../releases), or from the website <https://mpv.xiuzhentang.com/?lang=en>.

| Platform | File | Release page | Notes |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.39.7.exe` | [v1.39.7](../../releases/latest) | Installer |
| Windows 10 / 11 x64 | `VisionMPV_v1.39.7.zip` | [v1.39.7](../../releases/latest) | Portable zip, unzip and run |
| macOS (Apple silicon) | `VisionMPV_v1.39.6_macOS_arm64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | Notarized by Apple |
| macOS (Intel) | `VisionMPV_v1.39.6_macOS_x86_64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | Notarized by Apple |
| Android TV | `VisionMPV-AndroidTV-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | Big-screen TV app with a native 4K interface |
| Android phones / tablets | `VisionMPV-Android-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | arm64-v8a + armeabi-v7a |
| Apple TV / iPhone / iPad | TestFlight | [Join the beta](https://testflight.apple.com/join/upbqMNuP) | Recommended, updates automatically; see the steps below |
| Apple TV (tvOS) | `VisionMPV-tvOS-arm64-v1.39.4-b37-unsigned.ipa` | [v1.39.4](../../releases/tag/v1.39.4) | Unsigned; sign it yourself or use TrollStore / SideStore |
| iOS (arm64) | `VisionMPV-iOS-arm64-v1.39.7-unsigned.ipa` | [v1.39.7](../../releases/tag/v1.39.7) | Unsigned; sign it yourself or use TrollStore / SideStore |
| Xbox | Microsoft Store | [视界 MPV](https://apps.microsoft.com/detail/9mz46148jjqs) | Search for “视界 MPV” (VisionMPV) in the Microsoft Store on your Xbox |
| Linux x86_64 | `VisionMPV_v1.38.15_Linux_x86_64.AppImage` | [v1.38.15](../../releases/tag/v1.38.15) | Test build, AppImage (glibc 2.39+, e.g. Ubuntu 24.04; needs WebKitGTK 4.1), not verified on a real desktop |

Installed Windows and Mac versions tell you about updates and can upgrade in one click inside the app.

### Apple TV and iPhone: install with TestFlight

1. On your iPhone, install Apple's **TestFlight** app, then open the invitation link <https://testflight.apple.com/join/upbqMNuP> and tap “Accept”.
2. On the iPhone, install VisionMPV right from TestFlight.
3. On the Apple TV, make sure it's signed in with the same Apple ID, open the TestFlight app there, find VisionMPV and choose “Install”.

TestFlight lets you know when a new version is available.

### Platform notes

#### Windows

Settings for the installer version and the portable version are kept separate. Dolby Vision to the TV, RTX HDR, ASIO and madVR are Windows-only.

#### macOS

Requires macOS 14 or later; there is one installer for Apple silicon (M-series) Macs and one for Intel Macs. The Intel version doesn't include Atmos rendering (Omniphony) or the multichannel virtual sound card yet. Open the dmg and drag VisionMPV.app into Applications, then open it. On Apple silicon, Dolby Vision to the TV and E-AC3 / TrueHD Atmos passthrough are experimental; RTX HDR, madVR, ASIO and frame interpolation are Windows only. Most Ctrl shortcuts become ⌘ (for example ⌘O to open a file); single keys such as W, T, K and F work the same as on Windows.

#### Android TV / Apple TV

Operated entirely with the remote, with automatic frame rate and dynamic range matching and HDMI audio passthrough; use it as a standalone cinema or connect it to your PC to share the library.

#### Android / iOS phones

They work as standalone players, connect to VisionMPV on your PC to browse the PC's poster wall library directly, or act as a remote for the TV apps.

### Verifying files

Each file's SHA-256 is shown next to its name under Assets on the release page; check that it matches after downloading. Use PowerShell on Windows and Terminal on Mac:

```powershell
Get-FileHash .\VisionMPV_Setup_v1.39.7.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.39.6_macOS_arm64.dmg
```

## Common keys (PC)

| Key | Action | Key | Action |
| --- | --- | --- | --- |
| W | Poster wall | T | Live TV |
| G | Music library | O | Open file |
| A | Choose audio track | J | Choose subtitles |
| H | Recently played | P | Playlist |
| I | Info panel | K | Settings |
| F | Full screen / window | Ctrl+K (⌘K on Mac) | Search settings |

All keys can be changed in settings.

## Community

Want to try new features first and talk to the developer directly? Join the beta QQ group. New versions land there first, and you can report problems or make suggestions right in the group.

**VisionMPV beta group: 1134179548** ([join](https://qm.qq.com/q/QxBn8Zl2Eu))

**Telegram**: the [channel](https://t.me/VisionMPV) posts updates; the [group](https://t.me/VisionMPV1) is for chat and feedback.

You can also scan this code with WeChat to join the beta WeChat group (it works until 5 January; after that, join the QQ group first):

<img src="screenshots/wechat-group.png" width="220" alt="QR code of the VisionMPV beta WeChat group">

You can also use the [feedback page](https://mpv.xiuzhentang.com/feedback.html) on the website; the quickest way is “Right-click → Report a problem (upload logs)” in the app, which gives you a number to quote. You can also export the logs and attach them yourself. Before sending, check the logs for any personal information you'd rather hide.

## Star History

<a href="https://star-history.com/#sunweike/VisionMPV&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date&theme=dark">
    <img src="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date" alt="VisionMPV star history" width="100%">
  </picture>
</a>

## Acknowledgments

VisionMPV stands on the shoulders of these open-source projects:

- [mpv](https://mpv.io): the player core; [FFmpeg](https://ffmpeg.org), [libplacebo](https://code.videolan.org/videolan/libplacebo), [libbluray](https://code.videolan.org/videolan/libbluray)
- [CB1](https://github.com/CroqueMr/CB1) (CroqueMr): Dolby Vision reconstruction and the CB1 NScale upscaling shaders
- [Kodi](https://kodi.tv)'s Dolby Vision test branch (dane-9): Dolby Vision tunnel packing and NVIDIA output
- [Omniphony](https://github.com/mgth/Omniphony), [mpv-omniphony](https://github.com/mgth/mpv) and [harletty-bridge](https://github.com/harletty/harletty-bridge): Atmos rendering and the Dolby / DTS / IAMF decoding bridge
- [uosc](https://github.com/tomasklaen/uosc), [thumbfast](https://github.com/po5/thumbfast): the playback interface and seek bar thumbnails
- davs2, uavs3d: AVS2 / AVS3 decoding

Some of the code comes from [mpv-Yaozhi](https://github.com/Yaozhil/mpv-Yaozhi/tree/main) (Yaozhil) — feel free to give it a try.

Each component's license and source ship with the installers under `licenses/`.

This software is only a player and does not provide any film or TV content; the films, albums and channels in the PC and phone remote screenshots are made up, and posters and pictures in the others only show the interface, and library content and live sources are set up by the user. Dolby, Dolby Vision and Dolby Atmos are trademarks of Dolby Laboratories; DTS:X is a trademark of DTS, Inc.; NVIDIA and RTX are trademarks of NVIDIA Corporation. This software is not affiliated with these companies or the mpv project.
