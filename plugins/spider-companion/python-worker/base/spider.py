"""Clean-room TVBox / CatVod Python Spider base contract (Apache-2.0)."""
from __future__ import annotations

import ipaddress
import json
import os
import re
import socket
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from typing import Any, Dict, List, Optional, Tuple

try:
    import requests as _requests
except ImportError:
    _requests = None


def _allow_private_net() -> bool:
    return os.environ.get("VISION_COMPANION_ALLOW_PRIVATE_NET", "0") in ("1", "true", "TRUE", "yes")


def _is_blocked_ip(ip_str: str) -> bool:
    try:
        ip = ipaddress.ip_address(ip_str)
    except ValueError:
        return True
    if ip.is_loopback or ip.is_private or ip.is_link_local or ip.is_multicast or ip.is_reserved or ip.is_unspecified:
        return True
    if isinstance(ip, ipaddress.IPv4Address):
        # 100.64.0.0/10 CGNAT & 169.254.0.0/16 metadata
        if ip in ipaddress.ip_network("100.64.0.0/10"):
            return True
    return False


def validate_outbound_url(raw_url: str) -> str:
    parsed = urllib.parse.urlsplit(raw_url)
    if parsed.scheme not in ("http", "https"):
        raise ValueError(f"Unsupported URL scheme: {parsed.scheme}")
    host = (parsed.hostname or "").strip().lower()
    if not host:
        raise ValueError("URL host is empty")
    if _allow_private_net():
        return raw_url
    if host in ("localhost", "metadata.google.internal") or host.endswith(".localhost") or host.endswith(".local"):
        raise PermissionError(f"Blocked private/local host: {host}")
    try:
        infos = socket.getaddrinfo(host, parsed.port or (443 if parsed.scheme == "https" else 80), type=socket.SOCK_STREAM)
    except socket.gaierror as exc:
        raise RuntimeError(f"DNS lookup failed for {host}: {exc}") from exc
    for info in infos:
        ip_str = info[4][0]
        if _is_blocked_ip(ip_str):
            raise PermissionError(f"Blocked private/internal IP {ip_str} for host {host}")
    return raw_url


class _NoRedirectHandler(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


_NO_REDIRECT_OPENER = urllib.request.build_opener(_NoRedirectHandler())


class _SimpleResponse:
    def __init__(self, status_code: int, text: str, content: bytes, headers: Dict[str, str], url: str):
        self.status_code = status_code
        self.text = text
        self.content = content
        self.headers = headers
        self.url = url

    def json(self) -> Any:
        return json.loads(self.text)


class Spider:
    """Base class inherited by TVBox Python spider scripts (`from base.spider import Spider`)."""

    _cache_lock = threading.Lock()
    _cache_store: Dict[str, Tuple[float, Any]] = {}

    def __init__(self) -> None:
        self.siteKey: str = ""
        self._proxy_base: str = os.environ.get("VISION_COMPANION_PROXY_BASE", "http://127.0.0.1:17900/proxy")

    def getName(self) -> str:
        return self.__class__.__name__

    def init(self, extend: str = "") -> None:
        return None

    def isVideoFormat(self, url: str) -> bool:
        lower = (url or "").lower()
        return any(ext in lower for ext in (".m3u8", ".mp4", ".mkv", ".flv", ".webm", ".mpd"))

    def manualVideoCheck(self) -> bool:
        return False

    def homeContent(self, filter: bool) -> Dict[str, Any]:
        return {"class": []}

    def homeVideoContent(self) -> Dict[str, Any]:
        return {"list": []}

    def categoryContent(self, tid: str, pg: str, filter: bool, extend: Dict[str, Any]) -> Dict[str, Any]:
        return {"list": []}

    def detailContent(self, ids: List[str]) -> Dict[str, Any]:
        return {"list": []}

    def searchContent(self, key: str, quick: bool, pg: str = "1") -> Dict[str, Any]:
        return {"list": []}

    def playerContent(self, flag: str, id: str, vipFlags: List[str]) -> Dict[str, Any]:
        return {"parse": 0, "url": id}

    def localProxy(self, params: Dict[str, Any]) -> Optional[List[Any]]:
        return None

    def destroy(self) -> None:
        return None

    # ---- Common convenience helpers used by community TVBox Python spiders ----

    def fetch(self, url: str, headers: Optional[Dict[str, str]] = None, params: Optional[Dict[str, Any]] = None, timeout: float = 12.0, **kwargs: Any) -> Any:
        return self._request("GET", url, headers=headers, params=params, timeout=timeout, **kwargs)

    def post(self, url: str, data: Any = None, json: Any = None, headers: Optional[Dict[str, str]] = None, params: Optional[Dict[str, Any]] = None, timeout: float = 12.0, **kwargs: Any) -> Any:
        return self._request("POST", url, data=data, json_body=json, headers=headers, params=params, timeout=timeout, **kwargs)

    def _request(
        self,
        method: str,
        url: str,
        headers: Optional[Dict[str, str]] = None,
        params: Optional[Dict[str, Any]] = None,
        data: Any = None,
        json_body: Any = None,
        timeout: float = 12.0,
        **kwargs: Any,
    ) -> Any:
        target = validate_outbound_url(url)
        req_headers = {
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        }
        if headers:
            req_headers.update({str(k): str(v) for k, v in headers.items() if k is not None and v is not None})

        if _requests is not None:
            resp = _requests.request(
                method,
                target,
                headers=req_headers,
                params=params,
                data=data,
                json=json_body,
                timeout=timeout,
                allow_redirects=False,
            )
            hops = 0
            while resp.is_redirect and resp.headers.get("Location") and hops < 5:
                next_url = urllib.parse.urljoin(resp.url, resp.headers["Location"])
                validate_outbound_url(next_url)
                resp = _requests.get(next_url, headers=req_headers, timeout=timeout, allow_redirects=False)
                hops += 1
            return resp

        if params:
            sep = "&" if "?" in target else "?"
            target = target + sep + urllib.parse.urlencode(params)

        body_bytes = None
        if json_body is not None:
            body_bytes = json.dumps(json_body, ensure_ascii=False).encode("utf-8")
            req_headers.setdefault("Content-Type", "application/json; charset=utf-8")
        elif isinstance(data, dict):
            body_bytes = urllib.parse.urlencode(data).encode("utf-8")
            req_headers.setdefault("Content-Type", "application/x-www-form-urlencoded")
        elif isinstance(data, str):
            body_bytes = data.encode("utf-8")
        elif isinstance(data, bytes):
            body_bytes = data

        cur_url = target
        cur_method = method
        cur_body = body_bytes
        for hop in range(6):
            req = urllib.request.Request(cur_url, data=cur_body, headers=req_headers, method=cur_method)
            try:
                with _NO_REDIRECT_OPENER.open(req, timeout=timeout) as r:
                    raw = r.read(4 * 1024 * 1024)
                    return _SimpleResponse(r.status, raw.decode("utf-8", errors="replace"), raw, dict(r.headers.items()), r.geturl())
            except urllib.error.HTTPError as err:
                loc = err.headers.get("Location") if err.headers else None
                if err.code in (301, 302, 303, 307, 308) and loc and hop < 5:
                    next_url = urllib.parse.urljoin(cur_url, loc)
                    validate_outbound_url(next_url)
                    cur_url = next_url
                    if err.code in (301, 302, 303):
                        cur_method = "GET"
                        cur_body = None
                    continue
                raw = err.read(1024 * 1024) if err.fp else b""
                return _SimpleResponse(err.code, raw.decode("utf-8", errors="replace"), raw, dict(err.headers.items()) if err.headers else {}, cur_url)
        raise RuntimeError("Too many redirects")

    def regStr(self, reg: str, src: str, group: int = 1) -> str:
        if not src or not reg:
            return ""
        m = re.search(reg, src, re.S)
        if not m:
            return ""
        try:
            return m.group(group) or ""
        except IndexError:
            return m.group(0) or ""

    def getCache(self, key: str) -> Any:
        now = time.time()
        with self._cache_lock:
            entry = self._cache_store.get(f"{self.siteKey}:{key}")
            if not entry:
                return None
            exp, val = entry
            if exp and exp < now:
                self._cache_store.pop(f"{self.siteKey}:{key}", None)
                return None
            return val

    def setCache(self, key: str, value: Any, ttl: float = 3600.0) -> None:
        exp = time.time() + ttl if ttl > 0 else 0.0
        with self._cache_lock:
            self._cache_store[f"{self.siteKey}:{key}"] = (exp, value)

    def getProxyUrl(self, local: bool = True) -> str:
        return f"{self._proxy_base}/{urllib.parse.quote(self.siteKey or 'default', safe='')}"
