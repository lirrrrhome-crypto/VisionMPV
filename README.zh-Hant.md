# 視界 MPV（VisionMPV）· 全平台杜比視界播放器

**語言**：[简体中文](README.md) · 繁體中文 · [English](README.en.md)

為電視、投影和家庭劇院做的影音播放器，電腦、手機、平板、電視都能用：**Windows、macOS（Apple 晶片）、Android 手機 / 平板、iOS、Android TV**，另有 Linux 測試版（AppImage）。基於 mpv，主打杜比視界、HDR、藍光原盤和全景聲；片庫做成海報牆，遙控器、鍵鼠和手機都能操作。免費使用。

> 目前發布版本：**v1.38.14**（Windows、macOS、Android、Android TV、Apple TV、Linux 測試版；iOS 沿用 v1.38.13）。本儲存庫只發布應用介紹和安裝檔，原始碼計劃後續整理上傳。暫未附開源授權條款，軟體及素材的使用權限以作者後續說明為準。

## 主要功能

- **海報牆片庫**：本機資料夾、NAS、網盤裡的電影、劇集和音樂合成一個海報牆，讀取 NFO 與封面，記住觀看進度，追劇連播，跳過片頭片尾。
- **媒體伺服器**：Emby、Jellyfin、Plex、飛牛影視可以加好幾台合成一個片庫，進度、已看和收藏同步回伺服器；同一部片有多個版本時可以自己選。
- **網盤與 NAS**：115、夸克、UC、阿里、百度、123 等網盤掃描 QR Code 或登入新增，生成 STRM 入庫後直接播放；SMB、WebDAV、NFS 的 NAS 填 IP 就能加。
- **藍光與 DVD**：直接播放 ISO、BDMV 和 VIDEO_TS，支援原盤選單（含 BD-J）、章節和多版本原盤。
- **杜比視界與 HDR**：視界原生或 CB1 映射，雙層杜比視界 FEL 合成，A/B 畫質對比（一鍵切換或左右分割畫面）；Windows 上可在相容的顯示卡和電視上直出杜比視界。
- **畫質增強**：AI 超解析度、顯示卡影片超解析度、運動插幀、SDR 轉 HDR、顯示器校準，可選 madVR（Windows）。
- **聲音**：全景聲 / DTS:X 渲染、音訊直通擴大機、低音補償（BEQ）。
- **字幕與彈幕**：線上下載字幕、雙語字幕、字幕進黑邊、換字型；B 站等彈幕。
- **電視直播與音樂**：匯入頻道列表和節目表，支援回看；音樂專輯和歌詞。
- **遙控與多裝置**：電視遙控器、同一區域網路的手機遙控，設定可備份，多台裝置同步進度。

## 介面預覽

| 首頁 | 海報牆 |
| --- | --- |
| ![應用首頁](screenshots/应用首页.png) | ![海報牆](screenshots/海报墙主页面1.png) |

![電視直播](screenshots/电视直播页.png)

## 下載

在 [Releases](../../releases) 下載，或到官網 <https://mpv.xiuzhentang.com/?lang=zh-Hant>。

| 平台 | 檔案 | 發布頁 | 說明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.38.14.exe` | [v1.38.14](../../releases/latest) | 安裝程式 |
| Windows 10 / 11 x64 | `VisionMPV_v1.38.14.zip` | [v1.38.14](../../releases/latest) | 可攜壓縮檔，解壓即用 |
| macOS（Apple 晶片） | `VisionMPV_v1.38.14_macOS_arm64.dmg` | [v1.38.14](../../releases/latest) | 已通過 Apple 公證 |
| Android 手機 / 平板 | `VisionMPV-Android-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | arm64-v8a + armeabi-v7a |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.38.13-unsigned.ipa` | [mobile-v1.38.13](../../releases/tag/mobile-v1.38.13) | 未簽名，需自簽 / TrollStore / SideStore |
| Android TV | `VisionMPV-AndroidTV-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | 電視大螢幕版，原生 4K 介面 |
| Apple TV（tvOS） | `VisionMPV-tvOS-arm64-v1.38.14-b13-unsigned.ipa` | [v1.38.14](../../releases/tag/v1.38.14) | 未簽名，需自簽 / TrollStore / SideStore |
| Linux x86_64 | `VisionMPV_v1.38.14_Linux_x86_64.AppImage` | [v1.38.14](../../releases/tag/v1.38.14) | 測試版 AppImage（glibc 2.39+，如 Ubuntu 24.04；需 WebKitGTK 4.1），未在真實桌面驗證 |

已安裝的 Windows 和 Mac 版會提示更新，可以在應用裡一鍵升級。

### 各平台說明

- **Windows**：安裝版和可攜版的設定互不影響。杜比視界電視直出、RTX HDR、ASIO、madVR 只在 Windows 上有。
- **macOS**：需要 M 系列晶片和 macOS 26 或更新版本，不支援 Intel 晶片的 Mac。開啟 dmg，把 VisionMPV.app 拖到「應用程式」再開啟。暫不支援杜比視界電視直出、RTX HDR、ASIO 和 TrueHD / DTS-HD 音訊直通。快捷鍵裡的 Ctrl 多數換成 ⌘（如 ⌘O 開啟檔案），W、T、K、F 等單鍵和 Windows 一樣。
- **Android / iOS / Android TV**：可以單獨當播放器用，也可以連上電腦上的視界 MPV，直接看電腦上的海報牆片庫。

### 核對檔案

每個檔案的 SHA-256 顯示在發布頁 Assets 裡檔名旁邊，下載後算一下對得上就行。Windows 用 PowerShell，Mac 用「終端機」：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.14.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.14_macOS_arm64.dmg
```

杜比視界直出、全景聲、原盤選單等功能要看硬體、系統和片源；播放時按 **I** 能看到實際的輸出方式。

## 常用按鍵（電腦版）

| 按鍵 | 功能 | 按鍵 | 功能 |
| --- | --- | --- | --- |
| W | 海報牆 | T | 電視直播 |
| O | 開啟檔案 | H | 近期播放 |
| A | 選音軌 | J | 選字幕 |
| I | 資訊面板 | K | 設定 |
| F | 全螢幕 / 視窗 | Ctrl+K（Mac 為 ⌘K） | 在設定裡搜尋 |

按鍵都能在設定裡改。各平台的功能見 [功能介紹](docs/功能介绍.zh-Hant.md)，具體用法見 [使用指南](https://mpv.xiuzhentang.com/guide?lang=zh-Hant)。

## 回饋

原始碼計劃後續上傳，目前儲存庫用於發布應用介紹和安裝檔。遇到問題可以在應用裡用「回饋與診斷」匯出日誌，附上版本、片源類型、顯示卡和顯示裝置一起回饋；發出前請先看看日誌裡有沒有要隱藏的個人資訊。
