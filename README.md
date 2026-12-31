<div align="center">

<img src="screenshots/logo.png" width="96" alt="视界 MPV 图标">

# 视界 MPV

**把影院搬进客厅的全平台播放器**

杜比视界 · HDR · 全景声 · 海报墙 · 网盘 / NAS / 媒体服务器

[![最新版本](https://img.shields.io/github/v/release/sunweike/VisionMPV?label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&color=4f7cff)](../../releases)
[![下载量](https://img.shields.io/github/downloads/sunweike/VisionMPV/total?label=%E4%B8%8B%E8%BD%BD%E9%87%8F&color=2ea44f)](../../releases)
[![Stars](https://img.shields.io/github/stars/sunweike/VisionMPV?label=Stars&color=f5b400)](../../stargazers)
[![免费使用](https://img.shields.io/badge/%E8%B4%B9%E7%94%A8-%E5%85%8D%E8%B4%B9-26a269)](#下载)
<br>
[![平台](https://img.shields.io/badge/%E5%B9%B3%E5%8F%B0-Windows%20%7C%20macOS%20%7C%20Android%20%7C%20iOS%20%7C%20Apple%20TV%20%7C%20Android%20TV-6f42c1)](#全平台)
[![TestFlight](https://img.shields.io/badge/TestFlight-iPhone%20%2F%20Apple%20TV-0d96f6?logo=apple&logoColor=white)](https://testflight.apple.com/join/upbqMNuP)
[![QQ 群](https://img.shields.io/badge/QQ%20%E7%BE%A4-1134179548-12b7f5?logo=tencentqq&logoColor=white)](https://qm.qq.com/q/QxBn8Zl2Eu)
[![Telegram](https://img.shields.io/badge/Telegram-VisionMPV-26a5e4?logo=telegram&logoColor=white)](https://t.me/VisionMPV)

**简体中文** · [繁體中文](README.zh-Hant.md) · [English](README.en.md)

[官网](https://mpv.xiuzhentang.com) · [下载](#下载) · [使用指南](https://mpv.xiuzhentang.com/guide) · [功能介绍](docs/功能介绍.md) · [语音与助手接口](docs/语音与助手接口.md) · [交流群](#交流群)

<img src="screenshots/hero.jpg" width="100%" alt="视界 MPV 在电脑、Apple TV 和手机上的界面">

</div>

视界 MPV 是基于 mpv 的家庭影院播放器，**免费使用**。电脑、电视、手机都能装：**Windows、macOS（Apple 芯片 / Intel）、Android TV、Apple TV、iPhone / iPad、Android 手机 / 平板**，Xbox 版已在微软商店上线。家里的片子自动整理成海报墙，再用最好的画面和声音放出来；遥控器、键鼠、手机都能操作，各平台跟着同一个版本号持续更新。

> 当前发布版本：**v1.39.7**（Windows、macOS v1.39.6；手机和电视版见 [下载](#下载)）。本仓库只发布应用介绍和安装包，源码计划后续整理上传。暂未附开源许可证，软件及素材的使用权限以作者后续说明为准。

## 亮点

| | |
| --- | --- |
| **杜比视界** | 双层 Profile 7 FEL 在本机软合成（视界 CB1 杜比影院引擎，保留 L2 / L8 动态元数据、按 L5 去黑边）；单层 Profile 5 / 8 直通，原生杜比视界信号交给电视。 |
| **HDR 与全景声** | HDR10、HDR10+、HLG 按屏幕能力输出或换算；全景声、DTS:X 可 HDMI 源码直通给功放，电脑还能渲染到 5.1 – 9.1.6 音箱布局。 |
| **网盘中心** | 115、阿里云盘、夸克、UC、百度、123、天翼、移动云盘、联通云盘、迅雷、谷歌云盘等，扫码或登录后直接加进海报墙，不用先下载。 |
| **NAS 与媒体服务器** | SMB、WebDAV、NFS 填 IP 就能加；AList / OpenList、STRM 直接播；Emby、Jellyfin、Plex、飞牛影视、绿联云影视直连，可多台合成一个片库。 |
| **海报墙与刮削** | 自动下载海报、简介、演员，读取本地 NFO；4K / HDR / 杜比视界角标、多版本选择、剧集封面写着还剩几集没看；认错片一键重新匹配。首页每一行都能自己排。 |
| **音乐库** | 听歌有自己的一页：封面墙、唱片架、曲目单、唱机、Cover Flow 五种样子，电脑文件夹、网盘、NAS、Emby / Jellyfin / Plex 和有 Subsonic 接口的音乐服务器里的歌都能放进来，边放边翻专辑。歌词能逐字扫光，播放页可以自己搭。（电脑） |
| **欢唱K歌** | 用自己的歌和 MV 在家唱，手机扫码一起点歌，能压低人声、切原唱、升降调。电脑、安卓电视和手机都能唱；AI 伴奏在自己的设备上做，歌不会传到网上。 |
| **画面工坊** | 觉得画面太暗、太亮、颜色不对，边放边调，存成自己的，下次自动套用。（电脑） |
| **直播、遥控与多语言** | 导入 M3U / TXT 直播源，节目单与回看；手机扫码就是遥控器；界面有简体中文、繁體中文、English。 |

## 全平台

| 平台 | 状态 | 安装 | 说明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | 正式版 | [安装程序 / 便携版](#下载) | 功能最全：杜比视界电视直出、RTX HDR、全景声渲染、ASIO、蓝光原盘菜单 |
| macOS 14+（Apple 芯片） | 正式版 | [dmg，已通过苹果公证](#下载) | 和 Windows 同一套界面与片库 |
| macOS 14+（Intel） | 正式版 | [dmg，已通过苹果公证](#下载) | 暂不含全景声渲染和多声道虚拟声卡 |
| Android TV / 电视盒子 | 正式版 | [APK](#下载) | 原生 4K 遥控器界面，杜比视界软合成与直通、帧率匹配；内置蓝光菜单，带 Java 菜单的蓝光不用另装扩展包 |
| Apple TV（tvOS） | TestFlight 公测 | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | 内置本机独立引擎，不开电脑也能用 |
| iPhone / iPad | TestFlight 公测 | [TestFlight](https://testflight.apple.com/join/upbqMNuP) | 独立看片，也能当电视和电脑的遥控器 |
| Android 手机 / 平板 | 正式版 | [APK](#下载) | 独立看片，也能当遥控器 |
| Xbox | 正式版 | [微软商店](https://apps.microsoft.com/detail/9mz46148jjqs) | 手柄操作的大屏界面 |
| Linux x86_64 | 测试版 | [AppImage](#下载) | 未在真实桌面验证 |

手机、电视版可以单独当播放器用，也可以连上电脑上的视界 MPV，共用电脑的海报墙片库、互相遥控。

## 界面预览

### 电视（Apple TV 4K 实机录屏）

<img src="screenshots/appletv-coverflow.webp" width="100%" alt="Apple TV 上的 3D 封面流">

| 首页 | 海报墙 |
| --- | --- |
| <img src="screenshots/tv-home.jpg" alt="电视版首页"> | <img src="screenshots/tv-poster-wall.jpg" alt="电视版海报墙：按类型、年份、地区筛选"> |
| **详情页** | **播放控制** |
| <img src="screenshots/tv-detail.jpg" alt="电视版详情页：标出片源格式"> | <img src="screenshots/tv-player.jpg" alt="电视版播放控制栏"> |

### 电脑（Windows / macOS）

| 海报墙首页 | 详情页 |
| --- | --- |
| <img src="screenshots/pc-poster-home.jpg" alt="电脑版海报墙首页"> | <img src="screenshots/pc-detail.jpg" alt="电脑版详情页"> |
| **片库** | **播放与设置** |
| <img src="screenshots/pc-poster-grid.jpg" alt="电脑版片库"> | <img src="screenshots/pc-player-settings.jpg" alt="电脑版播放中打开设置"> |
| **电视直播** | **蓝光原盘菜单** |
| <img src="screenshots/pc-live-tv.jpg" alt="电视直播频道墙"> | <img src="screenshots/pc-bluray-menu.jpg" alt="蓝光原盘菜单"> |
| **音乐库** | **正在播放** |
| <img src="screenshots/pc-music.jpg" alt="音乐库的封面墙"> | <img src="screenshots/pc-music-now.jpg" alt="正在播放：大封面和歌词"> |
| **画面工坊** | **特效字幕工坊**（示例画面，译文位置手动微调过） |
| <img src="screenshots/pc-studio.jpg" alt="画面工坊：亮度曲线、滑块和正在放的画面并排"> | <img src="screenshots/pc-assfx.jpg" alt="特效字幕：画面里的外文翻译成中文"> |

### 手机遥控

<img src="screenshots/phone-remote.jpg" width="100%" alt="手机遥控：方向键、选片、调画面和声音">

## 杜比视界与 HDR

<table>
<tr>
<td width="50%"><img src="screenshots/tv-dolby-vision.jpg" alt="Apple TV 设置中心：视界 CB1 杜比影院引擎、Profile 7 双层 FEL"></td>
<td width="50%"><img src="screenshots/pc-dv-settings.jpg" alt="电脑版播放时按 K，杜比视界的每一项都能单独改"></td>
</tr>
</table>

- **双层杜比视界（Profile 7 FEL / MEL）本机软合成**：视界 CB1 杜比影院引擎重建增强层，保留 L2 / L8 动态元数据，按 L5 信息去黑边。Windows、macOS、Android TV、Apple TV 都能用。
- **安卓电视上合成两层，照常亮杜比标**（实验）：由电视自己的杜比解码器把基础层和增强层合起来，默认开启；合不了会自动改回单层杜比，并写明原因。能不能用要看电视和片源。
- **单层杜比视界（Profile 5 / 8）直通**：电视版把原生杜比视界信号交给电视；Windows 上用 NVIDIA 显卡（部分 AMD 显卡为实验功能）连杜比视界电视也能直出，电视进入杜比模式。
- Apple 芯片的 Mac 接杜比视界电视时，也能让电视进入杜比视界（实验功能，要看电视和连接方式）。
- 其他情况按屏幕能力换算成 HDR10 或普通画面，不黑屏；HDR10、HDR10+、HLG 都能播，普通片可用 RTX HDR（Windows · RTX 显卡）或 CB1 转成 HDR。
- 按片源自动切换刷新率（23.976 / 24 / 50 / 59.94 / 60 Hz）和动态范围；播放时按 **I** 能看到实际输出方式。

杜比视界直出、全景声、原盘菜单等要看硬件、系统和片源。CB1 是兼容实现，不是杜比认证的解码器。

## 功能一览

下面标「电脑」的只有 Windows 和 macOS 有，标「Windows」的只有 Windows 有。

<details open>
<summary><b>片库与找片</b></summary>

- **海报墙**：本地文件夹、移动硬盘、NAS、网盘里的电影和剧集合成一个海报墙，自动下载海报、简介和演员，也能读取本地 NFO 与封面。
- 分类、搜索、收藏，按年份、标签、地区、语言筛选，「今晚看什么」随机推荐；片库再大也分批读取、缓存海报。
- 加文件夹时可以选电影、剧集、动漫、综艺、纪录片、演唱会、家庭视频或自定义，海报墙自动分好栏。（电脑）
- **首页自己排**：每一行都能拖动排序、显示或隐藏，有现成的预设；不改就和原来一样。（电脑、安卓电视、手机）
- 不想看到的影片可以隐藏，在「已隐藏的影片」里随时恢复。（电脑）
- 认错片、没海报时有「需要处理」清单和片库体检，可以重新匹配；软件整理出来的文件夹名会一起改，原片不动。
- 同一部片有 4K、1080p、杜比视界等多个版本时可以自己选，选过的会记住。
- 续播、追剧连播（每季记住音轨和字幕），自动识别并跳过片头片尾；没开自动跳过时，电脑上会出现「跳过片头」「跳过片尾」按钮。
- 「一键散场」：停止播放、同步进度，接着让电脑睡眠或定时关机。（电脑）
- **观影日记**：看完自动记一笔，可以打半星、写感想，也能手动添加在影院看的片子；每月、每年有观影报告，能存成一张长图。

</details>

<details open>
<summary><b>网盘、NAS 与媒体服务器</b></summary>

- **网盘中心**：115、阿里云盘、夸克、UC、百度、123、天翼、移动云盘、联通云盘、迅雷、谷歌云盘等，扫码或登录后直接加进海报墙；定时同步新片，115 可以实时监听。
- **NAS**：填 IP 就能加，自动识别 SMB、WebDAV、NFS。
- **AList / OpenList**：挂载目录和 STRM 片子直接播放网盘地址。
- **媒体服务器**：Emby、Jellyfin、Plex、飞牛影视、绿联云影视直连，可以同时连好几台合成一个片库，进度、已看和收藏同步回服务器。
- **整理与刮削**：网盘片自动归类改名，只动本机索引文件，不改网盘原文件。（电脑）
- 网盘挂成本机磁盘，或通过 WebDAV 共享给家里其他设备。（电脑）
- 在家用内网地址，出门用外网地址：NAS 和服务器可以再填一个外网地址，家里的连不上时自动换过去。（电脑）

</details>

<details>
<summary><b>画质增强</b></summary>

- AI 放大（FSRCNNX、CB1 NScale、Anime4K 等）、锐化、降噪、去色带。（电脑）
- 显卡视频超分：NVIDIA RTX、Intel。（Windows）
- 补帧：24 帧补到 48 / 60 帧，可选 RIFE、TensorRT RTX、AMD FRC，兼容 SVP。（Windows · 试验中）
- 显示器一键优化、按片子类型的画面校准、ICC / 3D LUT 专业校色、2.35:1 宽银幕幕布。（电脑）
- **A/B 画质对比**和**实时调画面**：两套设置一键来回切或左右分屏，边看边调亮度、色彩和 HDR 映射。（电脑）
- **画面工坊**：一个单独的窗口，边放边调亮度曲线、曝光、阴影、高光和色彩，每一项都写明调高会怎样；和原画来回切或左右分屏，存成自己的配置，按片子种类和屏幕自动套用。手机上也能调。（电脑）

</details>

<details>
<summary><b>声音</b></summary>

- **音响预设**：电视喇叭、回音壁、家庭影院、耳机、功放，一键设好。
- **HDMI 源码直通**：功放直接解码杜比全景声、DTS:X。
- **DSD 原样直通（DoP）**：把 DSD 歌曲原样交给支持 DoP 的解码器或功放，默认关闭。（电脑）
- **全景声渲染**：把 Atmos、DTS:X、IAMF 渲染到你家的音箱布局，支持 5.1 到 9.1.6 摆位校准、每只音箱的房间校正和 VST3 插件。（电脑）
- 立体声上混成环绕声、5.1 / 7.1 补出天空声道，耳机虚拟环绕；可选的「视界智能上混」尽量把对白留在中置，默认关闭。（电脑）
- 用光纤接功放时，可以把多声道声音实时转成 AC-3 5.1，默认关闭；也支持没有中置和低音炮的 4.0 音箱。（电脑）
- **BEQ 低频补偿**：按片自动加载爱好者制作的超低频补偿曲线。（电脑）
- 音画同步：按片源类型、每台电视分别设延迟，本片也能临时微调。

</details>

<details>
<summary><b>播放、字幕与弹幕</b></summary>

- 蓝光 ISO / BDMV、DVD VIDEO_TS 直接播放，支持原盘菜单（含 BD-J）、章节和多版本原盘；NAS 和网盘上的 ISO、蓝光文件夹也能进菜单（电脑）。加密盘需自备密钥库。
- 一张光盘里有好几集的电视剧，按集列出来，点第几集就放第几集。（电脑）
- 放到一半断线会停在原处，点「重试」从断开的地方接着放，不会误记成看完。（电脑）
- 侧边播放列表、章节、书签、AB 循环、画中画；粘贴 B 站、YouTube 等链接，用播放器的画质和声音设置来播。（电脑）
- 外挂字幕自动加载，按简体、繁体、双语、英文偏好选择，双字幕同屏；字幕字体可以选粗细（电脑）；没字幕时自动在线匹配。
- AI 把字幕翻译成双语（用你自己的翻译服务，消耗自己的 AI 额度，本机 Ollama 也行）；HDR 片里字幕不刺眼。
- **翻译字幕可以不用 AI**：用下载好的本地模型，或 Mac 系统自带的翻译，字幕不会发给 AI 服务；看外语直播也能实时翻译文字字幕（Windows 上要用自己的 AI 服务）。（电脑）
- **AI 特效字幕**（实验）：识别画面上的招牌、信件、屏幕文字，生成跟着画面走的翻译特效字幕，能指定人名地名的译法，可以边看边生成。（电脑）
- 弹幕：样式、过滤词、占屏比例都能调。

</details>

<details>
<summary><b>电视直播、遥控与多设备</b></summary>

- 导入 M3U / TXT 或订阅直播源，频道墙、多线路检测、EPG 节目单、回看；也能导入 Emby / Jellyfin 的直播频道。
- **音乐库**：从首页卡片或按 G 打开，按专辑、歌手、歌曲和播放列表找歌；五种样子随时换，能把整个屏幕变成封面来逛；封面和歌词先用歌曲自带的，缺的联网补。（电脑）
- **歌词逐字扫光**：唱到哪里亮到哪里，也可以整行亮起。（电脑、安卓电视、手机）
- **播放页自己搭**：黑胶唱片、指针表、频谱、波形和歌词，想放什么就放什么，能存下自己的搭配。（电脑）
- **欢唱K歌**：音乐库里的歌、演唱会和 MV 都能唱，电脑上还能点 YouTube 和 B 站的歌；手机扫码点歌。（电脑、安卓电视、手机）
- **手机当话筒和打分**：视界手机 App 就是话筒，人声从音响出来，有 AI 伴奏的歌能打分；声音不录、不存、不上传。（Windows、安卓电视）
- **手机遥控**：手机扫电脑上的二维码就能选片、换台、调画面和声音（电脑）；手机 App 也能遥控电视版，打字搜索直接推到电视。
- 实体遥控器、鼠标侧键、键盘按键都能自定义。
- **语音与助手接口**（实验）：iPhone 一键导入 Siri 快捷指令；也可以用 Home Assistant、脚本或自己的 AI 助手让电脑找片、播放和遥控，见 [接口说明](docs/语音与助手接口.md)。（电脑）
- 进度和收藏可以用匿名云同步、WebDAV、Trakt 在多台设备间同步。
- 添加过的网盘、NAS、服务器和整理好的片库资料也能同步，不用每台再弄一遍；默认关闭，网盘要在每台设备上各自登录一次。

</details>

<details>
<summary><b>设置、更新与隐私</b></summary>

- 所有设置在一个窗口里，可以搜索；第一次使用有 3 步向导，选好屏幕、音响、片源就配好了。
- 界面有简体中文、繁體中文和 English。
- 一键更新，可选稳定版或抢先版；设置可以备份和恢复。
- 不偷偷上传数据：检查更新只读版本号，日志只有你点了才上传，匿名诊断默认关闭。

</details>

完整功能清单见 [功能介绍](docs/功能介绍.md)，具体用法见 [使用指南](https://mpv.xiuzhentang.com/guide)。

## 下载

在 [Releases](../../releases) 下载，或到官网 <https://mpv.xiuzhentang.com>。

| 平台 | 文件 | 发布页 | 说明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.39.7.exe` | [v1.39.7](../../releases/latest) | 安装程序 |
| Windows 10 / 11 x64 | `VisionMPV_v1.39.7.zip` | [v1.39.7](../../releases/latest) | 便携压缩包，解压即用 |
| macOS（Apple 芯片） | `VisionMPV_v1.39.6_macOS_arm64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | 已通过苹果公证 |
| macOS（Intel 芯片） | `VisionMPV_v1.39.6_macOS_x86_64.dmg` | [v1.39.6](../../releases/tag/v1.39.6) | 已通过苹果公证 |
| Android TV | `VisionMPV-AndroidTV-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | 电视大屏版，原生 4K 界面 |
| Android 手机 / 平板 | `VisionMPV-Android-v1.39.7.apk` | [v1.39.7](../../releases/tag/v1.39.7) | arm64-v8a + armeabi-v7a |
| Apple TV / iPhone / iPad | TestFlight | [加入测试](https://testflight.apple.com/join/upbqMNuP) | 推荐，自动更新；安装方法见下 |
| Apple TV（tvOS） | `VisionMPV-tvOS-arm64-v1.39.4-b37-unsigned.ipa` | [v1.39.4](../../releases/tag/v1.39.4) | 未签名，需自签 / TrollStore / SideStore |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.39.7-unsigned.ipa` | [v1.39.7](../../releases/tag/v1.39.7) | 未签名，需自签 / TrollStore / SideStore |
| Xbox | 微软商店 | [视界 MPV](https://apps.microsoft.com/detail/9mz46148jjqs) | 在 Xbox 的微软商店搜索「视界 MPV」安装 |
| Linux x86_64 | `VisionMPV_v1.38.15_Linux_x86_64.AppImage` | [v1.38.15](../../releases/tag/v1.38.15) | 测试版 AppImage（glibc 2.39+，如 Ubuntu 24.04；需 WebKitGTK 4.1），未在真实桌面验证 |

已安装的 Windows 和 Mac 版会提示更新，可以在应用里一键升级。

### Apple TV 和 iPhone：用 TestFlight 安装

1. 在 iPhone 上安装苹果的 **TestFlight** App，然后打开邀请链接 <https://testflight.apple.com/join/upbqMNuP>，点「接受」。
2. iPhone 上直接在 TestFlight 里安装视界 MPV。
3. Apple TV：确认登录的是同一个 Apple ID，打开 Apple TV 上的 TestFlight App，就能看到视界 MPV，点「安装」。

TestFlight 版有新版本时会自动提示更新。

### 各平台说明

- **Windows**：安装版和便携版的设置互不影响。杜比视界电视直出、RTX HDR、ASIO、madVR 只在 Windows 上有。
- **macOS**：需要 macOS 14 或更新版本；Apple 芯片（M 系列）和 Intel 芯片的 Mac 各有一个安装包，Intel 版暂不含全景声渲染（Omniphony）和多声道虚拟声卡。打开 dmg，把 VisionMPV.app 拖到“应用程序”再打开。Apple 芯片的 Mac 接杜比视界电视、直通 E-AC3 / TrueHD 全景声是实验功能；RTX HDR、madVR、ASIO 和补帧只有 Windows 版有。快捷键里的 Ctrl 多数换成 ⌘（如 ⌘O 打开文件），W、T、K、F 等单键和 Windows 一样。
- **Android TV / Apple TV**：全程遥控器操作，自动匹配帧率和动态范围，HDMI 声音直通；可以独立当影院用，也能连电脑共用片库。
- **Android / iOS 手机**：可以单独当播放器用，也可以连上电脑上的视界 MPV，直接看电脑上的海报墙片库，或给电视版当遥控器。

### 核对文件

每个文件的 SHA-256 显示在发布页 Assets 里文件名旁边，下载后算一下对得上就行。Windows 用 PowerShell，Mac 用“终端”：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.39.7.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.39.6_macOS_arm64.dmg
```

## 常用按键（电脑版）

| 按键 | 功能 | 按键 | 功能 |
| --- | --- | --- | --- |
| W | 海报墙 | T | 电视直播 |
| G | 音乐库 | O | 打开文件 |
| A | 选音轨 | J | 选字幕 |
| H | 近期播放 | P | 播放列表 |
| I | 信息面板 | K | 设置 |
| F | 全屏 / 窗口 | Ctrl+K（Mac 为 ⌘K） | 在设置里搜索 |

按键都能在设置里改。

## 交流群

想第一时间试新功能、直接和开发者交流，欢迎加入内测 QQ 群。新版本会先发到这里，遇到问题或有建议也可以直接在群里说。

**视界 MPV 内测群：1134179548**（[点击入群](https://qm.qq.com/q/QxBn8Zl2Eu)）

**Telegram**：[频道](https://t.me/VisionMPV) 看更新，[群](https://t.me/VisionMPV1) 里交流和反馈。

也可以用微信扫码加入内测微信群（二维码 1 月 5 日前有效，过期请先加 QQ 群）：

<img src="screenshots/wechat-group.png" width="220" alt="视界 MPV 内测微信群二维码">

遇到问题也可以到 [官网反馈页](https://mpv.xiuzhentang.com/feedback.html) 提交；在应用里点「右键 → 上报问题（上传日志）」最快，会给你一个编号，反馈时报上它。也可以导出日志自己附上。发出前请先看看日志里有没有要隐藏的个人信息。

## Star History

<a href="https://star-history.com/#sunweike/VisionMPV&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date&theme=dark">
    <img src="https://api.star-history.com/svg?repos=sunweike/VisionMPV&type=Date" alt="视界 MPV 的 Star 趋势" width="100%">
  </picture>
</a>

## 致谢

视界 MPV 站在这些开源项目的肩膀上：

- [mpv](https://mpv.io)：播放器核心；[FFmpeg](https://ffmpeg.org)、[libplacebo](https://code.videolan.org/videolan/libplacebo)、[libbluray](https://code.videolan.org/videolan/libbluray)
- [CB1](https://github.com/CroqueMr/CB1)（CroqueMr）：杜比视界重建与 CB1 NScale 超分着色器
- [Kodi](https://kodi.tv) 杜比视界测试分支（dane-9）：杜比视界隧道打包与 NVIDIA 输出
- [Omniphony](https://github.com/mgth/Omniphony)、[mpv-omniphony](https://github.com/mgth/mpv) 与 [harletty-bridge](https://github.com/harletty/harletty-bridge)：全景声渲染与 Dolby / DTS / IAMF 解码桥
- [uosc](https://github.com/tomasklaen/uosc)、[thumbfast](https://github.com/po5/thumbfast)：播放界面与进度条缩略图
- davs2、uavs3d：AVS2 / AVS3 解码

部分代码采用 [mpv-Yaozhi](https://github.com/Yaozhil/mpv-Yaozhi/tree/main)（Yaozhil），欢迎大家前去体验。

各组件的许可证与来源随安装包放在 `licenses/`。

本软件只是播放工具，不提供任何影视内容；电脑和手机遥控截图里的影片、专辑、频道都是虚构的，其余截图中的海报和画面仅作界面展示，片库内容与直播源由使用者自行配置。Dolby、Dolby Vision、Dolby Atmos 是 Dolby Laboratories 的商标；DTS:X 是 DTS, Inc. 的商标；NVIDIA、RTX 是 NVIDIA Corporation 的商标。本软件与上述公司及 mpv 官方无关。
