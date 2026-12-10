#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Trove 手机服务器（M6 专用）
================================
零依赖实现：仅用 Python 标准库（http.server + sqlite3 + json），
无需 pip install 任何东西，Termux 里 `pkg install python` 即可运行。

接口（与 App 的 WardrobeApi.kt 一一对应）：
    GET  /api/wardrobe/{kind}?user_id=...&updated_after=...
         -> 返回 JSON 数组
    POST /api/wardrobe/{kind}/upsert
         body: JSON 数组，按 id 合并（INSERT ... ON CONFLICT DO UPDATE）
         -> 返回 {"upserted": N}
    POST /api/wardrobe/{kind}/delete
         body: {"ids": [...]}
         -> 返回 {"deleted": N}

kind 取值：items / outfits / logs / members

可选访问令牌：
    设置环境变量 TROVE_TOKEN 后，所有 /api/* 与 /images/* 请求必须携带
    请求头 X-Trove-Token: <token>（或 Authorization: Bearer <token>），
    否则返回 401。未设置时行为与旧版一致（无鉴权，适合纯内网使用）。

启动：
    python app.py
    默认监听 0.0.0.0:8000，数据库文件放在脚本同目录的 wardrobe.db
"""

import base64
import hmac
import json
import os
import re
import sqlite3
import sys
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DB_PATH = (
    os.environ.get("TROVE_DB")
    or os.environ.get("WARDROBE_DB")
    or os.path.join(BASE_DIR, "wardrobe.db")
)
IMAGES_DIR = (
    os.environ.get("TROVE_IMAGES")
    or os.environ.get("WARDROBE_IMAGES")
    or os.path.join(BASE_DIR, "wardrobe_images")
)
PORT = int(os.environ.get("TROVE_PORT") or os.environ.get("WARDROBE_PORT") or "8000")
TOKEN = (os.environ.get("TROVE_TOKEN") or "").strip()

# 图片文件名白名单：UUID.jpg 之类，防目录穿越
IMAGE_NAME_RE = re.compile(r"^[A-Za-z0-9._-]+$")
IMAGE_CONTENT_TYPES = {
    ".jpg": "image/jpeg",
    ".jpeg": "image/jpeg",
    ".png": "image/png",
    ".webp": "image/webp",
}

# 各 kind 的列定义（与 App 的 DTO /SerialName 完全对应）
# 注意：列类型故意不写，SQLite 走无类型亲和，存什么类型就返回什么类型，
# 这样 App 端拿到的 price 仍是数字、favorite 仍是布尔（见 BOOL_COLUMNS 转换）。
SCHEMAS = {
    "items": [
        "id", "user_id", "name", "category", "color", "season", "brand", "size",
        "price", "image_path", "notes", "favorite", "status", "member_id",
        "created_at", "updated_at", "deleted_at", "device_id",
    ],
    "outfits": [
        "id", "user_id", "name", "item_ids", "occasion", "season", "image_path",
        "notes", "worn_count", "last_worn_at", "member_id", "created_at",
        "updated_at", "deleted_at", "device_id",
    ],
    "logs": [
        "id", "user_id", "outfit_id", "item_ids", "worn_on", "occasion", "notes",
        "created_at", "device_id",
    ],
    "members": [
        "id", "user_id", "name", "role", "sort_order", "created_at",
        "updated_at", "deleted_at", "device_id",
    ],
}

# 需要按布尔输出的列（SQLite 里存 0/1，JSON 里必须是 true/false 才能被 App 解析）
BOOL_COLUMNS = {"favorite"}
INT_COLUMNS = {"worn_count", "sort_order"}
FLOAT_COLUMNS = {"price"}

# logs 表没有 updated_at，增量同步用 created_at 代替
TIME_COLUMN = {"logs": "created_at"}


def get_conn():
    conn = sqlite3.connect(DB_PATH, timeout=30)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    os.makedirs(IMAGES_DIR, exist_ok=True)
    conn = get_conn()
    for kind, cols in SCHEMAS.items():
        conn.execute(
            "CREATE TABLE IF NOT EXISTS {} ({}, PRIMARY KEY (id))".format(
                kind, ", ".join(cols)
            )
        )
    # 常用查询索引
    for kind in SCHEMAS:
        conn.execute(
            "CREATE INDEX IF NOT EXISTS idx_{}_user ON {}(user_id)".format(kind, kind)
        )
    conn.commit()
    conn.close()


def _coerce_out(col, value):
    """DB -> JSON：把存储类型还原成 App 期望的 JSON 类型"""
    if value is None:
        return None
    if col in BOOL_COLUMNS:
        return bool(value)
    if col in INT_COLUMNS:
        try:
            return int(value)
        except (TypeError, ValueError):
            return 0
    if col in FLOAT_COLUMNS:
        try:
            return float(value)
        except (TypeError, ValueError):
            return 0.0
    return value


def select_rows(kind, user_id, updated_after, limit=None):
    cols = SCHEMAS[kind]
    time_col = TIME_COLUMN.get(kind, "updated_at")
    sql = "SELECT * FROM {}".format(kind)
    where, params = [], []
    if user_id:
        where.append("user_id = ?")
        params.append(user_id)
    if updated_after:
        where.append("{} > ?".format(time_col))
        params.append(updated_after)
    if where:
        sql += " WHERE " + " AND ".join(where)
    if limit:
        sql += " ORDER BY {0} DESC LIMIT {1}".format(time_col, int(limit))
    conn = get_conn()
    try:
        rows = []
        for r in conn.execute(sql, params):
            rows.append({c: _coerce_out(c, r[c]) for c in cols})
        return rows
    finally:
        conn.close()


def upsert_rows(kind, rows):
    cols = SCHEMAS[kind]
    placeholders = ", ".join("?" for _ in cols)
    col_list = ", ".join(cols)
    updates = ", ".join("{0}=excluded.{0}".format(c) for c in cols if c != "id")
    sql = (
        "INSERT INTO {0} ({1}) VALUES ({2}) "
        "ON CONFLICT(id) DO UPDATE SET {3}"
    ).format(kind, col_list, placeholders, updates)
    conn = get_conn()
    n = 0
    try:
        for row in rows:
            vals = []
            for c in cols:
                v = row.get(c)
                if c in BOOL_COLUMNS and v is not None:
                    v = 1 if v else 0
                vals.append(v)
            conn.execute(sql, vals)
            n += 1
        conn.commit()
        return n
    finally:
        conn.close()


def save_image(name, data_b64):
    if not name or not IMAGE_NAME_RE.match(name):
        raise ValueError("invalid image name: {!r}".format(name))
    path = os.path.join(IMAGES_DIR, name)
    if os.path.exists(path) and os.path.getsize(path) > 0:
        return {"saved": False, "existed": True, "name": name}
    raw = base64.b64decode(data_b64)
    tmp = path + ".tmp"
    with open(tmp, "wb") as f:
        f.write(raw)
    os.replace(tmp, path)
    return {"saved": True, "existed": False, "name": name, "bytes": len(raw)}


def image_path_for(name):
    if not name or not IMAGE_NAME_RE.match(name):
        return None
    path = os.path.join(IMAGES_DIR, name)
    if os.path.isfile(path) and os.path.getsize(path) > 0:
        return path
    return None


def now_iso():
    return datetime.utcnow().strftime("%Y-%m-%dT%H:%M:%S.") + "{:03d}Z".format(
        datetime.utcnow().microsecond // 1000
    )


def delete_rows(kind, ids):
    if not ids:
        return 0
    conn = get_conn()
    n = 0
    try:
        if kind == "logs":
            for row_id in ids:
                cur = conn.execute("DELETE FROM logs WHERE id = ?", (row_id,))
                n += cur.rowcount
        else:
            ts = now_iso()
            for row_id in ids:
                cur = conn.execute(
                    "UPDATE {0} SET deleted_at = ?, updated_at = ? WHERE id = ?".format(kind),
                    (ts, ts, row_id),
                )
                n += cur.rowcount
        conn.commit()
        return n
    finally:
        conn.close()


class Handler(BaseHTTPRequestHandler):
    server_version = "WardrobeServer/1.0 (M6)"

    def _authorized(self):
        """TROVE_TOKEN 未设置时一律放行；设置后校验 X-Trove-Token / Bearer"""
        if not TOKEN:
            return True
        supplied = (self.headers.get("X-Trove-Token") or "").strip()
        if not supplied:
            auth = (self.headers.get("Authorization") or "").strip()
            if auth.lower().startswith("bearer "):
                supplied = auth[7:].strip()
        return bool(supplied) and hmac.compare_digest(supplied, TOKEN)

    def _require_auth(self):
        if self._authorized():
            return True
        self.send_response(401)
        body = json.dumps({"error": "unauthorized"}).encode("utf-8")
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("WWW-Authenticate", 'Bearer realm="trove"')
        self.end_headers()
        self.wfile.write(body)
        return False

    def _send(self, code, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self._send(200, {})

    def do_GET(self):
        parsed = urlparse(self.path)
        parts = [p for p in parsed.path.split("/") if p]
        qs = parse_qs(parsed.query)
        if len(parts) == 3 and parts[0] == "api" and parts[1] == "wardrobe" and parts[2] in SCHEMAS:
            if not self._require_auth():
                return
            user_id = qs.get("user_id", [""])[0]
            updated_after = qs.get("updated_after", [""])[0]
            limit_raw = qs.get("limit", [""])[0]
            limit = int(limit_raw) if limit_raw.isdigit() else None
            try:
                self._send(200, select_rows(parts[2], user_id, updated_after, limit))
            except Exception as e:  # noqa: BLE001
                self._send(500, {"error": str(e)})
        elif len(parts) == 2 and parts[0] == "images":
            if not self._require_auth():
                return
            self._serve_image(parts[1])
        elif parsed.path == "/":
            self._serve_static("wardrobe.html", "text/html; charset=utf-8")
        elif parsed.path == "/health":
            self._send(200, {"ok": True, "service": "trove", "port": PORT})
        elif parsed.path in ("/wardrobe.html", "/wardrobe"):
            self._serve_static("wardrobe.html", "text/html; charset=utf-8")
        elif parsed.path == "/home":
            self._serve_static("home.html", "text/html; charset=utf-8")
        else:
            self._send(404, {"error": "not found"})

    def _serve_static(self, filename, content_type):
        base = os.path.dirname(os.path.abspath(__file__))
        path = os.path.join(base, filename)
        try:
            with open(path, "rb") as f:
                body = f.read()
        except OSError:
            self._send(404, {"error": "static file not found: " + filename})
            return
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(body)

    def _serve_image(self, name):
        path = image_path_for(name)
        if path is None:
            self._send(404, {"error": "image not found: " + name})
            return
        ext = os.path.splitext(name)[1].lower()
        content_type = IMAGE_CONTENT_TYPES.get(ext, "application/octet-stream")
        try:
            with open(path, "rb") as f:
                body = f.read()
        except OSError:
            self._send(404, {"error": "image not found: " + name})
            return
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Cache-Control", "public, max-age=31536000")
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        parsed = urlparse(self.path)
        parts = [p for p in parsed.path.split("/") if p]
        if parts and parts[0] == "api":
            if not self._require_auth():
                return
        if len(parts) == 3 and parts[0] == "api" and parts[1] == "wardrobe" and parts[2] == "images":
            try:
                length = int(self.headers.get("Content-Length", "0"))
                raw = self.rfile.read(length).decode("utf-8") if length else "{}"
                payload = json.loads(raw)
                name = payload.get("name") or ""
                data_b64 = payload.get("data") or ""
                if not data_b64:
                    self._send(400, {"error": "missing data"})
                    return
                self._send(200, save_image(name, data_b64))
            except Exception as e:  # noqa: BLE001
                self._send(500, {"error": str(e)})
            return
        if (
            len(parts) == 4
            and parts[0] == "api"
            and parts[1] == "wardrobe"
            and parts[2] in SCHEMAS
            and parts[3] == "upsert"
        ):
            try:
                length = int(self.headers.get("Content-Length", "0"))
                raw = self.rfile.read(length).decode("utf-8") if length else "[]"
                rows = json.loads(raw)
                if not isinstance(rows, list):
                    self._send(400, {"error": "body must be a JSON array"})
                    return
                self._send(200, {"upserted": upsert_rows(parts[2], rows)})
            except Exception as e:  # noqa: BLE001
                self._send(500, {"error": str(e)})
            return
        if (
            len(parts) == 4
            and parts[0] == "api"
            and parts[1] == "wardrobe"
            and parts[2] in SCHEMAS
            and parts[3] == "delete"
        ):
            try:
                length = int(self.headers.get("Content-Length", "0"))
                raw = self.rfile.read(length).decode("utf-8") if length else "{}"
                payload = json.loads(raw)
                ids = payload.get("ids") or []
                if not isinstance(ids, list) or not ids:
                    self._send(400, {"error": "body must contain non-empty ids array"})
                    return
                self._send(200, {"deleted": delete_rows(parts[2], ids)})
            except Exception as e:  # noqa: BLE001
                self._send(500, {"error": str(e)})
            return
        self._send(404, {"error": "not found"})

    def log_message(self, fmt, *args):
        sys.stderr.write("[%s] %s\n" % (datetime.now().strftime("%H:%M:%S"), fmt % args))


def main():
    init_db()
    server = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    print("=" * 50)
    print("  Trove 服务器已启动")
    print("  监听: http://0.0.0.0:{}".format(PORT))
    print("  数据库: {}".format(DB_PATH))
    print("  鉴权: {}".format("已启用（TROVE_TOKEN）" if TOKEN else "未启用"))
    print("  Ctrl+C 停止")
    print("=" * 50)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
