<div align="center">

<img src="screenshots/logo.png" width="96" alt="視界 MPV 圖示">

# 視界 MPV

**把影院搬進客廳的全平台播放器**

杜比視界 · HDR · 全景聲 · 海報牆 · 網盤 / NAS / 媒體伺服器

[![最新版本](https://img.shields.io/github/v/release/sunweike/VisionMPV?label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&color=4f7cff)](../../releases)
[![下載量](https://img.shields.io/github/downloads/sunweike/VisionMPV/total?label=%E4%B8%8B%E8%BC%89%E9%87%8F&color=2ea44f)](../../releases)
[![Stars](https://img.shields.io/github/stars/sunweike/VisionMPV?label=Stars&color=f5b400)](../../stargazers)
[![免費使用](https://img.shields.io/badge/%E8%B2%BB%E7%94%A8-%E5%85%8D%E8%B2%BB-26a269)](#下載)
<br>
[![平台](https://img.shields.io/badge/%E5%B9%B3%E5%8F%B0-Windows%20%7C%20macOS%20%7C%20Android%20%7C%20iOS%20%7C%20Apple%20TV%20%7C%20Android%20TV-6f42c1)](#全平台)
[![TestFlight](https://img.shields.io/badge/TestFlight-iPhone%20%2F%20Apple%20TV-0d96f6?logo=apple&logoColor=white)](https://testflight.apple.com/join/upbqMNuP)
[![QQ 群](https://img.shields.io/badge/QQ%20%E7%BE%A4-1134179548-12b7f5?logo=tencentqq&logoColor=white)](https://qm.qq.com/q/QxBn8Zl2Eu)
[![Telegram](https://img.shields.io/badge/Telegram-VisionMPV-26a5e4?logo=telegram&logoColor=white)](https://t.me/VisionMPV)

[简体中文](README.md) · **繁體中文** · [English](README.en.md)

[官網](https://mpv.xiuzhentang.com) · [下載](#下載) · [使用指南](https://mpv.xiuzhentang.com/guide) · [功能介紹](docs/功能介绍.zh-Hant.md) · [語音與助手介面](docs/语音与助手接口.zh-Hant.md) · [交流群](#交流群)

<img src="screenshots/hero.jpg" width="100%" alt="視界 MPV 在電腦、Apple TV 和手機上的介面">

</div>

視界 MPV 是基於 mpv 的家庭劇院播放器，**免費使用**。電腦、電視、手機都能裝：**Windows、macOS（Apple 晶片 / Intel）、Android TV、Apple TV、iPhone / iPad、Android 手機 / 平板**，Xbox 版已在微軟商店上線。家裡的片子自動整理成海報牆，再用最好的畫面和聲音放出來；遙控器、鍵盤滑鼠、手機都能操作，各平台跟著同一個版本號持續更新。

> 目前發布版本：**v1.39.7**（Windows、macOS v1.39.6；手機和電視版見 [下載](#下載)）。本儲存庫只發布應用介紹和安裝檔，原始碼計畫後續整理上傳。暫未附開源許可證，軟體及素材的使用權限以作者後續說明為準。

## 亮點

| | |
| --- | --- |
| **杜比視界** | 雙層 Profile 7 FEL 在本機軟合成（視界 CB1 杜比影院引擎，保留 L2 / L8 動態中繼資料、按 L5 去黑邊）；單層 Profile 5 / 8 直通，原生杜比視界訊號交給電視。 |
| **HDR 與全景聲** | HDR10、HDR10+、HLG 按螢幕能力輸出或換算；全景聲、DTS:X 可 HDMI 原碼直通給擴大機，電腦還能渲染到 5.1 – 9.1.6 喇叭佈局。 |
| **網盤中心** | 115、阿里雲盤、夸克、UC、百度、123、天翼、移動雲盤、聯通雲盤、迅雷、谷歌雲盤等，掃描 QR Code 或登入後直接加進海報牆，不用先下載。 |
| **NAS 與媒體伺服器** | SMB、WebDAV、NFS 填 IP 就能加；AList / OpenList、STRM 直接播；Emby、Jellyfin、Plex、飛牛影視、綠聯雲影視直連，可多台合成一個片庫。 |
| **海報牆與刮削** | 自動下載海報、簡介、演員，讀取本機 NFO；4K / HDR / 杜比視界角標、多版本選擇、劇集封面寫著還剩幾集沒看；認錯片一鍵重新匹配。首頁每一行都能自己排。 |
| **音樂庫** | 聽歌有自己的一頁：封面牆、唱片架、曲目單、唱機、Cover Flow 五種樣子，電腦資料夾、網盤、NAS、Emby / Jellyfin / Plex 和有 Subsonic 介面的音樂伺服器裡的歌都能放進來，邊放邊翻專輯。歌詞能逐字掃光，播放頁可以自己搭。（電腦） |
| **歡唱K歌** | 用自己的歌和 MV 在家唱，手機掃描 QR Code 一起點歌，能壓低人聲、切原唱、升降調。電腦、安卓電視和手機都能唱；AI 伴奏在自己的裝置上做，歌不會傳到網上。 |
| **畫面工坊** | 覺得畫面太暗、太亮、顏色不對，邊放邊調，存成自己的，下次自動套用。（電腦） |
| **直播、遙控與多語言** | 匯入 M3U / TXT 直播源，節目表與回看；手機掃描 QR Code 就是遙控器；介面有簡體中文、繁體中文、English。 |

## 全平台

| 平台 | 狀態 | 安裝 | 說明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | 正式版 | [安裝程式 / 可攜版](#下載) | 功能最全：杜比視界電視直出、RTX HDR、全景聲渲染、ASIO、藍光原盤選單 |
| macOS 14+（Apple 晶片） | 正式版 | [dmg，已通過 Apple 公證](#下載) | 和 Windows 同一套介面與片庫 |
| macOS 14+（Intel） | 正式版 | [dmg，已通過 Apple 公證](#下載) | 暫不含全景聲渲染和多聲道虛擬音效卡 |
| Android TV / 電視盒子 | 正式版 | [APK](#下載) | 原生 4K 遙控器介面，杜比視界軟合成與直通、影格率匹配；內建藍光選單，帶 Java 選單的藍光不用另裝擴充套件 |
| Apple TV（tvOS） | TestFlight 公測 | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | 內建本機獨立引擎，不開電腦也能用 |
| iPhone / iPad | TestFlight 公測 | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | 獨立看片，也能當電視和電腦的遙控器 |
| Android 手機 / 平板 | 正式版 | [APK](#下載) | 獨立看片，也能當遙控器 |
| Xbox | 正式版 | [微軟商店](https://apps.microsoft.com/detail/9mz46148jjqs) | 手把操作的大螢幕介面 |
| Linux x86_64 | 測試版 | [AppImage](#下載) | 未在真實桌面驗證 |

手機、電視版可以單獨當播放器用，也可以連上電腦上的視界 MPV，共用電腦的海報牆片庫、互相遙控。

## 介面預覽

### 電視（Apple TV 4K 實機錄影）

<img src="screenshots/appletv-coverflow.webp" width="100%" alt="Apple TV 上的 3D 封面流">

| 首頁 | 海報牆 |
| --- | --- |
| <img src="screenshots/tv-home.jpg" alt="電視版首頁"> | <img src="screenshots/tv-poster-wall.jpg" alt="電視版海報牆：按類型、年份、地區篩選"> |
| **詳情頁** | **播放控制** |
| <img src="screenshots/tv-detail.jpg" alt="電視版詳情頁：標出片源格式"> | <img src="screenshots/tv-player.jpg" alt="電視版播放控制欄"> |

### 電腦（Windows / macOS）

| 海報牆首頁 | 詳情頁 |
| --- | --- |
| <img src="screenshots/pc-poster-home.jpg" alt="電腦版海報牆首頁"> | <img src="screenshots/pc-detail.jpg" alt="電腦版詳情頁"> |
| **片庫** | **播放與設定** |
| <img src="screenshots/pc-poster-grid.jpg" alt="電腦版片庫"> | <img src="screenshots/pc-player-settings.jpg" alt="電腦版播放中開啟設定"> |
| **電視直播** | **藍光原盤選單** |
| <img src="screenshots/pc-live-tv.jpg" alt="電視直播頻道牆"> | <img src="screenshots/pc-bluray-menu.jpg" alt="藍光原盤選單"> |
| **音樂庫** | **正在播放** |
| <img src="screenshots/pc-music.jpg" alt="音樂庫的封面牆"> | <img src="screenshots/pc-music-now.jpg" alt="正在播放：大封面和歌詞"> |
| **畫面工坊** | **特效字幕工坊**（示例畫面，譯文位置手動微調過） |
| <img src="screenshots/pc-studio.jpg" alt="畫面工坊：亮度曲線、滑桿和正在放的畫面並排"> | <img src="screenshots/pc-assfx.jpg" alt="特效字幕：畫面裡的外文翻譯成中文"> |

### 手機遙控

<img src="screenshots/phone-remote.jpg" width="100%" alt="手機遙控：方向鍵、選片、調畫面和聲音">

## 杜比視界與 HDR

<table>
<tr>
<td width="50%"><img src="screenshots/tv-dolby-vision.jpg" alt="Apple TV 設定中心：視界 CB1 杜比影院引擎、Profile 7 雙層 FEL"></td>
<td width="50%"><img src="screenshots/pc-dv-settings.jpg" alt="電腦版播放時按 K，杜比視界的每一項都能單獨改"></td>
</tr>
</table>

- **雙層杜比視界（Profile 7 FEL / MEL）本機軟合成**：視界 CB1 杜比影院引擎重建增強層，保留 L2 / L8 動態中繼資料，按 L5 資訊去黑邊。Windows、macOS、Android TV、Apple TV 都能用。
- **安卓電視上合成兩層，照常亮杜比標**（實驗）：由電視自己的杜比解碼器把基礎層和增強層合起來，預設開啟；合不了會自動改回單層杜比，並寫明原因。能不能用要看電視和片源。
- **單層杜比視界（Profile 5 / 8）直通**：電視版把原生杜比視界訊號交給電視；Windows 上用 NVIDIA 顯示卡（部分 AMD 顯示卡為實驗功能）連杜比視界電視也能直出，電視進入杜比模式。
- Apple 晶片的 Mac 接杜比視界電視時，也能讓電視進入杜比視界（實驗功能，要看電視和連線方式）。
- 其他情況按螢幕能力換算成 HDR10 或普通畫面，不黑畫面；HDR10、HDR10+、HLG 都能播，普通片可用 RTX HDR（Windows · RTX 顯示卡）或 CB1 轉成 HDR。
- 按片源自動切換重新整理頻率（23.976 / 24 / 50 / 59.94 / 60 Hz）和動態範圍；播放時按 **I** 能看到實際輸出方式。

杜比視界直出、全景聲、原盤選單等要看硬體、系統和片源。CB1 是相容實作，不是杜比認證的解碼器。

## 功能一覽

下面標「電腦」的只有 Windows 和 macOS 有，標「Windows」的只有 Windows 有。

<details open>
<summary><b>片庫與找片</b></summary>

- **海報牆**：本機資料夾、行動硬碟、NAS、網盤裡的電影和劇集合成一個海報牆，自動下載海報、簡介和演員，也能讀取本機 NFO 與封面。
- 分類、搜尋、收藏，按年份、標籤、地區、語言篩選，「今晚看什麼」隨機推薦；片庫再大也分批讀取、快取海報。
- 加資料夾時可以選電影、劇集、動畫、綜藝、紀錄片、演唱會、家庭影片或自訂，海報牆自動分好欄。（電腦）
- **首頁自己排**：每一行都能拖曳排序、顯示或隱藏，有現成的預設；不改就和原來一樣。（電腦、安卓電視、手機）
- 不想看到的影片可以隱藏，在「已隱藏的影片」裡隨時恢復。（電腦）
- 認錯片、沒海報時有「需要處理」清單和片庫體檢，可以重新匹配；軟體整理出來的資料夾名會一起改，原片不動。
- 同一部片有 4K、1080p、杜比視界等多個版本時可以自己選，選過的會記住。
- 續播、追劇連播（每季記住音軌和字幕），自動識別並跳過片頭片尾；沒開自動跳過時，電腦上會出現「跳過片頭」「跳過片尾」按鈕。
- 「一鍵散場」：停止播放、同步進度，接著讓電腦睡眠或定時關機。（電腦）
- **觀影日記**：看完自動記一筆，可以打半星、寫感想，也能手動新增在影院看的片子；每月、每年有觀影報告，能存成一張長圖。

</details>

<details open>
<summary><b>網盤、NAS 與媒體伺服器</b></summary>

- **網盤中心**：115、阿里雲盤、夸克、UC、百度、123、天翼、移動雲盤、聯通雲盤、迅雷、谷歌雲盤等，掃描 QR Code 或登入後直接加進海報牆；定時同步新片，115 可以即時監聽。
- **NAS**：填 IP 就能加，自動識別 SMB、WebDAV、NFS。
- **AList / OpenList**：掛載目錄和 STRM 片子直接播放網盤位址。
- **媒體伺服器**：Emby、Jellyfin、Plex、飛牛影視、綠聯雲影視直連，可以同時連好幾台合成一個片庫，進度、已看和收藏同步回伺服器。
- **整理與刮削**：網盤片自動歸類改名，只動本機索引檔案，不改網盤原檔案。（電腦）
- 網盤掛成本機磁碟，或透過 WebDAV 共享給家裡其他裝置。（電腦）
- 在家用內網位址，出門用外網位址：NAS 和伺服器可以再填一個外網位址，家裡的連不上時自動換過去。（電腦）

</details>

<details>
<summary><b>畫質增強</b></summary>

- AI 放大（FSRCNNX、CB1 NScale、Anime4K 等）、銳化、降噪、去色帶。（電腦）
- 顯示卡影片超解析度：NVIDIA RTX、Intel。（Windows）
- 補幀：24 幀補到 48 / 60 幀，可選 RIFE、TensorRT RTX、AMD FRC，相容 SVP。（Windows · 試驗中）
- 顯示器一鍵最佳化、按片子類型的畫面校準、ICC / 3D LUT 專業校色、2.35:1 寬銀幕布幕。（電腦）
- **A/B 畫質對比**和**即時調畫面**：兩套設定一鍵來回切或左右分割畫面，邊看邊調亮度、色彩和 HDR 映射。（電腦）
- **畫面工坊**：一個單獨的視窗，邊放邊調亮度曲線、曝光、陰影、高光和色彩，每一項都寫明調高會怎樣；和原畫來回切或左右分割畫面，存成自己的設定，按片子種類和螢幕自動套用。手機上也能調。（電腦）

</details>

<details>
<summary><b>聲音</b></summary>

- **音響預設**：電視喇叭、聲霸、家庭劇院、耳機、擴大機，一鍵設好。
- **HDMI 原碼直通**：擴大機直接解碼杜比全景聲、DTS:X。
- **DSD 原樣直通（DoP）**：把 DSD 歌曲原樣交給支援 DoP 的解碼器或擴大機，預設關閉。（電腦）
- **全景聲渲染**：把 Atmos、DTS:X、IAMF 渲染到你家的喇叭佈局，支援 5.1 到 9.1.6 擺位校準、每隻喇叭的房間校正和 VST3 外掛。（電腦）
- 立體聲上混成環繞聲、5.1 / 7.1 補出天空聲道，耳機虛擬環繞；可選的「視界智能上混」儘量把對白留在中置，預設關閉。（電腦）
- 用光纖接擴大機時，可以把多聲道聲音即時轉成 AC-3 5.1，預設關閉；也支援沒有中置和低音炮的 4.0 喇叭。（電腦）
- **BEQ 低頻補償**：按片自動載入愛好者製作的超低頻補償曲線。（電腦）
- 音畫同步：按片源類型、每台電視分別設延遲，本片也能臨時微調。

</details>

<details>
<summary><b>播放、字幕與彈幕</b></summary>

- 藍光 ISO / BDMV、DVD VIDEO_TS 直接播放，支援原盤選單（含 BD-J）、章節和多版本原盤；NAS 和網盤上的 ISO、藍光資料夾也能進選單（電腦）。加密盤需自備金鑰庫。
- 一張光碟裡有好幾集的電視劇，按集列出來，點第幾集就放第幾集。（電腦）
- 放到一半斷線會停在原處，點「重試」從斷開的地方接著放，不會誤記成看完。（電腦）
- 側邊播放清單、章節、書籤、AB 循環、畫中畫；貼上 B 站、YouTube 等連結，用播放器的畫質和聲音設定來播。（電腦）
- 外掛字幕自動載入，按簡體、繁體、雙語、英文偏好選擇，雙字幕同畫面；字幕字型可以選粗細（電腦）；沒字幕時自動線上匹配。
- AI 把字幕翻譯成雙語（用你自己的翻譯服務，消耗自己的 AI 額度，本機 Ollama 也行）；HDR 片裡字幕不刺眼。
- **翻譯字幕可以不用 AI**：用下載好的本機模型，或 Mac 系統自帶的翻譯，字幕不會發給 AI 服務；看外語直播也能即時翻譯文字字幕（Windows 上要用自己的 AI 服務）。（電腦）
- **AI 特效字幕**（實驗）：識別畫面上的招牌、信件、螢幕文字，生成跟著畫面走的翻譯特效字幕，能指定人名地名的譯法，可以邊看邊生成。（電腦）
- 彈幕：樣式、過濾詞、佔畫面比例都能調。

</details>

<details>
<summary><b>電視直播、遙控與多裝置</b></summary>

- 匯入 M3U / TXT 或訂閱直播源，頻道牆、多線路偵測、EPG 節目表、回看；也能匯入 Emby / Jellyfin 的直播頻道。
- **音樂庫**：從首頁卡片或按 G 開啟，按專輯、歌手、歌曲和播放清單找歌；五種樣子隨時換，能把整個螢幕變成封面來逛；封面和歌詞先用歌曲自帶的，缺的聯網補。（電腦）
- **歌詞逐字掃光**：唱到哪裡亮到哪裡，也可以整行亮起。（電腦、安卓電視、手機）
- **播放頁自己搭**：黑膠唱片、指針表、頻譜、波形和歌詞，想放什麼就放什麼，能存下自己的搭配。（電腦）
- **歡唱K歌**：音樂庫裡的歌、演唱會和 MV 都能唱，電腦上還能點 YouTube 和 B 站的歌；手機掃描 QR Code 點歌。（電腦、安卓電視、手機）
- **手機當話筒和打分**：視界手機 App 就是話筒，人聲從音響出來，有 AI 伴奏的歌能打分；聲音不錄、不存、不上傳。（Windows、安卓電視）
- **手機遙控**：手機掃電腦上的 QR Code 就能選片、換台、調畫面和聲音（電腦）；手機 App 也能遙控電視版，打字搜尋直接推到電視。
- 實體遙控器、滑鼠側鍵、鍵盤按鍵都能自訂。
- **語音與助手介面**（實驗）：iPhone 一鍵匯入 Siri 捷徑；也可以用 Home Assistant、腳本或自己的 AI 助手讓電腦找片、播放和遙控，見 [介面說明](docs/语音与助手接口.zh-Hant.md)。（電腦）
- 進度和收藏可以用匿名雲同步、WebDAV、Trakt 在多台裝置間同步。
- 新增過的網盤、NAS、伺服器和整理好的片庫資料也能同步，不用每台再弄一遍；預設關閉，網盤要在每台裝置上各自登入一次。

</details>

<details>
<summary><b>設定、更新與隱私</b></summary>

- 所有設定在一個視窗裡，可以搜尋；第一次使用有 3 步嚮導，選好螢幕、音響、片源就配好了。
- 介面有簡體中文、繁體中文和 English。
- 一鍵更新，可選穩定版或搶先版；設定可以備份和恢復。
- 不偷偷上傳資料：檢查更新只讀版本號，日誌只有你點了才上傳，匿名診斷預設關閉。

</details>

完整功能清單見 [功能介紹](docs/功能介绍.zh-Hant.md)，具體用法見 [使用指南](https://mpv.xiuzhentang.com/guide)。

## 下載

在 [Releases](../../releases) 下載，或到官網 <https://mpv.xiuzhentang.com>。

| 平台 | 檔案 | 發布頁 | 說明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.39.7.exe` | [v1.39.7](../../releases/latest) | 安裝程式 |
| Windows 10 / 11 x64 | `VisionMPV_v1.39.7.zip` | [v1.39.7](../../releases/latest) | 可攜壓縮檔，解壓即用 |
| macOS（Apple 晶片） | `VisionMPV_v1.39.6_macOS_arm64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | 已通過 Apple 公證 |
| macOS（Intel 晶片） | `VisionMPV_v1.39.6_macOS_x86_64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | 已通過 Apple 公證 |
| Android TV | `VisionMPV-AndroidTV-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | 電視大螢幕版，原生 4K 介面 |
| Android 手機 / 平板 | `VisionMPV-Android-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | arm64-v8a + armeabi-v7a |
| Apple TV / iPhone / iPad | TestFlight | [加入測試](https://testflight.apple.com/join/upbqMNuP) | 推薦，自動更新；安裝方法見下 |
| Apple TV（tvOS） | `VisionMPV-tvOS-arm64-v1.39.4-b37-unsigned.ipa` | [v1.39.4](../../releases/tag/v1.39.4) | 未簽名，需自簽 / TrollStore / SideStore |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.39.7-unsigned.ipa` | [v1.39.7](../../releases/tag/v1.39.7) | 未簽名，需自簽 / TrollStore / SideStore |
| Xbox | 微軟商店 | [視界 MPV](https://apps.microsoft.com/detail/9mz46148jjqs) | 在 Xbox 的微軟商店搜尋「視界 MPV」安裝 |
| Linux x86_64 | `VisionMPV_v1.38.15_Linux_x86_64.AppImage` | [v1.38.15](../../releases/tag/v1.38.15) | 測試版 AppImage（glibc 2.39+，如 Ubuntu 24.04；需 WebKitGTK 4.1），未在真實桌面驗證 |

已安裝的 Windows 和 Mac 版會提示更新，可以在應用裡一鍵升級。

### Apple TV 和 iPhone：用 TestFlight 安裝

1. 在 iPhone 上安裝蘋果的 **TestFlight** App，然後開啟邀請連結 <https://testflight.apple.com/join/upbqMNuP>，點「接受」。
2. iPhone 上直接在 TestFlight 裡安裝視界 MPV。
3. Apple TV：確認登入的是同一個 Apple ID，開啟 Apple TV 上的 TestFlight App，就能看到視界 MPV，點「安裝」。

TestFlight 版有新版本時會自動提示更新。

### 各平台說明

- **Windows**：安裝版和可攜版的設定互不影響。杜比視界電視直出、RTX HDR、ASIO、madVR 只在 Windows 上有。
- **macOS**：需要 macOS 14 或更新版本；Apple 晶片（M 系列）和 Intel 晶片的 Mac 各有一個安裝檔，Intel 版暫不含全景聲渲染（Omniphony）和多聲道虛擬音效卡。開啟 dmg，把 VisionMPV.app 拖到“應用程式”再開啟。Apple 晶片的 Mac 接杜比視界電視、直通 E-AC3 / TrueHD 全景聲是實驗功能；RTX HDR、madVR、ASIO 和補幀只有 Windows 版有。快捷鍵裡的 Ctrl 多數換成 ⌘（如 ⌘O 開啟檔案），W、T、K、F 等單鍵和 Windows 一樣。
- **Android TV / Apple TV**：全程遙控器操作，自動匹配影格率和動態範圍，HDMI 聲音直通；可以獨立當影院用，也能連電腦共用片庫。
- **Android / iOS 手機**：可以單獨當播放器用，也可以連上電腦上的視界 MPV，直接看電腦上的海報牆片庫，或給電視版當遙控器。

### 核對檔案

每個檔案的 SHA-256 顯示在發布頁 Assets 裡檔名旁邊，下載後算一下對得上就行。Windows 用 PowerShell，Mac 用“終端”：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.39.7.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.39.6_macOS_arm64.dmg
```

## 常用按鍵（電腦版）

| 按鍵 | 功能 | 按鍵 | 功能 |
| --- | --- | --- | --- |
| W | 海報牆 | T | 電視直播 |
| G | 音樂庫 | O | 開啟檔案 |
| A | 選音軌 | J | 選字幕 |
| H | 近期播放 | P | 播放清單 |
| I | 資訊面板 | K | 設定 |
| F | 全螢幕 / 視窗 | Ctrl+K（Mac 為 ⌘K） | 在設定裡搜尋 |

按鍵都能在設定裡改。

## 交流群

想第一時間試新功能、直接和開發者交流，歡迎加入內測 QQ 群。新版本會先發到這裡，遇到問題或有建議也可以直接在群裡說。

**視界 MPV 內測群：1134179548**（[點擊入群](https://qm.qq.com/q/QxBn8Zl2Eu)）

**Telegram**：[頻道](https://t.me/VisionMPV) 看更新，[群組](https://t.me/VisionMPV1) 裡交流和回饋。

也可以用微信掃描 QR Code 加入內測微信群（QR Code 1 月 5 日前有效，過期請先加 QQ 群）：

<img src="screenshots/wechat-group.png" width="220" alt="視界 MPV 內測微信群 QR Code">

遇到問題也可以到 [官網回饋頁](https://mpv.xiuzhentang.com/feedback.html) 提交；在應用裡點「右鍵 → 回報問題（上傳日誌）」最快，會給你一個編號，回饋時報上它。也可以匯出日誌自己附上。發出前請先看看日誌裡有沒有要隱藏的個人資訊。

## Star History

<a href="https://star-history.com/#sunweike/VisionMPV&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date&theme=dark">
    <img src="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date" alt="視界 MPV 的 Star 趨勢" width="100%">
  </picture>
</a>

## 致謝

視界 MPV 站在這些開源專案的肩膀上：

- [mpv](https://mpv.io)：播放器核心；[FFmpeg](https://ffmpeg.org)、[libplacebo](https://code.videolan.org/videolan/libplacebo)、[libbluray](https://code.videolan.org/videolan/libbluray)
- [CB1](https://github.com/CroqueMr/CB1)（CroqueMr）：杜比視界重建與 CB1 NScale 超解析度著色器
- [Kodi](https://kodi.tv) 杜比視界測試分支（dane-9）：杜比視界隧道打包與 NVIDIA 輸出
- [Omniphony](https://github.com/mgth/Omniphony)、[mpv-omniphony](https://github.com/mgth/mpv) 與 [harletty-bridge](https://github.com/harletty/harletty-bridge)：全景聲渲染與 Dolby / DTS / IAMF 解碼橋
- [uosc](https://github.com/tomasklaen/uosc)、[thumbfast](https://github.com/po5/thumbfast)：播放介面與進度條縮圖
- davs2、uavs3d：AVS2 / AVS3 解碼

部分程式碼採用 [mpv-Yaozhi](https://github.com/Yaozhil/mpv-Yaozhi/tree/main)（Yaozhil），歡迎大家前往體驗。

各元件的許可證與來源隨安裝檔放在 `licenses/`。

本軟體只是播放工具，不提供任何影視內容；電腦和手機遙控截圖裡的影片、專輯、頻道都是虛構的，其餘截圖中的海報和畫面僅作介面展示，片庫內容與直播源由使用者自行設定。Dolby、Dolby Vision、Dolby Atmos 是 Dolby Laboratories 的商標；DTS:X 是 DTS, Inc. 的商標；NVIDIA、RTX 是 NVIDIA Corporation 的商標。本軟體與上述公司及 mpv 官方無關。
