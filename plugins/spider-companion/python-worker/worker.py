"""NDJSON stdio RPC worker for TVBox Python (.py) spiders (Apache-2.0)."""
from __future__ import annotations

import base64
import hashlib
import importlib.util
import inspect
import json
import os
import sys
import traceback
import types
from pathlib import Path
from typing import Any, Dict, Tuple

WORKER_DIR = Path(__file__).resolve().parent
if str(WORKER_DIR) not in sys.path:
    sys.path.insert(0, str(WORKER_DIR))

from base.spider import Spider  # noqa: E402


class PythonSpiderHost:
    def __init__(self) -> None:
        self._spiders: Dict[str, Spider] = {}
        self._modules: Dict[str, types.ModuleType] = {}

    def _load_spider(self, site_key: str, script_path: str, extend: str) -> Spider:
        resolved = str(Path(script_path).resolve())
        stat = os.stat(resolved)
        cache_key = f"{site_key}::{resolved}::{stat.st_mtime_ns}::{extend}"
        cached = self._spiders.get(cache_key)
        if cached is not None:
            return cached

        mod_hash = hashlib.sha256(cache_key.encode("utf-8")).hexdigest()[:16]
        mod_name = f"_vision_py_spider_{mod_hash}"
        spec = importlib.util.spec_from_file_location(mod_name, resolved)
        if spec is None or spec.loader is None:
            raise RuntimeError(f"Cannot load Python spider module: {resolved}")

        module = importlib.util.module_from_spec(spec)
        script_dir = str(Path(resolved).parent)
        added_path = False
        if script_dir not in sys.path:
            sys.path.insert(0, script_dir)
            added_path = True
        try:
            sys.modules[mod_name] = module
            spec.loader.exec_module(module)
        finally:
            if added_path and script_dir in sys.path:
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
            sig = inspect.signature(init_fn)
            if len(sig.parameters) >= 1:
                init_fn(extend)
            else:
                init_fn()

        self._modules[cache_key] = module
        self._spiders[cache_key] = instance
        return instance

    def call(
        self,
        site_key: str,
        script_path: str,
        extend: str,
        method: str,
        args: Dict[str, Any],
    ) -> Any:
        spider = self._load_spider(site_key, script_path, extend)
        if method == "home":
            filt = bool(args.get("filter", True))
            home = spider.homeContent(filt)
            home_video = None
            if hasattr(spider, "homeVideoContent") and callable(spider.homeVideoContent):
                try:
                    home_video = spider.homeVideoContent()
                except Exception:
                    home_video = None
            return self._merge_home(home, home_video)
        if method == "category":
            tid = str(args.get("tid", ""))
            pg = str(args.get("pg", "1"))
            filt = bool(args.get("filter", False))
            ext_map = args.get("extend") or {}
            return self._normalize_json(spider.categoryContent(tid, pg, filt, ext_map))
        if method == "detail":
            ids = args.get("ids") or []
            if isinstance(ids, str):
                ids = [x for x in ids.split(",") if x]
            return self._normalize_json(spider.detailContent(list(ids)))
        if method == "search":
            key = str(args.get("key", ""))
            quick = bool(args.get("quick", False))
            pg = str(args.get("pg", "1"))
            fn = spider.searchContent
            sig = inspect.signature(fn)
            if len(sig.parameters) >= 3:
                return self._normalize_json(fn(key, quick, pg))
            return self._normalize_json(fn(key, quick))
        if method == "player":
            flag = str(args.get("flag", ""))
            vid = str(args.get("id", ""))
            vip_flags = args.get("vipFlags") or []
            return self._normalize_json(spider.playerContent(flag, vid, list(vip_flags)))
        if method == "proxy":
            params = args.get("params") or {}
            res = spider.localProxy(params)
            if not res or len(res) < 3:
                return None
            status = int(res[0])
            ctype = str(res[1])
            body = res[2]
            if isinstance(body, (bytes, bytearray)):
                return {"status": status, "contentType": ctype, "bodyBase64": base64.b64encode(bytes(body)).decode("ascii")}
            return {"status": status, "contentType": ctype, "bodyText": str(body)}
        raise ValueError(f"Unsupported spider method: {method}")

    @staticmethod
    def _normalize_json(value: Any) -> Any:
        if isinstance(value, str):
            text = value.strip()
            if text.startswith("{") or text.startswith("["):
                try:
                    return json.loads(text)
                except ValueError:
                    return value
        return value

    def _merge_home(self, home: Any, home_video: Any) -> Dict[str, Any]:
        h = self._normalize_json(home)
        if not isinstance(h, dict):
            h = {"class": []}
        hv = self._normalize_json(home_video)
        if isinstance(hv, dict) and hv.get("list") and not h.get("list"):
            h = dict(h)
            h["list"] = hv["list"]
        elif isinstance(hv, list) and hv and not h.get("list"):
            h = dict(h)
            h["list"] = hv
        return h

    def close(self) -> None:
        for spider in list(self._spiders.values()):
            try:
                spider.destroy()
            except Exception:
                pass
        self._spiders.clear()
        self._modules.clear()


def _emit(out_stream: Any, payload: Dict[str, Any]) -> None:
    out_stream.write(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n")
    out_stream.flush()


def main() -> int:
    # Reserve original stdout strictly for NDJSON frames; redirect stray print() to stderr.
    rpc_out = sys.stdout
    sys.stdout = sys.stderr

    host = PythonSpiderHost()
    _emit(rpc_out, {"event": "ready", "version": "1.0.0", "python": sys.version.split()[0]})

    try:
        for raw_line in sys.stdin:
            line = raw_line.strip()
            if not line:
                continue
            req_id = None
            try:
                req = json.loads(line)
                req_id = req.get("id")
                op = req.get("op")
                if op == "ping":
                    _emit(rpc_out, {"id": req_id, "ok": True, "result": {"pong": True}})
                elif op == "call":
                    res = host.call(
                        str(req.get("siteKey", "")),
                        str(req.get("scriptPath", "")),
                        str(req.get("ext", "") or ""),
                        str(req.get("method", "")),
                        req.get("args") or {},
                    )
                    _emit(rpc_out, {"id": req_id, "ok": True, "result": res})
                elif op == "shutdown":
                    _emit(rpc_out, {"id": req_id, "ok": True, "result": {"bye": True}})
                    break
                else:
                    raise ValueError(f"Unknown op: {op}")
            except BaseException as exc:
                if isinstance(exc, (KeyboardInterrupt, SystemExit)):
                    break
                sys.stderr.write(traceback.format_exc())
                _emit(rpc_out, {"id": req_id, "ok": False, "error": str(exc) or exc.__class__.__name__})
    finally:
        host.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
