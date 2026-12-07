# 視界 MPV（VisionMPV）· 全平台杜比視界播放器

**語言**：[简体中文](README.md) · 繁體中文 · [English](README.en.md)

為電視、投影和家庭劇院做的影音播放器，電腦、手機、平板、電視都能用：**Windows、macOS（Apple 晶片 / Intel）、Android 手機 / 平板、iOS、Android TV**，另有 Linux 測試版（AppImage）。基於 mpv，主打杜比視界、HDR、藍光原盤和全景聲；片庫做成海報牆，遙控器、鍵鼠和手機都能操作。免費使用。

> 目前發布版本：**v1.38.17**（Windows、macOS、Android、Android TV、Apple TV、Linux 測試版；iOS 沿用 v1.38.13）。本儲存庫只發布應用介紹和安裝檔，原始碼計劃後續整理上傳。暫未附開源授權條款，軟體及素材的使用權限以作者後續說明為準。
>
> **內測 QQ 群：1134179548**（[點擊入群](https://qm.qq.com/q/QIf2d5pU4Y)）——新功能先在內測群試，有問題直接在群裡說。詳見 [內測群](#內測群)。

## 主要功能

**把家裡的片子整理成海報牆，再用最好的畫面和聲音播出來。** 電腦版功能最全；手機、平板和電視版能獨立看片，也能連上電腦共用片庫、互相遙控。下面標「電腦」的只有 Windows 和 macOS 有，標「Windows」的只有 Windows 有。

### 片庫與找片

- **海報牆**：本機資料夾、外接硬碟、NAS、網盤裡的電影、劇集和音樂合成一個海報牆，自動下載海報、簡介和演員，也能讀取本機 NFO 與封面。
- 分類、搜尋、收藏，按年份、標籤、地區、語言篩選，「今晚看什麼」隨機推薦；片庫再大也分批讀取、快取海報，翻起來照樣流暢。
- 認錯片、沒海報時有「需要處理」清單和片庫體檢，可以重新比對。
- 同一部片有 4K、1080p、杜比視界等多個版本時可以自己選，選過的會記住。
- 續播、追劇連播（每季記住音軌和字幕），自動辨識並跳過片頭片尾，辨識不準可以手動標記、整季生效。
- 「一鍵散場」：停止播放、同步進度，接著讓電腦睡眠或定時關機。（電腦）

### 網盤、NAS 與媒體伺服器

- **網盤**：115、阿里、夸克、UC、百度、123 等，掃描 QR Code 或登入後直接加進海報牆，不用先下載；定時同步新片，115 可以即時監聽。
- **NAS**：填 IP 就能加，自動辨識 SMB、WebDAV、NFS。
- **媒體伺服器**：Emby、Jellyfin、Plex、飛牛影視直連，可以同時連好幾台合成一個片庫，進度、已看和收藏同步回伺服器。
- **找片與追劇**：按榜單和條件找片，搜尋網盤分享一鍵轉存；新增追劇後新集自動存進網盤和片庫，動畫可以用蜜柑追新番。（電腦）
- 網盤掛成本機磁碟，或透過 WebDAV 分享給家裡其他裝置。（電腦）

### 杜比視界與 HDR

- **杜比視界**：支援 Profile 5 / 7 / 8，雙層 FEL 完整合成。Windows 上用 NVIDIA、AMD、Intel 顯示卡（AMD、Intel 為實驗功能）連杜比視界電視時都可以直出，電視進入杜比模式。
- 其他情況按螢幕能力換算成 HDR10 或一般畫面，不會黑屏；可選 CB1 換算方式，支援 L2 / L8 亮度微調、按 L5 資訊去黑邊。
- HDR10、HDR10+、HLG 都能播；一般影片可以用 RTX HDR（Windows · RTX 顯示卡）或 CB1 轉成 HDR。
- 按片源自動切換更新率（23.976 / 24 / 50 / 59.94 / 60 Hz）和解析度，顯示器不支援時自動改用整數倍並記住。
- **A/B 畫質對比**：兩套設定一鍵來回切，或左右分割畫面同時看。（電腦）

### 畫質增強

- AI 放大（FSRCNNX、CB1 NScale、Anime4K 等）、銳化、降噪、去色帶。（電腦）
- 顯示卡視訊超解析度：NVIDIA RTX、Intel。（Windows）
- 補幀：24 幀補到 48 / 60 幀，可選 RIFE、TensorRT RTX、AMD FRC，相容 SVP。（Windows · 試驗中）
- 顯示器一鍵最佳化、按影片類型的畫面校準、ICC / 3D LUT 專業校色、2.35:1 寬銀幕布幕。（電腦）
- 可選 madVR 外部轉譯器。（Windows · 試驗中）

### 聲音

- **音響預設**：電視喇叭、聲霸、家庭劇院、耳機、擴大機，一鍵設好。
- **HDMI 原碼直通**：擴大機直接解碼杜比全景聲、DTS:X。
- **全景聲渲染**：電腦把 Atmos、DTS:X、IAMF 渲染到你家的喇叭佈局，支援 5.1 到 9.1.6 擺位校準和 VST3 外掛。（電腦）
- 立體聲升混成環繞聲、5.1 / 7.1 補出天空聲道，耳機虛擬環繞。（電腦）
- **BEQ 低頻補償**：按片自動載入愛好者製作的超低頻補償曲線。（電腦）
- 音畫同步：按片源類型、每台電視分別設延遲，本片也能臨時微調。

### 播放、字幕與彈幕

- 藍光 ISO / BDMV、DVD VIDEO_TS 直接播放，支援原盤選單（含 BD-J）、章節和多版本原盤。
- 側邊播放清單、章節、書籤、AB 循環、子母畫面；貼上 B 站、YouTube 等連結，用播放器的畫質和聲音設定來播。（電腦）
- 外掛字幕自動載入，按簡體、繁體、雙語、英文偏好選擇，雙字幕同屏；沒字幕時自動線上比對，追劇提前下好後幾集。
- AI 把字幕翻譯成雙語（用你自己的翻譯服務，本機 Ollama 也行）；字幕進黑邊、換字型，HDR 影片裡字幕不刺眼。
- 彈幕：B 站等來源，樣式、過濾詞、佔螢幕比例都能調。

### 電視直播與音樂

- 匯入 M3U / TXT 或訂閱直播源，頻道牆、多線路偵測、EPG 節目表、回看；也能匯入 Emby / Jellyfin 的直播頻道。
- 音樂按專輯瀏覽，顯示封面和滾動歌詞。

### 遙控與多裝置

- **手機遙控**：不用裝 App，手機掃描電腦上的 QR Code，就能選片、換台、調畫面和聲音。（電腦）
- 實體遙控器、滑鼠側鍵、鍵盤按鍵都能自訂。
- 手機版、電視版和電腦互連，共用電腦上的片庫；進度和收藏可以用匿名雲端同步、WebDAV、Trakt 在多台裝置間同步。
- 電視版全程遙控器操作，自動切換幀率、HDMI 聲音直通、全景聲渲染。

### 設定與隱私

- 所有設定在一個視窗裡，可以搜尋；第一次使用有 3 步精靈，選好螢幕、音響、片源就設定好了。
- 介面有简体中文、繁體中文和 English。
- 一鍵更新，可選穩定版或搶先版；設定可以備份和還原。
- 不偷偷上傳資料：檢查更新只讀版本號，日誌只有你點了才上傳，匿名診斷預設關閉。

完整功能清單見 [功能介紹](docs/功能介绍.zh-Hant.md)。

## 介面預覽

| 首頁 | 海報牆 |
| --- | --- |
| ![應用首頁](screenshots/应用首页.png) | ![海報牆](screenshots/海报墙主页面1.png) |

![電視直播](screenshots/电视直播页.png)

## 下載

在 [Releases](../../releases) 下載，或到官網 <https://mpv.xiuzhentang.com/?lang=zh-Hant>。

| 平台 | 檔案 | 發布頁 | 說明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.38.17.exe` | [v1.38.17](../../releases/latest) | 安裝程式 |
| Windows 10 / 11 x64 | `VisionMPV_v1.38.17.zip` | [v1.38.17](../../releases/latest) | 可攜壓縮檔，解壓即用 |
| macOS（Apple 晶片） | `VisionMPV_v1.38.17_macOS_arm64.dmg` | [v1.38.17](../../releases/latest) | 已通過 Apple 公證 |
| macOS（Intel 晶片） | `VisionMPV_v1.38.17_macOS_x86_64.dmg` | [v1.38.17](../../releases/latest) | 已通過 Apple 公證 |
| Android 手機 / 平板 | `VisionMPV-Android-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | arm64-v8a + armeabi-v7a |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.38.13-unsigned.ipa` | [mobile-v1.38.13](../../releases/tag/mobile-v1.38.13) | 未簽名，需自簽 / TrollStore / SideStore |
| Android TV | `VisionMPV-AndroidTV-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | 電視大螢幕版，原生 4K 介面 |
| Apple TV（tvOS） | `VisionMPV-tvOS-arm64-v1.38.14-b13-unsigned.ipa` | [v1.38.14](../../releases/tag/v1.38.14) | 未簽名，需自簽 / TrollStore / SideStore |
| Linux x86_64 | `VisionMPV_v1.38.15_Linux_x86_64.AppImage` | [v1.38.15](../../releases/tag/v1.38.15) | 測試版 AppImage（glibc 2.39+，如 Ubuntu 24.04；需 WebKitGTK 4.1），未在真實桌面驗證 |

已安裝的 Windows 和 Mac 版會提示更新，可以在應用裡一鍵升級。

### 各平台說明

- **Windows**：安裝版和可攜版的設定互不影響。杜比視界電視直出、RTX HDR、ASIO、madVR 只在 Windows 上有。
- **macOS**：需要 macOS 14 或更新版本；Apple 晶片（M 系列）和 Intel 晶片的 Mac 各有一個安裝檔，Intel 版暫不含全景聲渲染（Omniphony）和多聲道虛擬音效卡。開啟 dmg，把 VisionMPV.app 拖到「應用程式」再開啟。暫不支援杜比視界電視直出、RTX HDR、ASIO 和 TrueHD / DTS-HD 音訊直通。快捷鍵裡的 Ctrl 多數換成 ⌘（如 ⌘O 開啟檔案），W、T、K、F 等單鍵和 Windows 一樣。
- **Android / iOS / Android TV**：可以單獨當播放器用，也可以連上電腦上的視界 MPV，直接看電腦上的海報牆片庫。

### 核對檔案

每個檔案的 SHA-256 顯示在發布頁 Assets 裡檔名旁邊，下載後算一下對得上就行。Windows 用 PowerShell，Mac 用「終端機」：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.17.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.17_macOS_arm64.dmg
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

## 內測群

想第一時間試新功能、直接和開發者交流，歡迎加入內測 QQ 群。內測群更新頻繁，新版本會先發到這裡，遇到問題或有建議也可以直接在群裡說。

**視界 MPV 內測群：1134179548**（[點擊入群](https://qm.qq.com/q/QIf2d5pU4Y)）

## 回饋

原始碼計劃後續上傳，目前儲存庫用於發布應用介紹和安裝檔。遇到問題可以到 [官網回饋頁](https://mpv.xiuzhentang.com/feedback.html) 提交，或直接在內測群裡說；在應用裡用「回饋與診斷」匯出日誌，附上版本、片源類型、顯示卡和顯示裝置一起回饋，更容易查清楚。發出前請先看看日誌裡有沒有要隱藏的個人資訊。
