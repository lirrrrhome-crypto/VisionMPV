"""Sample TVBox Python Spider fixture for end-to-end verification."""
from __future__ import annotations

from base.spider import Spider as BaseSpider


class Spider(BaseSpider):
    def getName(self):
        return "Python示例源"

    def init(self, extend=""):
        # Deliberate noisy stdout print: worker.py must route this to stderr so NDJSON stays intact
        print("noisy spider init log:", extend)
        self.ext = extend or "py-default"
        self.setCache("greeting", f"ok:{self.ext}")

    def homeContent(self, filter):
        return {
            "class": [
                {"type_id": "py_movie", "type_name": "Py电影"},
                {"type_id": "py_tv", "type_name": "Py剧集"},
            ]
        }

    def homeVideoContent(self):
        return {
            "list": [
                {
                    "vod_id": "py_001",
                    "vod_name": f"Python测试片({self.getCache('greeting')})",
                    "vod_pic": "https://example.org/py1.jpg",
                    "vod_remarks": "Dolby Vision",
                }
            ]
        }

    def categoryContent(self, tid, pg, filter, extend):
        tag = extend.get("area", "all") if isinstance(extend, dict) else "all"
        return {
            "page": int(pg),
            "list": [
                {
                    "vod_id": f"{tid}_{pg}",
                    "vod_name": f"Py列表-{tid}-p{pg}-{tag}",
                    "vod_pic": "https://example.org/py2.jpg",
                    "vod_remarks": "4K",
                }
            ],
        }

    def detailContent(self, ids):
        vid = ids[0] if ids else "unknown"
        return {
            "list": [
                {
                    "vod_id": vid,
                    "vod_name": f"Py详情:{vid}",
                    "vod_play_from": "Py专线",
                    "vod_play_url": f"正片$py_play_{vid}",
                }
            ]
        }

    def searchContent(self, key, quick, pg="1"):
        return {
            "page": int(pg),
            "list": [
                {
                    "vod_id": f"py_hit_{key}",
                    "vod_name": f"Py搜索:{key}",
                    "vod_pic": "",
                    "vod_remarks": f"quick={quick}",
                }
            ],
        }

    def playerContent(self, flag, id, vipFlags):
        return {
            "parse": 0,
            "url": f"https://cdn.example.org/py/{flag}/{id}.m3u8",
            "header": {"User-Agent": "VisionCompanionTest/1.0"},
        }

    def localProxy(self, params):
        val = params.get("echo", "empty")
        return [200, "text/plain; charset=utf-8", f"py-proxy:{val}"]
