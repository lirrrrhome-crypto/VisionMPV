# 视界 MPV（VisionMPV）· 全平台杜比视界播放器

**语言**：简体中文 · [繁體中文](README.zh-Hant.md) · [English](README.en.md)

为电视、投影和家庭影院做的影音播放器，电脑、手机、平板、电视都能用：**Windows、macOS（Apple 芯片）、Android 手机 / 平板、iOS、Android TV**，另有 Linux 测试版（AppImage）。基于 mpv，主打杜比视界、HDR、蓝光原盘和全景声；片库做成海报墙，遥控器、键鼠和手机都能操作。免费使用。

> 当前发布版本：**v1.38.14**（Windows、macOS、Android、Android TV、Apple TV、Linux 测试版；iOS 沿用 v1.38.13）。本仓库只发布应用介绍和安装包，源码计划后续整理上传。暂未附开源许可证，软件及素材的使用权限以作者后续说明为准。

## 主要功能

- **海报墙片库**：本地文件夹、NAS、网盘里的电影、剧集和音乐合成一个海报墙，读取 NFO 与封面，记住观看进度，追剧连播，跳过片头片尾。
- **媒体服务器**：Emby、Jellyfin、Plex、飞牛影视可以加好几台合成一个片库，进度、已看和收藏同步回服务器；同一部片有多个版本时可以自己选。
- **网盘与 NAS**：115、夸克、UC、阿里、百度、123 等网盘扫码或登录添加，生成 STRM 入库后直接播放；SMB、WebDAV、NFS 的 NAS 填 IP 就能加。
- **蓝光与 DVD**：直接播放 ISO、BDMV 和 VIDEO_TS，支持原盘菜单（含 BD-J）、章节和多版本原盘。
- **杜比视界与 HDR**：视界原生或 CB1 映射，双层杜比视界 FEL 合成，A/B 画质对比（一键切换或左右分屏）；Windows 上可在兼容的显卡和电视上直出杜比视界。
- **画质增强**：AI 超分、显卡视频超分、运动插帧、SDR 转 HDR、显示器校准，可选 madVR（Windows）。
- **声音**：全景声 / DTS:X 渲染、源码直通功放、低音补偿（BEQ）。
- **字幕与弹幕**：在线下载字幕、双语字幕、字幕进黑边、换字体；B 站等弹幕。
- **电视直播与音乐**：导入频道列表和节目单，支持回看；音乐专辑和歌词。
- **遥控与多设备**：电视遥控器、同一局域网的手机遥控，设置可备份，多台设备同步进度。

## 界面预览

| 首页 | 海报墙 |
| --- | --- |
| ![应用首页](screenshots/应用首页.png) | ![海报墙](screenshots/海报墙主页面1.png) |

![电视直播](screenshots/电视直播页.png)

## 下载

在 [Releases](../../releases) 下载，或到官网 <https://mpv.xiuzhentang.com>。

| 平台 | 文件 | 发布页 | 说明 |
| --- | --- | --- | --- |
| Windows 10 / 11 x64 | `VisionMPV_Setup_v1.38.14.exe` | [v1.38.14](../../releases/latest) | 安装程序 |
| Windows 10 / 11 x64 | `VisionMPV_v1.38.14.zip` | [v1.38.14](../../releases/latest) | 便携压缩包，解压即用 |
| macOS（Apple 芯片） | `VisionMPV_v1.38.14_macOS_arm64.dmg` | [v1.38.14](../../releases/latest) | 已通过苹果公证 |
| Android 手机 / 平板 | `VisionMPV-Android-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | arm64-v8a + armeabi-v7a |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.38.13-unsigned.ipa` | [mobile-v1.38.13](../../releases/tag/mobile-v1.38.13) | 未签名，需自签 / TrollStore / SideStore |
| Android TV | `VisionMPV-AndroidTV-v1.38.14.apk` | [v1.38.14](../../releases/tag/v1.38.14) | 电视大屏版，原生 4K 界面 |
| Apple TV（tvOS） | `VisionMPV-tvOS-arm64-v1.38.14-b13-unsigned.ipa` | [v1.38.14](../../releases/tag/v1.38.14) | 未签名，需自签 / TrollStore / SideStore |
| Linux x86_64 | `VisionMPV_v1.38.14_Linux_x86_64.AppImage` | [v1.38.14](../../releases/tag/v1.38.14) | 测试版 AppImage（glibc 2.39+，如 Ubuntu 24.04；需 WebKitGTK 4.1），未在真实桌面验证 |

已安装的 Windows 和 Mac 版会提示更新，可以在应用里一键升级。

### 各平台说明

- **Windows**：安装版和便携版的设置互不影响。杜比视界电视直出、RTX HDR、ASIO、madVR 只在 Windows 上有。
- **macOS**：需要 M 系列芯片和 macOS 26 或更新版本，不支持 Intel 芯片的 Mac。打开 dmg，把 VisionMPV.app 拖到“应用程序”再打开。暂不支持杜比视界电视直出、RTX HDR、ASIO 和 TrueHD / DTS-HD 源码直通。快捷键里的 Ctrl 多数换成 ⌘（如 ⌘O 打开文件），W、T、K、F 等单键和 Windows 一样。
- **Android / iOS / Android TV**：可以单独当播放器用，也可以连上电脑上的视界 MPV，直接看电脑上的海报墙片库。

### 核对文件

每个文件的 SHA-256 显示在发布页 Assets 里文件名旁边，下载后算一下对得上就行。Windows 用 PowerShell，Mac 用“终端”：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.14.exe -Algorithm SHA256
```

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.14_macOS_arm64.dmg
```

杜比视界直出、全景声、原盘菜单等功能要看硬件、系统和片源；播放时按 **I** 能看到实际的输出方式。

## 常用按键（电脑版）

| 按键 | 功能 | 按键 | 功能 |
| --- | --- | --- | --- |
| W | 海报墙 | T | 电视直播 |
| O | 打开文件 | H | 近期播放 |
| A | 选音轨 | J | 选字幕 |
| I | 信息面板 | K | 设置 |
| F | 全屏 / 窗口 | Ctrl+K（Mac 为 ⌘K） | 在设置里搜索 |

按键都能在设置里改。各平台的功能见 [功能介绍](docs/功能介绍.md)，具体用法见 [使用指南](https://mpv.xiuzhentang.com/guide)。

## 反馈

源码计划后续上传，目前仓库用于发布应用介绍和安装包。遇到问题可以在应用里用「反馈与诊断」导出日志，附上版本、片源类型、显卡和显示设备一起反馈；发出前请先看看日志里有没有要隐藏的个人信息。
