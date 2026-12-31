#!/usr/bin/env python3
"""Local-only HTTP server serving generated EPUB fixtures through BookFlow's CSP + runtime envelope.

Routes:
  /_app/runtime/<file>          -> android/reader/webview/src/main/assets/runtime/<file>
  /book/<epub_key>/<zip_path>   -> Entry inside tools/epub-audit/out/<epub>.epub
                                   (XHTML entries get BookFlow CSP + <base href> + runtime script)
"""
from __future__ import annotations

import http.server
import mimetypes
import re
import sys
import urllib.parse
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = ROOT / "tools" / "epub-audit" / "out"
RUNTIME_DIR = ROOT / "android" / "reader" / "webview" / "src" / "main" / "assets" / "runtime"

EPUBS = {
    "epub3": OUT_DIR / "bookflow_render_torture_epub3.epub",
    "quirks": OUT_DIR / "bookflow_render_quirks_edge.epub",
}

NONCE = "bf-audit-nonce-1"

mimetypes.add_type("application/javascript", ".js")
mimetypes.add_type("application/xhtml+xml", ".xhtml")
mimetypes.add_type("text/css", ".css")
mimetypes.add_type("font/woff2", ".woff2")
mimetypes.add_type("image/webp", ".webp")
mimetypes.add_type("image/svg+xml", ".svg")
mimetypes.add_type("audio/wav", ".wav")
mimetypes.add_type("video/mp4", ".mp4")

CSP = (
    f"default-src 'none'; script-src 'nonce-{NONCE}'; "
    "style-src 'self' 'unsafe-inline'; font-src 'self' data:; "
    "img-src 'self' data: blob:; media-src 'self' data: blob:; "
    "object-src 'none'; base-uri 'self'; form-action 'none';"
)

SCRIPT_RE = re.compile(r"<script\b[^>]*>[\s\S]*?</script>", re.I)
EMBED_RE = re.compile(r"<(iframe|object|embed|applet|base)\b[^>]*>([\s\S]*?</\1>)?", re.I)
META_HTTP_RE = re.compile(r"<meta\b[^>]*\bhttp-equiv\s*=\s*(?:\"[^\"]*\"|'[^']*'|[^\s>]+)[^>]*/?>", re.I)
META_VP_RE = re.compile(r"<meta\b[^>]*\bname\s*=\s*(?:\"viewport\"|'viewport'|viewport)[^>]*/?>", re.I)
HTML_OPEN_RE = re.compile(r"<html\b([^>]*)>", re.I)
HEAD_OPEN_RE = re.compile(r"<head\b[^>]*>", re.I)
BODY_CLOSE_RE = re.compile(r"</body>", re.I)

BRIDGE_SHIM = f"""<script nonce="{NONCE}">
(function () {{
  window.__bfEvents = [];
  window.__bfErrors = [];
  window.__bfCsp = [];
  window.__bfListener = null;
  window.addEventListener('error', function (e) {{
    if (e.target && (e.target.tagName === 'IMG' || e.target.tagName === 'SCRIPT' || e.target.tagName === 'LINK')) {{
      if (e.target.getAttribute && e.target.getAttribute('data-expect-broken') === 'true') return;
      if (e.target.tagName === 'IMG') return; // checked explicitly by naturalWidth audit
    }}
    window.__bfErrors.push(String(e.message || (e.target && e.target.outerHTML) || e));
  }}, true);
  window.addEventListener('unhandledrejection', function (e) {{
    window.__bfErrors.push('rejection:' + String(e.reason || e));
  }});
  document.addEventListener('securitypolicyviolation', function (e) {{
    window.__bfCsp.push(e.violatedDirective + ':' + (e.blockedURI || 'inline'));
  }});
  window.BookFlowBridge = {{
    postMessage: function (raw) {{
      try {{ window.__bfEvents.push(JSON.parse(raw)); }}
      catch (err) {{ window.__bfEvents.push({{ parseError: String(err), raw: String(raw) }}); }}
    }},
    addEventListener: function (type, fn) {{
      if (type === 'message') window.__bfListener = fn;
    }}
  }};
  window.__bfSend = function (type, payload) {{
    if (!window.__bfListener) return false;
    window.__bfListener({{
      data: JSON.stringify({{ schema: 1, sessionId: 'audit-session-1', type: type, payload: payload || {{}} }})
    }});
    return true;
  }};
}})();
</script>"""


def replace_outside_comments(doc: str, regex: re.Pattern[str]) -> str:
    if "<!--" not in doc:
        return regex.sub("", doc)
    out: list[str] = []
    i = 0
    while i < len(doc):
        cstart = doc.find("<!--", i)
        if cstart < 0:
            out.append(regex.sub("", doc[i:]))
            break
        if cstart > i:
            out.append(regex.sub("", doc[i:cstart]))
        cend = doc.find("-->", cstart + 4)
        end_idx = len(doc) if cend < 0 else cend + 3
        out.append(doc[cstart:end_idx])
        i = end_idx
    return "".join(out)


def find_outside_comments(doc: str, regex: re.Pattern[str]) -> re.Match[str] | None:
    if "<!--" not in doc:
        return regex.search(doc)
    i = 0
    while i < len(doc):
        cstart = doc.find("<!--", i)
        seg_end = len(doc) if cstart < 0 else cstart
        if seg_end > i:
            m = regex.search(doc, i, seg_end)
            if m:
                return m
        if cstart < 0:
            break
        cend = doc.find("-->", cstart + 4)
        i = len(doc) if cend < 0 else cend + 3
    return None


def prepare_chapter_html(raw: str, chapter_base_url: str) -> str:
    doc = raw.lstrip("\ufeff")
    # Match XhtmlPreparedDocument.kt Stage A (skipping comments)
    doc = replace_outside_comments(doc, SCRIPT_RE)
    doc = replace_outside_comments(doc, EMBED_RE)
    doc = replace_outside_comments(doc, META_HTTP_RE)
    doc = replace_outside_comments(doc, META_VP_RE)

    m_html = find_outside_comments(doc, HTML_OPEN_RE)
    if m_html:
        doc = doc[:m_html.start()] + f'<html{m_html.group(1)} data-bf-session="audit-session-1">' + doc[m_html.end():]
    else:
        doc = f'<html data-bf-session="audit-session-1"><head></head><body>{doc}</body></html>'

    head_inject = (
        f'<meta http-equiv="Content-Security-Policy" content="{CSP}" />\n'
        '<meta name="viewport" content="width=device-width, initial-scale=1.0, minimum-scale=1.0, maximum-scale=1.0, user-scalable=no" />\n'
        f'<base href="{chapter_base_url}" />\n'
        '<style id="bf-pre-reset">html,body{-webkit-text-size-adjust:100%;text-size-adjust:100%;margin:0;padding:0;}</style>\n'
        '<style id="bf-bundled-fonts"></style>\n'
        f'{BRIDGE_SHIM}'
    )
    m_head = find_outside_comments(doc, HEAD_OPEN_RE)
    if m_head:
        doc = doc[:m_head.end()] + "\n" + head_inject + doc[m_head.end():]
    else:
        doc = f"<head>\n{head_inject}\n</head>\n" + doc

    runtime_tag = f'<script nonce="{NONCE}" src="/_app/runtime/reader_runtime.js" defer="defer"></script>'
    m_body = find_outside_comments(doc, BODY_CLOSE_RE)
    if m_body:
        doc = doc[:m_body.start()] + runtime_tag + "\n" + doc[m_body.start():]
    else:
        doc = doc + "\n" + runtime_tag
    return doc


class AuditHandler(http.server.BaseHTTPRequestHandler):
    def do_GET(self) -> None:
        raw_path = self.path.split("?", 1)[0]
        if raw_path.startswith("/_app/runtime/"):
            rel = raw_path[len("/_app/runtime/"):]
            candidate = (RUNTIME_DIR / rel).resolve()
            if candidate.parent == RUNTIME_DIR.resolve() and candidate.is_file():
                data = candidate.read_bytes()
                self._send(200, "application/javascript; charset=utf-8", data, csp=False)
                return
            self._send(404, "text/plain", b"not found", csp=False)
            return

        if raw_path.startswith("/book/"):
            parts = raw_path[len("/book/"):].split("/", 1)
            if len(parts) == 2 and parts[0] in EPUBS:
                epub_key, enc_entry = parts
                entry = urllib.parse.unquote(enc_entry)
                with zipfile.ZipFile(EPUBS[epub_key], "r") as zf:
                    if entry in zf.namelist():
                        raw_bytes = zf.read(entry)
                        if entry.lower().endswith((".xhtml", ".html")):
                            port = self.server.server_port
                            base_url = f"http://127.0.0.1:{port}/book/{epub_key}/{enc_entry}"
                            html = prepare_chapter_html(raw_bytes.decode("utf-8", errors="replace"), base_url)
                            # Serve as text/html just like Android WebView WebResourceResponse("text/html", ...)
                            self._send(200, "text/html; charset=utf-8", html.encode("utf-8"), csp=True)
                            return
                        ctype = mimetypes.guess_type(entry)[0] or "application/octet-stream"
                        self._send(200, ctype, raw_bytes, csp=False)
                        return

        self._send(404, "text/plain", b"not found", csp=False)

    def _send(self, code: int, ctype: str, data: bytes, csp: bool) -> None:
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        if csp:
            self.send_header("Content-Security-Policy", CSP)
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, format: str, *args) -> None:
        return


def main() -> None:
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 4185
    server = http.server.ThreadingHTTPServer(("127.0.0.1", port), AuditHandler)
    print(f"AUDIT_SERVER_READY http://127.0.0.1:{port}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
