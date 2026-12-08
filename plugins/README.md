# VisionMPV Open-Source Companion Plugins (`plugins/`)

本目录包含 **视界 MPV（VisionMPV）** 的独立开源扩展源伴随插件与开放协议规范，采用 **Apache-2.0** 开源许可（见本目录 [`LICENSE`](./LICENSE)）。

> **许可证范围说明**：本目录 [`LICENSE`](./LICENSE) 仅适用于 `plugins/` 目录下的开源插件源码与协议文档，不影响仓库其余目录中 VisionMPV 主应用及其发布资产的原有版权与许可声明。

---

## 目录结构

| 目录 / 文件 | 说明 | 运行平台 | 支持源类型 |
| :--- | :--- | :--- | :--- |
| [`VISION_T4_BRIDGE_SPEC.md`](./VISION_T4_BRIDGE_SPEC.md) | **Vision T4 Bridge v1 开放协议规范**（任何第三方或社区语言实现只需实现 3 个核心端点即可被 VisionMPV 全端接入） | 全端协议 | 统一 T4 HTTP 契约 |
| [`spider-companion/`](./spider-companion/) | **PC / Docker 三合一伴随服务**：Node.js 网关 + Python Worker + 纯 DEX JVM Worker（Apache-2.0 `dex2jar` + 净室无 UI Android Stubs） | Windows / macOS / Linux / Docker / NAS | `.js`（drpy / CatVod）、`.py`、纯 DEX `.jar` |
| [`android-spider-bridge/`](./android-spider-bridge/) | **Android / Android TV 独立三合一插件 APK 源码**：原生 ART `DexClassLoader` + QuickJS-NG + Chaquopy CPython，含 `full`（三合一）与 `lite`（约 4–6 MiB，无 Python）双构建变体 | Android 手机 / 平板 / Android TV | `.jar`（原生 ART DEX）、`.js`、`.py`（`full`） |

---

## 工作方式与安全边界

1. **局域网共享与全端联动**：在任意一台 PC / NAS / Android 手机 / Android TV 上运行插件并按需开启局域网共享后，同局域网内的 **iPhone / iPad / Apple TV / Xbox / PC / Android** 均可通过扫码配对安全接入标准 T4 接口，主程序无需内置任何动态脚本引擎。
2. **默认最小权限**：
   - 默认仅监听本机回环 `127.0.0.1:17900`，局域网共享默认关闭；
   - 所有接口强制校验 48 位十六进制随机访问令牌（常量时间比对，支持一键重置）；
   - `.jar` / `.js` / `.py` 外发请求强制 SSRF 隔离（拦截回环、私网、链路本地与云元数据地址，含 TCP Socket 层与重定向逐跳校验）；
   - 刻意移除 `com.github.catvod.utils.Shell`，禁止第三方爬虫调用系统 Shell。
3. **合规声明**：两套插件均为纯技术协议桥接与运行时容器，**不预置任何影视站点、聚合订阅或破解源**，第三方配置均由用户自行导入并承担合规责任。
