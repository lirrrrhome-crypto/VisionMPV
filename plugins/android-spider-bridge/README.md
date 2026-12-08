# Vision Spider Bridge (Android / Android TV)

独立开源（Apache-2.0）的 **Android / Android TV 扩展源伴随插件 APK**，将第三方 TVBox 扩展源统一转换为开放的 **Vision T4 Bridge v1** HTTP 接口，供本机或同局域网内的 **VisionMPV**（Android / Android TV / iOS / Apple tvOS / Xbox / PC）安全接入。

本目录设计为**完全自包含的独立 Android Gradle 工程**，可直接拆分为公开 GitHub 仓库由社区维护或自行构建；VisionMPV 闭源主程序仅通过开放 HTTP 协议消费 T4 接口，不内置任何动态脚本引擎或第三方爬虫代码。

---

## 两个构建变体（Product Flavors）

| 变体 | Application ID | 内置引擎 | 预期体积 | 适用场景 |
| :--- | :--- | :--- | :--- | :--- |
| **`full`**（三合一完整版） | `com.visionmpv.spiderbridge` | Android 原生 ART `DexClassLoader`（`.jar`） + QuickJS-NG（`.js`） + Chaquopy CPython（`.py`） | 约 25–35 MiB | 手机 / 电视单机完整运行 `.jar` + `.js` + `.py` 全部主流源 |
| **`lite`**（轻量化版） | `com.visionmpv.spiderbridge.lite` | Android 原生 ART `DexClassLoader`（`.jar`） + QuickJS-NG（`.js`） | 约 4–6 MiB | 低存储电视盒子或仅需 `.jar` + `.js` 的轻量场景 |

> 注：`:python-runtime` 模块仅在 `full` 变体中通过 `fullImplementation` 引入，`:app` 通过反射 `PythonEngineLoader` 动态绑定，因此 `lite` 变体零 Python 体积开销。

---

## 核心特性

1. **三合一原生运行时**：
   - **`.jar`（Android 原生 ART `DexClassLoader`）**：直接加载标准 TVBox `classes.dex` 爬虫包，兼容 Android 14/15 只读 DEX 策略；提供独立净室实现（Clean-room）的 `com.github.catvod.*` 基础 SDK，**刻意移除 `com.github.catvod.utils.Shell`**，禁止爬虫执行系统 Shell 命令。
   - **`.js`（QuickJS-NG）**：基于 Apache-2.0 `quickjs-kt` 运行 `drpy`（`var rule` + `js:` 钩子 + Jsoup `pdfa`/`pdfh`/`pd`）及 CatVod ES Module 爬虫。
   - **`.py`（Chaquopy CPython，`full` 变体）**：内置 CPython 运行时与常用依赖（`requests`、`beautifulsoup4`、`lxml`、`pycryptodome`、`cachetools`），提供兼容 `base.spider.Spider` 的净室宿主。
2. **手机 + Android TV 双形态 UI**：
   - 同时声明 `LAUNCHER` 与 `LEANBACK_LAUNCHER` 及 TV Banner，无需安装两个版本。
   - 电视模式自动增大字号与 Overscan 安全边距，所有按钮、开关与输入框均带高对比度 D-Pad 焦点外框。
   - 本机同时提供 `http://127.0.0.1:17900/ui` 网页控制台。
3. **局域网共享与扫码配对**：
   - 默认仅绑定 `127.0.0.1:17900`，局域网共享**默认关闭**。
   - 开启局域网共享后自动切换监听并生成 **Vision T4 Bridge v1** 配对二维码，供 iPhone / iPad / Apple TV / Xbox / PC 上的 VisionMPV 一键扫码接入。
4. **纵深安全隔离**：
   - 独立 APK 进程运行，崩溃或内存泄漏不影响 VisionMPV 主播放器。
   - 全接口强制 48 位十六进制随机访问令牌（常量时间校验 `X-Vision-Bridge-Token` / `Authorization: Bearer`），支持一键轮换。
   - `.jar` / `.js` / `.py` 及订阅拉取全部强制经过 SSRF 防护，拦截回环、RFC1918 私网、CGNAT、链路本地及云元数据地址（含重定向每一跳）。
   - 控制面变更接口与 `/ui` 仅限本机回环调用。

---

## 开发编译与单元测试

前置依赖：JDK 17、Android SDK（`compileSdk = 36`）；构建 `full` 变体时本机需具备 Python 3.9–3.13（默认 `3.9`，可通过 `-PvisionPythonVersion=3.11` 或环境变量 `VISION_BRIDGE_PYTHON_VERSION` / `VISION_BRIDGE_BUILD_PYTHON` 指定）。

```bash
# 运行 Lite 变体单元测试与 Kotlin 编译检查
./gradlew :app:testLiteDebugUnitTest :app:compileLiteDebugKotlin --no-daemon

# 运行 Full（含 Chaquopy Python）变体单元测试与 Kotlin 编译检查
./gradlew :app:testFullDebugUnitTest :app:compileFullDebugKotlin --no-daemon
```

构建 Debug APK（按需）：

```bash
./gradlew :app:assembleLiteDebug --no-daemon
./gradlew :app:assembleFullDebug --no-daemon
```

---

## 开放协议

完整 HTTP 契约、鉴权头、T4 查询参数映射与二维码载荷定义见本目录 [`PROTOCOL.md`](./PROTOCOL.md)（与 VisionMPV 协议规范 `Vision T4 Bridge v1` 完全一致）。

---

## 开源许可与合规声明

- 本工程源码采用 **Apache-2.0** 许可（详见 [`LICENSE`](./LICENSE)），全部第三方依赖清单及许可见 [`THIRD_PARTY_LICENSES.md`](./THIRD_PARTY_LICENSES.md)。
- 本工程为**纯技术桥接工具**，不预置任何影视资源站点或破解源；第三方爬虫脚本与订阅配置均由用户自行导入并承担合规责任。
