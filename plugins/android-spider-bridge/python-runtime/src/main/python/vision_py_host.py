"""Chaquopy Python spider host entrypoint for Vision Spider Bridge (Apache-2.0)."""
from __future__ import annotations

import base64
import hashlib
import importlib.util
import inspect
import json
import os
import sys
import threading
from pathlib import Path
from typing import Any, Dict

from base.spider import Spider

_LOCK = threading.RLock()
_SPIDERS: Dict[str, Spider] = {}


def python_version() -> str:
    return sys.version.split()[0]


def _load_spider(site_key: str, script_path: str, extend: str) -> Spider:
    resolved = str(Path(script_path).resolve())
    stat = os.stat(resolved)
    cache_key = f"{site_key}::{resolved}::{stat.st_mtime_ns}::{extend}"
    with _LOCK:
        cached = _SPIDERS.get(cache_key)
        if cached is not None:
            return cached

    mod_hash = hashlib.sha256(cache_key.encode("utf-8")).hexdigest()[:16]
    mod_name = f"_vision_android_py_{mod_hash}"
    spec = importlib.util.spec_from_file_location(mod_name, resolved)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"Cannot load Python spider: {resolved}")

    module = importlib.util.module_from_spec(spec)
    script_dir = str(Path(resolved).parent)
    added = False
    if script_dir not in sys.path:
        sys.path.insert(0, script_dir)
        added = True
    try:
        sys.modules[mod_name] = module
        spec.loader.exec_module(module)
    finally:
        if added and script_dir in sys.path:
            sys.path.remove(script_dir)

    spider_cls = getattr(module, "Spider", None)
    if spider_cls is None or not inspect.isclass(spider_cls):
        for _, obj in inspect.getmembers(module, inspect.isclass):
            if obj is not Spider and issubclass(obj, Spider):
                spider_cls = obj
                break
    if spider_cls is None:
        raise RuntimeError(f"No Spider class found in {resolved}")

    instance = spider_cls()
    instance.siteKey = site_key
    init_fn = getattr(instance, "init", None)
    if callable(init_fn):
        if len(inspect.signature(init_fn).parameters) >= 1:
            init_fn(extend)
        else:
            init_fn()

    with _LOCK:
        _SPIDERS[cache_key] = instance
    return instance


def _normalize(val: Any) -> Any:
    if isinstance(val, str):
        t = val.strip()
        if t.startswith("{") or t.startswith("["):
            try:
                return json.loads(t)
            except ValueError:
                return val
    return val


def call_spider_json(
    site_key: str,
    script_path: str,
    extend: str,
    method: str,
    args_json: str,
    allow_private_net: bool = False,
) -> str:
    os.environ["VISION_BRIDGE_ALLOW_PRIVATE_NET"] = "1" if allow_private_net else "0"
    args = json.loads(args_json) if args_json else {}
    spider = _load_spider(site_key, script_path, extend or "")

    if method == "home":
        home = _normalize(spider.homeContent(bool(args.get("filter", True))))
        if not isinstance(home, dict):
            home = {"class": []}
        try:
            hv = _normalize(spider.homeVideoContent())
            if isinstance(hv, dict) and hv.get("list") and not home.get("list"):
                home = dict(home)
                home["list"] = hv["list"]
        except Exception:
            pass
        out: Any = home
    elif method == "category":
        out = _normalize(
            spider.categoryContent(
                str(args.get("tid", "")),
                str(args.get("pg", "1")),
                bool(args.get("filter", False)),
                args.get("extend") or {},
            )
        )
    elif method == "detail":
        ids = args.get("ids") or []
        if isinstance(ids, str):
            ids = [x for x in ids.split(",") if x]
        out = _normalize(spider.detailContent(list(ids)))
    elif method == "search":
        key = str(args.get("key", ""))
        quick = bool(args.get("quick", False))
        pg = str(args.get("pg", "1"))
        if len(inspect.signature(spider.searchContent).parameters) >= 3:
            out = _normalize(spider.searchContent(key, quick, pg))
        else:
            out = _normalize(spider.searchContent(key, quick))
    elif method == "player":
        out = _normalize(
            spider.playerContent(
                str(args.get("flag", "")),
                str(args.get("id", "")),
                list(args.get("vipFlags") or []),
            )
        )
    elif method == "proxy":
        res = spider.localProxy(args.get("params") or {})
        if not res or len(res) < 3:
            out = None
        else:
            body = res[2]
            if isinstance(body, (bytes, bytearray)):
                out = {"status": int(res[0]), "contentType": str(res[1]), "bodyBase64": base64.b64encode(bytes(body)).decode("ascii")}
            else:
                out = {"status": int(res[0]), "contentType": str(res[1]), "bodyText": str(body)}
    else:
        raise ValueError(f"Unsupported spider method: {method}")

    return json.dumps(out if out is not None else {}, ensure_ascii=False, separators=(",", ":"))


def close_all() -> None:
    with _LOCK:
        for sp in list(_SPIDERS.values()):
            try:
                sp.destroy()
            except Exception:
                pass
        _SPIDERS.clear()
