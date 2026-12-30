"""Opt-in localhost demonstration. No production credentials, proxy or mutation routes.

In the isolated hosted fixture, run python -m lightyear_preview --synthetic with
src on PYTHONPATH. Give the printed port to the separate 127.0.0.1 explorer via
LIGHTYEAR_SYNTHETIC_PREVIEW_PORT to expose its Estate link. Leave unset otherwise.
The demo epoch only distinguishes synthetic sessions. All examples are public.
"""
from __future__ import annotations

import argparse
import json
import re
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qsl, urlsplit

from .reader import Access, Reader, Refusal, opaque
from .registry import SCOPES

ROOT = Path(__file__).resolve().parents[2] / "knowledge" / "preview"
PREFIX = "/api/tower/v1/"
ASSETS = {"/": ("index.html", "text/html"), "/reader.js": ("reader.js", "text/javascript"),
          "/reader.css": ("reader.css", "text/css")}


class PreviewServer(ThreadingHTTPServer):
    """Enabled only by a separate synthetic process, never by the graph server."""

    def __init__(self, port=0, *, synthetic=False):
        if not synthetic or port == 8768 or (port and not 1024 <= port <= 65535):
            raise ValueError("Explicit synthetic preview and a permitted loopback port required")
        super().__init__(("127.0.0.1", port), Handler)
        self.host = f"localhost:{self.server_port}"
        self.user = Access("demo", "synthetic-reader", opaque(), "read-only", frozenset(SCOPES),
                           time.monotonic() + 3600)
        self.reader = Reader(lambda: self.user)

    def service_actions(self):
        with self.reader.lock:
            if self.user is None or self.user.expires <= self.reader.clock():
                self.reader._rotate(None)
                return
            self.reader._rotate(self.user)
            for nav, view in list(self.reader.views.items()):
                if view.owner != self.user or view.deadline <= self.reader.clock():
                    del self.reader.views[nav]


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        # Navigation handles never belong in access logs.
        pass

    def send_error(self, code, message=None, explain=None):
        self._response(405 if code == 501 else code, {"reason": "unavailable"})

    def _response(self, code, data, mime="application/json"):
        if getattr(self, "request_user", None) is not None:
            try:
                if (self.server.reader.authorize(self.request_user.epoch) != self.request_user
                        or self.request_context != self.server.reader.context):
                    raise Refusal(403)
            except Refusal as denied:
                code, data, mime = denied.code, {"reason": denied.reason}, "application/json"
        body = json.dumps(data).encode() if isinstance(data, dict) else data
        self.send_response(code)
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Type", mime + "; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Content-Security-Policy", "default-src 'self'; base-uri 'none'; "
                         "frame-ancestors 'none'; object-src 'none'; form-action 'none'")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Cross-Origin-Resource-Policy", "same-origin")
        self.send_header("Cross-Origin-Opener-Policy", "same-origin")
        self.send_header("Referrer-Policy", "no-referrer")
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def do_GET(self):
        self.request_user = None
        self.request_context = None
        try:
            self._get()
        except Refusal as exc:
            self._response(exc.code, {"reason": exc.reason})
        except (UnicodeError, ValueError):
            self._response(400, {"reason": "invalid"})
        except (ConnectionError, TimeoutError):
            return
        except Exception:
            self._response(503, {"reason": "index_error"})

    def _get(self):
        if (self.headers.get_all("Host") != [self.server.host] or "Authorization" in self.headers
                or "Cookie" in self.headers or "Proxy-Authorization" in self.headers):
            raise Refusal(403)
        parts = urlsplit(self.path)
        if parts.netloc or parts.scheme or parts.fragment or len(self.path) > 4096:
            raise Refusal(400)
        if parts.path in ASSETS and not parts.query:
            filename, mime = ASSETS[parts.path]
            data = (ROOT / filename).read_bytes()
            if parts.path == "/":
                user = self.server.user
                if user is None:
                    raise Refusal(401)
                with self.server.reader.lock:
                    self.request_user = self.server.reader.authorize(user.epoch)
                    self.request_context = self.server.reader.context
                data = data.replace(b"__DEMO_EPOCH__", user.epoch.encode("ascii"))
            self._response(200, data, mime)
            return
        if not parts.path.startswith(PREFIX):
            raise Refusal(404)
        supplied = self.headers.get_all("X-Preview-Epoch") or []
        if len(supplied) != 1:
            raise Refusal(401)
        reader = self.server.reader
        with reader.lock:
            user = self.request_user = reader.authorize(supplied[0])
            self.request_context = reader.context
        # Correlate even the first history reply before either tab has a known pair.
        # This public nonce grants no access. Never echo arbitrary header text.
        requests = self.headers.get_all("X-Preview-Request") or []
        valid = len(requests) == 1 and re.fullmatch(r"[0-9a-f]{32}", requests[0]) is not None
        pairs = parse_qsl(parts.query, keep_blank_values=True, strict_parsing=True,
                          max_num_fields=24, errors="strict")
        data = reader.read(parts.path[len(PREFIX):], pairs, user.epoch, valid_request=valid)
        data["request_id"] = requests[0]
        self._response(200, json.dumps(data).encode())


def main():
    parser = argparse.ArgumentParser(allow_abbrev=False)
    parser.add_argument("--synthetic", required=True, action="store_true")
    parser.add_argument("--port", type=int, default=0)
    args = parser.parse_args()
    with PreviewServer(args.port, synthetic=args.synthetic) as server:
        print(f"http://{server.host}/", flush=True)
        server.serve_forever()


if __name__ == "__main__":
    main()
