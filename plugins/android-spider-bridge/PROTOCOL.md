# Vision T4 Bridge v1 开放协议规范

`Vision T4 Bridge v1` 是 **VisionMPV 全端（PC / Android / iOS / Android TV / Apple tvOS / Xbox UWP）** 与外部扩展源伴随插件（如开源的 `vision-spider-companion`、Android 独立插件、自建 Docker 服务或社区任意语言实现）之间的统一 HTTP 契约。

任何第三方或社区插件只要实现本文档中的 **3 个核心端点 + 鉴权机制**，即可被 VisionMPV 全端无缝发现与调用，主程序无需内置任何动态脚本引擎或专有 IPC。

---

## 1. 安全与鉴权模型

1. **监听边界**：
   - 默认仅监听本机回环 `127.0.0.1:<port>`（默认端口 `17900`）。
   - 局域网共享模式必须**默认关闭**，由用户在插件端手动开启后方允许同网段设备（如 iOS / Apple tvOS / Xbox）访问。
2. **令牌鉴权（强制）**：
   - 插件首次启动生成不少于 24 字节（48 位十六进制）的随机访问令牌，支持手动重置。
   - 除本机 `/ui` 控制页外，所有接口均须校验以下任一令牌位置（常量时间比对）：
     - 请求头 `X-Vision-Bridge-Token: <token>`（推荐）
     - 请求头 `Authorization: Bearer <token>`
     - 查询参数 `?token=<token>`（仅用于不支持自定义头的媒体代理或二维码图片）
   - 未授权请求统一返回 `401 Unauthorized` + `{"ok":false,"error":"..."}`。
3. **SSRF 隔离要求**：
   - 插件向外部网站发起爬取请求时，必须拦截私网/回环/链路本地/云元数据地址（`127.0.0.0/8`、`10/8`、`172.16/12`、`192.168/16`、`169.254.169.254`、`::1`、`fc00::/7`），且重定向每一跳都须重新校验。
   - VisionMPV 主程序连接局域网/本机 T4 插件时，仅对用户显式授权的精确 `scheme://host:port` 白名单放行首跳，严禁将 VisionMPV 控制面 Token 或网盘凭据透传给 T4 插件。

---

## 2. 核心 HTTP 端点

### 2.1 `GET /health` — 探活与能力声明

返回 `200 OK`：

```json
{
  "ok": true,
  "protocol": "vision-t4-bridge/1",
  "version": "1.0.0",
  "runtime": "pc_3in1",
  "capabilities": ["js", "python", "jar"],
  "lanShareEnabled": false,
  "sitesCount": 12
}
```

- `runtime` 推荐取值：`"pc_3in1"` | `"android_3in1"` | `"android_dex"` | `"docker_t4"` | `"custom"`。
- `capabilities`：声明支持的源类型子集（`"js"` / `"python"` / `"jar"` / `"node"`）。

### 2.2 `GET /config` — 导出标准 TVBox T4 订阅 JSON

将插件托管的全部可用站点映射为标准 TVBox `type: 4` 列表，可直接供 VisionMPV 导入预览与提交：

```json
{
  "spider": "",
  "sites": [
    {
      "key": "demo_py",
      "name": "示例 Python 源",
      "type": 4,
      "api": "http://192.168.1.10:17900/spider/demo_py",
      "searchable": 1,
      "quickSearch": 1,
      "filterable": 1
    }
  ],
  "parses": [],
  "flags": [],
  "rules": [],
  "lives": []
}
```

### 2.3 `GET /spider/<siteKey>` — 标准 TVBox T4 业务入口

根据查询参数自动路由至对应爬虫方法，直接返回 TVBox 标准 JSON：

| 查询参数组合 | 映射动作 | 返回格式 |
| :--- | :--- | :--- |
| 无参数或 `?filter=true` | 首页分类与推荐 (`home`) | `{"class":[{"type_id":"1","type_name":"电影"}],"filters":{...},"list":[...]}` |
| `?t=<tid>&pg=<pg>&ext=<base64url(json)>` | 分类分页列表 (`category`) | `{"page":1,"pagecount":10,"total":200,"list":[...]}` |
| `?ids=<id1,id2>` | 详情与选集 (`detail`) | `{"list":[{"vod_id":"...","vod_name":"...","vod_play_from":"...","vod_play_url":"..."}]}` |
| `?wd=<keyword>&pg=<pg>&quick=true` | 关键词搜索 (`search`) | `{"page":1,"list":[...]}` |
| `?play=<id>&flag=<flag>` | 播放地址解析 (`player`) | `{"parse":0,"url":"https://...","header":{...}}` |
| `?do=proxy&...` 或 `GET /proxy/<siteKey>?...` | 爬虫本地代理 (`proxy`) | 原始字节流 + 对应 `Content-Type` |

---

## 3. 局域网配对二维码载荷格式

扫码客户端（iPhone / Android / Apple TV 手机配网 SPA）解析以下 JSON 字符串后，可一键登记受信任 T4 主机并拉取 `/config`：

```json
{
  "type": "vision-t4-bridge",
  "version": 1,
  "origin": "http://192.168.1.10:17900",
  "configUrl": "http://192.168.1.10:17900/config",
  "token": "<48-hex-bridge-token>"
}
```

---

## 4. VisionMPV 主程序侧接入要求（供 PC 核心实现参考）

VisionMPV 共享 Go 核心（`desktop-shell/internal/vodsource`）仅需新增极简的**受控 T4 白名单网关**即可支持本协议的全部生态插件：

1. 新增受信任 T4 主机持久化列表 `TrustedT4Hosts`（精确 `scheme://host:port` + 独立 `Token` + `Enabled`，默认空）与 `/api/v1/vodsource/trusted-hosts` 管理接口；
2. `SourceConfig` 新增 `AllowPrivateNet bool`（默认 `false`；公网订阅导入强制剥离，仅命中已启用 `TrustedT4Hosts` 时置位）；
3. `ssrf.go` 对命中白名单的首跳请求放行该 `host:port` 并附带 `X-Vision-Bridge-Token`，但 3xx 重定向跳往其他私网 / `:17889` / `169.254.169.254` 必须继续拦截；
4. iOS / Apple tvOS 上架构建仅保留此中性 T4 协议消费能力，不内置任何动态脚本执行器。
