"""Loopback-only Maven prefetch mirror. Resolver owns the single HTTP retry."""
from contextlib import contextmanager
from email.utils import parsedate_to_datetime
from http.client import HTTPConnection, HTTPSConnection
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import math
import re
import shutil
from threading import Thread
import time
from urllib.parse import urlsplit

CENTRAL = "https://repo.maven.apache.org/maven2/"
MIN_SECONDS = 60
MAX_SECONDS = 120


def retry_after(values, now):
    if not values:
        return MIN_SECONDS
    if len(values) != 1:
        return MAX_SECONDS + 1
    value = values[0].strip()
    try:
        if value.isascii() and value.isdecimal():
            seconds = int(value)
        else:
            when = parsedate_to_datetime(value)
            if when.tzinfo is None:
                return MAX_SECONDS + 1
            seconds = math.ceil(when.timestamp() - now)
    except (ValueError, TypeError, OverflowError, OSError):
        return MAX_SECONDS + 1
    # Resolver declines a delay above intervalMax. Preserve that refusal.
    return min(MAX_SECONDS + 1, max(MIN_SECONDS, seconds))


@contextmanager
def central_mirror(origin=CENTRAL):
    parts = urlsplit(origin)
    # The only alternate origin is the qualification harness's loopback fixture.
    if origin == CENTRAL:
        connection = HTTPSConnection
    elif re.fullmatch(r"http://127[.]0[.]0[.]1:[0-9]+/", origin):
        connection = HTTPConnection
    else:
        raise ValueError("unexpected Maven origin")

    class Handler(BaseHTTPRequestHandler):
        def request_artifact(self):
            path = self.path
            if not re.fullmatch(r"/[A-Za-z0-9_.+~/-]+", path) or any(
                s in ("", ".", "..") for s in path[1:].split("/")
            ):
                self.send_error(400)
                return
            upstream = connection(parts.hostname, parts.port, timeout=60)
            try:
                upstream.request(self.command, parts.path.rstrip("/") + path,
                                 headers={"Accept-Encoding": "identity", "User-Agent": "Lightyear-CI-Maven/1"})
                reply = upstream.getresponse()
                if 300 <= reply.status < 400:
                    self.send_error(502, "upstream redirect refused")
                    return
                self.send_response(reply.status)
                if reply.status == 429:
                    self.send_header("Retry-After", str(retry_after(reply.headers.get_all("Retry-After"), time.time())))
                for name in ("Content-Length", "Content-Type", "Last-Modified", "ETag"):
                    value = reply.getheader(name)
                    if value is not None:
                        self.send_header(name, value)
                self.end_headers()
                if self.command == "GET":
                    shutil.copyfileobj(reply, self.wfile)
            finally:
                upstream.close()

        do_GET = do_HEAD = request_artifact

        def log_message(self, *_):
            pass

    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        thread = Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            yield f"http://127.0.0.1:{server.server_port}/"
        finally:
            server.shutdown()
            thread.join()
