# 视界 MPV（VisionMPV）· 杜比视界播放器

面向电视、投影和家庭影院的影音播放器，全面支持 Windows、macOS（Apple 芯片）、Linux、Android 手机/平板、iOS 与 Android TV 大屏。可用遥控器浏览海报墙、选集、续播和切换直播频道，也支持在电脑上拖放文件、调整字幕与画质。

> 当前发布版本：Windows、macOS 和 Android 手机 / 平板 **v1.38.9**（iOS 为 **v1.38.8**，Android TV / Linux 为 **v1.38.7**）。本仓库先提供应用介绍和安装包；源码计划后续整理上传。暂未附开源许可证，软件及素材的使用权限以作者后续说明为准。

## 主要功能

- **片库与播放**：本地电影、剧集和音乐海报墙；读取 NFO 与封面；观看进度、书签、进度预览、追剧连播和片头片尾跳过。
- **Emby**：连接媒体库，按设置同步观看进度、已看状态与收藏；可优先读取映射的本地或共享路径。
- **蓝光与 DVD**：打开 ISO、BDMV 或 VIDEO_TS；在兼容的原盘上使用光盘菜单。
- **杜比视界与 HDR**：针对不同片源选择输出或映射方案；在兼容的 NVIDIA HDMI 链路上向支持标准杜比视界的电视输出画面及动态元数据。具体支持取决于片源、显卡、驱动、连接链路和显示设备。
- **音频**：全景声渲染、mpv 原生解码或源码直通；按扬声器布局及设备能力选择 HDMI、ASIO 等输出。
- **电视直播**：导入自备频道列表和节目单，浏览频道、切换线路，并在直播源支持时使用回看。
- **遥控与设置**：电视遥控器操作、同一局域网的手机遥控、浏览器设置中心、配置备份和中文播放信息面板。

更完整的功能与操作入口见 [详细功能介绍](docs/功能介绍.md)。

## 界面预览

| 首页 | 海报墙 |
| --- | --- |
| ![应用首页](screenshots/应用首页.png) | ![海报墙](screenshots/海报墙主页面1.png) |

![电视直播](screenshots/电视直播页.png)

## 下载与使用

在 [Releases](../../releases/tag/v1.38.9) 下载 Windows、macOS 和 Android **v1.38.9 正式版**。iOS 下载见 [v1.38.8](../../releases/tag/v1.38.8)，Android TV 与 Linux 下载见 [v1.38.7](../../releases/tag/v1.38.7)。

| 平台 | 文件 | 说明 |
| --- | --- | --- |
| Windows x64 | `VisionMPV_Setup_v1.38.9.exe` | Windows 安装程序（v1.38.9） |
| Windows x64 | `VisionMPV_v1.38.9.zip` | Windows 便携压缩包（v1.38.9） |
| macOS（Apple 芯片） | `VisionMPV_v1.38.9_macOS_arm64.dmg` | 通过 Apple 公证的磁盘镜像（v1.38.9） |
| Linux x86_64 | `VisionMPV-Linux-x86_64-v1.38.7.tar.gz` | Linux 便携版（Ubuntu 24.04 及兼容发行版） |
| Android 手机 / 平板 | `VisionMPV-Android-v1.38.9.apk` | 双架构（arm64-v8a + armeabi-v7a，v1.38.9） |
| iOS（arm64） | `VisionMPV-iOS-arm64-v1.38.8-unsigned.ipa` | 未签名 IPA（自签 / TrollStore / SideStore，v1.38.8） |
| Android TV 大屏 | `VisionMPV-AndroidTV-v1.38.7.apk` | 双架构电视大屏版（支持原生 4K UI） |
| 校验清单 | `VisionMPV_v1.38.9.sha256` | Windows、macOS 和 Android v1.38.9 校验值 |

下载后可用 PowerShell 或终端核对文件：

```powershell
Get-FileHash .\VisionMPV_Setup_v1.38.9.exe -Algorithm SHA256
Get-FileHash .\VisionMPV_v1.38.9.zip -Algorithm SHA256
```

将输出的哈希值与 `VisionMPV_v1.38.9.sha256` 中对应文件名逐项比较。杜比视界直通、全景声与原盘菜单等功能依赖相应硬件、系统环境和片源；播放时按 **I** 可查看当前实际输出。

## macOS 版（Apple 芯片）

当前 Mac 版本 **1.38.9**，已通过 Apple 公证。在 [v1.38.9 发布页](../../releases/tag/v1.38.9) 下载 `VisionMPV_v1.38.9_macOS_arm64.dmg`（已安装用户支持应用内一键自动更新）。

- **系统要求**：M 系列芯片的 Mac，macOS 26 或更新版本；不支持 Intel 芯片的 Mac。
- **安装**：打开 dmg，把 VisionMPV.app 拖到“应用程序”，再从“应用程序”里打开。第一次打开时 macOS 会确认是否打开从网上下载的 App，点“打开”即可。dmg 里的“先读我.txt”写了快捷键、设置和日志的位置。
- **能用的**：海报墙（本地片库、多台 Emby / Jellyfin / 飞牛影视合库）、蓝光原盘 ISO / BDMV 与 BD-J 菜单、DVD、内封 / 外挂 / 在线字幕、全景声 / DTS:X 扬声器渲染与多声道虚拟声卡、HDR 与杜比视界（视界原生或 CB1 引擎，支持 Profile 7 增强层合成）、多语言与视界中心、刷新率跟随影片、手机遥控、电视直播。
- **暂不支持**：杜比视界电视直通、RTX HDR、ASIO、TrueHD / DTS-HD 源码直通。外接电视和显示器上的刷新率切换与 HDR 还没有实测，欢迎反馈。
- **快捷键**：Windows 上用 Ctrl 的键在 Mac 上多数改成 ⌘（如 ⌘O 打开文件）；W、T、K、F 等单键与 Windows 相同。

下载后可在“终端”核对文件，结果应与发布页写明的 SHA-256 一致：

```bash
shasum -a 256 ~/Downloads/VisionMPV_v1.38.9_macOS_arm64.dmg
```

## 常用按键

| 按键 | 功能 | 按键 | 功能 |
| --- | --- | --- | --- |
| W | 海报墙 | T | 电视直播 |
| O | 打开文件 | H | 近期播放 |
| A | 选音轨 | J | 选字幕 |
| I | 信息面板 | K | 视界设置 |
| F | 全屏／窗口 | F3 | 搜索 |

以上是默认键位，可在应用内按需调整。

## 源码与反馈

源码计划后续上传；目前仓库用于发布应用介绍和安装包。反馈问题时，建议附上版本、片源类型、显卡与显示设备信息，以及应用「工具与诊断」导出的相关日志。请先检查日志是否包含需要隐藏的个人信息。

