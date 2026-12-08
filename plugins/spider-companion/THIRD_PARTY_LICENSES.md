# Third-Party Licenses (`vision-spider-companion`)

All dependencies used by `vision-spider-companion` are permissive open-source licenses (Apache-2.0 / MIT / BSD / Public Domain). **Zero GPL or AGPL dependencies or source code are included.**

## Node.js Gateway (`package.json`)
| Package | License | Purpose |
| :--- | :--- | :--- |
| `cheerio` | MIT | HTML/CSS selector parsing (`pdfh` / `pdfa` / `pd`) |
| `crypto-js` | MIT | Legacy JS crypto compatibility for TVBox `.js` rules |
| `iconv-lite` | MIT | GBK / GB18030 text decoding |
| `qrcode` | MIT | Pairing QR SVG generation for local control panel |

## JVM Worker (`jvm-worker/build.gradle`)
| Artifact | License | Purpose |
| :--- | :--- | :--- |
| `de.femtopedia.dex2jar:dex-translator` (2.4.28) | Apache-2.0 | Runtime Dalvik `classes.dex` → JVM `.class` translation |
| `com.squareup.okhttp3:okhttp` (4.12.0) | Apache-2.0 | SSRF-hardened HTTP client for Java spiders |
| `com.google.code.gson:gson` (2.11.0) | Apache-2.0 | JSON serialization and NDJSON RPC framing |
| `org.jsoup:jsoup` (1.18.3) | MIT | HTML parsing for Java spiders |
| `org.json:json` (20240303) | Public Domain | `org.json.JSONObject` / `JSONArray` compatibility |
| `org.xerial:sqlite-jdbc` (3.47.1.0) | Apache-2.0 | Headless SQLite backing for `android.database.sqlite` stubs |

## Python Worker (`python-worker/requirements.txt`, optional runtime packages)
| Package | License | Purpose |
| :--- | :--- | :--- |
| `requests` | Apache-2.0 | HTTP requests for `.py` spiders |
| `beautifulsoup4` | MIT | HTML parsing |
| `lxml` | BSD-3-Clause | Fast HTML/XML & XPath parsing |
| `pycryptodome` | BSD-2-Clause / Public Domain | AES/RSA/DES crypto helpers for `.py` spiders |
| `cachetools` | MIT | Bounded in-memory caches |
