# Third-Party Licenses (`android-spider-bridge`)

All runtime and build dependencies of `android-spider-bridge` use permissive open-source licenses (Apache-2.0 / MIT / BSD-3-Clause / PSF-2.0). No GPL or AGPL code or dependencies are used.

| Component | Artifact / Package | License | Purpose |
| :--- | :--- | :--- | :--- |
| AndroidX Core / AppCompat | `androidx.core:core-ktx`, `androidx.appcompat:appcompat` | Apache-2.0 | Android & Android TV UI / Foreground service |
| Kotlin & Coroutines | `org.jetbrains.kotlin`, `org.jetbrains.kotlinx:kotlinx-coroutines-android` | Apache-2.0 | Language runtime and async dispatch |
| quickjs-kt (QuickJS-NG) | `io.github.dokar3:quickjs-kt` | Apache-2.0 (QuickJS-NG: MIT) | Embedded JS spider engine (`drpy` / CatVod) |
| NanoHTTPD | `org.nanohttpd:nanohttpd` | BSD-3-Clause | Embedded Vision T4 Bridge v1 HTTP server |
| OkHttp | `com.squareup.okhttp3:okhttp` | Apache-2.0 | SSRF-hardened HTTP client |
| Jsoup | `org.jsoup:jsoup` | MIT | HTML/CSS selector parser (`pdfa`/`pdfh`/`pd`) |
| Gson | `com.google.code.gson:gson` | Apache-2.0 | JSON serialization & parsing |
| ZXing Core | `com.google.zxing:core` | Apache-2.0 | Pairing QR code generation (SVG & Bitmap) |
| Chaquopy (`full` flavor only) | `com.chaquo.python` (16.1.0) | MIT | Embedded CPython runtime bridge on Android |
| CPython (`full` flavor only) | Bundled by Chaquopy | PSF-2.0 | Python interpreter for `.py` spiders |
| `requests` (`full` flavor only) | PyPI `requests` | Apache-2.0 | Python HTTP client |
| `beautifulsoup4` (`full` flavor only) | PyPI `beautifulsoup4` | MIT | Python HTML parsing |
| `lxml` (`full` flavor only) | PyPI `lxml` | BSD-3-Clause | Python fast XML/HTML parsing |
| `pycryptodome` (`full` flavor only) | PyPI `pycryptodome` | BSD-2-Clause / Public Domain | Python cryptography helpers |
| `cachetools` (`full` flavor only) | PyPI `cachetools` | MIT | Python TTL caching |
| JUnit 4 (test only) | `junit:junit` | EPL-1.0 | JVM unit testing |
| org.json (test only) | `org.json:json` | Public Domain / JSON License | JVM test JSON stub |

All `com.github.catvod.*` classes in `app/src/main/java/com/github/catvod/` and `base/spider.py` in `python-runtime/src/main/python/base/` are clean-room Apache-2.0 implementations written specifically for Vision Spider Bridge with OS shell execution (`Shell`) intentionally omitted.
