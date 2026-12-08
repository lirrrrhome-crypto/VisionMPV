# Vision Spider Companion

> 开源（Apache-2.0）、独立运行的 **PC / Docker 三合一（`.js` / `.py` / 纯 DEX `.jar`）TVBox T4 伴随插件**，面向 VisionMPV 全端及任何支持标准 TVBox T4 协议的播放器。

本组件**完全独立于 VisionMPV 主程序**（零依赖 VisionMPV 私有源码、零 GPL/AGPL 代码），对外暴露统一的开放协议 [Vision T4 Bridge v1](PROTOCOL.md)。社区开发者既可以直接使用本参考实现，也可以按同一协议用任意语言（Go / Rust / Java / Android APK）编写自己的伴随插件。

## 支持能力与边界

| 源格式 | 运行时引擎 | 许可证 | 兼容范围与边界 |
| :--- | :--- | :--- | :--- |
| **`.js`（drpy / CatVod JS）** | Node.js `vm` 沙箱 + `cheerio` + `crypto-js` | MIT | 支持 `var rule` 含 `js:` 动态钩子、CatVod ES Module、`pdfh/pd/pdfa`、`req()`（全走 SSRF 防护），无宿主机 FS/Shell 访问权 |
| **`.py`（Python 爬虫）** | 独立按需子进程 `python-worker/worker.py` + Clean-room `base/spider.py` | Apache-2.0 | 支持标准 `Spider` 契约，无 `.py` 调用时零常驻内存，超时强杀自愈，所有出站请求过 SSRF 校验 |
| **`.jar`（纯 DEX / JVM）** | 独立按需子进程 `jvm-worker`（Java 17 + `dex2jar` + Clean-room 无 UI `android.*` Stub + `com.github.catvod.*` SDK） | Apache-2.0 / MIT | **仅支持纯 DEX / JVM `.jar`**；自动预检 `lib/*.so` 与硬加固壳并给出明确诊断，**不做逆向脱壳与 ARM `.so` 模拟**，不提供 `Shell.exec` |

## 快速开始

### 1. 本地源码运行（Windows / macOS / Linux）

前置条件：Node.js 20+、JDK 17+（仅跑 `.jar` 需要）、Python 3.9+（仅跑 `.py` 需要）。

```bash
cd spider-companion
./scripts/build.sh
npm start
```

启动后访问本机控制面板 `http://127.0.0.1:17900/ui`：
- 粘贴或拉取 TVBox 订阅（自动解密 JSON5 / AES-CBC `2423` / AES-ECB / `**base64`）；
- 单站测活并查看 `.jar` 兼容性预检报告；
- 按需开启「局域网共享」，用 iOS / Apple TV / Xbox / 手机扫码接入同一个 T4 订阅。

### 2. Docker / NAS 一键部署

```bash
cd spider-companion
docker compose up -d --build
```

### 3. 运行全链路自动化测试（JS + Python + 真实 Dalvik DEX JAR）

```bash
cd spider-companion
npm test
```

## 安全约定

1. 默认仅监听 `127.0.0.1:17900`，局域网共享默认关闭；
2. 除本机 `/ui` 外，所有接口强制校验 48 位随机 `X-Vision-Bridge-Token` / `Bearer` 令牌；
3. 三个运行时全部内置出站 SSRF 防护（默认拦截私网、回环与云元数据地址）；
4. 本项目不内置任何第三方影视源、不提供验证码绕过功能。完整第三方许可清单见 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。
