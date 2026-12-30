#!/usr/bin/env python3
"""Minimal local-only HTTP server for headless runtime smoke tests.

Maps:
  /smoke/*         -> android/reader/runtime-js/smoke/*
  /_app/runtime/*  -> android/reader/webview/src/main/assets/runtime/*
"""
import http.server
import mimetypes
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
SMOKE_DIR = ROOT / "android" / "reader" / "runtime-js" / "smoke"
RUNTIME_DIR = ROOT / "android" / "reader" / "webview" / "src" / "main" / "assets" / "runtime"

mimetypes.add_type("application/javascript", ".js")
mimetypes.add_type("text/html; charset=utf-8", ".html")


class SmokeHandler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split("?", 1)[0]
        target = None
        if path.startswith("/_app/runtime/"):
            rel = path[len("/_app/runtime/"):]
            candidate = (RUNTIME_DIR / rel).resolve()
            if candidate.parent == RUNTIME_DIR.resolve() and candidate.is_file():
                target = candidate
        elif path.startswith("/smoke/"):
            rel = path[len("/smoke/"):]
            candidate = (SMOKE_DIR / rel).resolve()
            if candidate.parent == SMOKE_DIR.resolve() and candidate.is_file():
                target = candidate
        elif path == "/":
            target = SMOKE_DIR / "fixture.html"

        if target is None:
            self.send_response(404)
            self.end_headers()
            return

        data = target.read_bytes()
        ctype = mimetypes.guess_type(str(target))[0] or "application/octet-stream"
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, format, *args):
        return


def main():
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 4173
    server = http.server.ThreadingHTTPServer(("127.0.0.1", port), SmokeHandler)
    print(f"SMOKE_SERVER_READY http://127.0.0.1:{port}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
