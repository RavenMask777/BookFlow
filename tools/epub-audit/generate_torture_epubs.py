#!/usr/bin/env python3
"""Procedural EPUB 3 torture-test & EPUB 2 quirks fixture generator for BookFlow.

Generates:
  - tools/epub-audit/out/bookflow_render_torture_epub3.epub
  - tools/epub-audit/out/bookflow_render_quirks_edge.epub

Uses only Python 3 stdlib + local ffmpeg/convert (for JPEG/WebP/GIF) so all media
is procedurally generated with zero copyrighted assets and stays outside app/assets.
"""
from __future__ import annotations

import base64
import math
import os
import shutil
import struct
import subprocess
import sys
import tempfile
import urllib.parse
import xml.etree.ElementTree as ET
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
AUDIT_DIR = ROOT / "tools" / "epub-audit"
OUT_DIR = AUDIT_DIR / "out"
FONT_SRC_DIR = ROOT / "android" / "reader" / "style" / "src" / "main" / "assets" / "fonts"


# ---------------------------------------------------------------------------
# Pure-Python minimal PNG & WAV writers
# ---------------------------------------------------------------------------

def _png_chunk(ctype: bytes, data: bytes) -> bytes:
    crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)


def make_png(width: int, height: int, row_fn, color_type: int = 6) -> bytes:
    """Create a valid PNG using row_fn(y) -> bytes (RGB or RGBA row)."""
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type 0 (None)
        raw.extend(row_fn(y))
    ihdr = struct.pack(">IIBBBBB", width, height, 8, color_type, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=9)
    return (
        b"\x89PNG\r\n\x1a\n"
        + _png_chunk(b"IHDR", ihdr)
        + _png_chunk(b"IDAT", idat)
        + _png_chunk(b"IEND", b"")
    )


def make_solid_png(w: int, h: int, rgba: tuple[int, int, int, int]) -> bytes:
    row = bytes(rgba) * w
    return make_png(w, h, lambda _y: row, color_type=6)


def make_opaque_card_png(w: int = 240, h: int = 120) -> bytes:
    def row(y: int) -> bytes:
        out = bytearray(w * 4)
        for x in range(w):
            i = x * 4
            border = x < 4 or x >= w - 4 or y < 4 or y >= h - 4
            if border:
                out[i:i + 4] = bytes((217, 160, 91, 255))
            else:
                r = 34 + int(80 * x / max(1, w - 1))
                g = 48 + int(60 * y / max(1, h - 1))
                b = 88 + int(90 * (1 - x / max(1, w - 1)))
                out[i:i + 4] = bytes((r, g, b, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_alpha_chibi_png(w: int = 140, h: int = 160) -> bytes:
    """Alpha-transparent mascot/chibi silhouette with outline, blush, eyes, and soft shadow."""
    def row(y: int) -> bytes:
        out = bytearray(w * 4)
        cx = w / 2.0
        for x in range(w):
            i = x * 4
            # Soft shadow near bottom
            sh_dx = (x - cx) / 42.0
            sh_dy = (y - 146.0) / 8.0
            if sh_dx * sh_dx + sh_dy * sh_dy <= 1.0:
                out[i:i + 4] = bytes((0, 0, 0, 90))
            # Cloak body
            bd_dx = (x - cx) / 36.0
            bd_dy = (y - 112.0) / 34.0
            if y >= 82 and bd_dx * bd_dx + bd_dy * bd_dy <= 1.0:
                d = bd_dx * bd_dx + bd_dy * bd_dy
                if d > 0.80:
                    out[i:i + 4] = bytes((26, 32, 54, 255))
                else:
                    out[i:i + 4] = bytes((72, 130, 214, 255))
            # Head circle
            hd_dx = (x - cx) / 34.0
            hd_dy = (y - 54.0) / 32.0
            hd_d = hd_dx * hd_dx + hd_dy * hd_dy
            if hd_d <= 1.0:
                if hd_d > 0.82:
                    out[i:i + 4] = bytes((26, 32, 54, 255))
                elif y < 44:
                    out[i:i + 4] = bytes((235, 196, 108, 255))  # golden hair
                else:
                    out[i:i + 4] = bytes((255, 224, 198, 255))  # skin
                # Eyes
                if (x - (cx - 12)) ** 2 + (y - 58) ** 2 <= 18 or (x - (cx + 12)) ** 2 + (y - 58) ** 2 <= 18:
                    out[i:i + 4] = bytes((20, 28, 48, 255))
                # Blush
                if (x - (cx - 20)) ** 2 + (y - 66) ** 2 <= 14 or (x - (cx + 20)) ** 2 + (y - 66) ** 2 <= 14:
                    out[i:i + 4] = bytes((244, 114, 142, 220))
            # Crown star accent
            if abs(x - cx) + abs(y - 16) <= 10:
                out[i:i + 4] = bytes((250, 204, 21, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_mono_white_sketch_png(w: int = 240, h: int = 120) -> bytes:
    """Monochrome dark ink sketch on opaque #FFFFFF background."""
    def row(y: int) -> bytes:
        out = bytearray(b"\xff\xff\xff\xff" * w)
        for x in range(w):
            i = x * 4
            on_box = (
                (16 <= x <= 224 and y in (16, 17, 102, 103))
                or (16 <= y <= 103 and x in (16, 17, 223, 224))
            )
            on_ring = 28 <= math.hypot(x - 75, y - 60) <= 32
            on_line = 122 <= x <= 202 and abs(y - (60 + int(20 * math.sin((x - 122) / 12.0)))) <= 2
            if on_box or on_ring or on_line:
                out[i:i + 4] = bytes((20, 20, 24, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_transparent_ink_png(w: int = 220, h: int = 100, rgb: tuple[int, int, int] = (15, 15, 18)) -> bytes:
    """Transparent background line-art diagram (black-ink or white-ink)."""
    def row(y: int) -> bytes:
        out = bytearray(w * 4)
        for x in range(w):
            on_rect1 = (20 <= x <= 84 and y in (18, 19, 80, 81)) or (18 <= y <= 81 and x in (20, 21, 83, 84))
            on_rect2 = (136 <= x <= 200 and y in (18, 19, 80, 81)) or (18 <= y <= 81 and x in (136, 137, 199, 200))
            on_conn = 84 <= x <= 136 and 48 <= y <= 51
            on_dot = math.hypot(x - 52, y - 50) <= 9 or math.hypot(x - 168, y - 50) <= 9
            if on_rect1 or on_rect2 or on_conn or on_dot:
                i = x * 4
                out[i:i + 4] = bytes((*rgb, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_dark_glow_png(w: int = 240, h: int = 120) -> bytes:
    def row(y: int) -> bytes:
        out = bytearray(w * 4)
        for x in range(w):
            d = math.hypot(x - w / 2, y - h / 2)
            glow = max(0.0, 1.0 - d / 58.0) ** 2
            r = min(255, int(6 + 90 * glow))
            g = min(255, int(10 + 210 * glow))
            b = min(255, int(20 + 255 * glow))
            i = x * 4
            out[i:i + 4] = bytes((r, g, b, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_color_ln_png(w: int = 240, h: int = 140) -> bytes:
    """Colorful light-novel style illustration framed by a white border."""
    def row(y: int) -> bytes:
        out = bytearray(b"\xff\xff\xff\xff" * w)
        if 14 <= y < h - 14:
            for x in range(14, w - 14):
                i = x * 4
                d_sun = math.hypot(x - 175, y - 50)
                if d_sun < 22:
                    out[i:i + 4] = bytes((249, 115, 22, 255))
                elif y > 96:
                    out[i:i + 4] = bytes((29, 78, 137, 255))
                elif y > 74 and abs(x - 95) < (y - 54) * 1.4:
                    out[i:i + 4] = bytes((68, 138, 102, 255))
                else:
                    r = min(255, 195 + int(40 * y / h))
                    g = min(255, 145 + int(60 * x / w))
                    b = min(255, 175 - int(40 * y / h))
                    out[i:i + 4] = bytes((r, g, b, 255))
        return bytes(out)
    return make_png(w, h, row)


def make_divider_png(w: int = 800, h: int = 12) -> bytes:
    def row(y: int) -> bytes:
        out = bytearray(w * 4)
        for x in range(w):
            t = 1.0 - abs((x - w / 2) / (w / 2))
            alpha = int(255 * max(0.0, t))
            if abs(y - h / 2) <= 1.2 or abs(x - w / 2) <= 6:
                i = x * 4
                out[i:i + 4] = bytes((212, 162, 76, alpha))
        return bytes(out)
    return make_png(w, h, row)


def make_icon_png(size: int, rgb: tuple[int, int, int]) -> bytes:
    def row(y: int) -> bytes:
        out = bytearray(size * 4)
        c = (size - 1) / 2.0
        for x in range(size):
            d = math.hypot(x - c, y - c)
            if d <= c - 0.5:
                i = x * 4
                if abs(x - c) < 1.5 or abs(y - c) < 1.5:
                    out[i:i + 4] = bytes((255, 255, 255, 255))
                else:
                    out[i:i + 4] = bytes((*rgb, 255))
        return bytes(out)
    return make_png(size, size, row)


def make_highres_png(w: int = 3000, h: int = 4000) -> bytes:
    """Fast low-entropy 3000x4000 PNG (~18 KB) for high-res decode/memory testing."""
    band_a = bytes((48, 72, 118, 255)) * w
    band_b = bytes((72, 108, 152, 255)) * w
    band_c = bytes((224, 178, 92, 255)) * w
    return make_png(
        w,
        h,
        lambda y: band_c if (1920 <= y < 2080) else (band_a if (y // 200) % 2 == 0 else band_b),
    )


def make_wav_tone(duration_s: float = 0.25, freq_hz: float = 440.0, rate: int = 8000) -> bytes:
    n = int(duration_s * rate)
    samples = bytearray()
    for i in range(n):
        val = int(12000 * math.sin(2.0 * math.pi * freq_hz * i / rate))
        samples.extend(struct.pack("<h", val))
    data_len = len(samples)
    hdr = struct.pack(
        "<4sI4s4sIHHIIHH4sI",
        b"RIFF", 36 + data_len, b"WAVE", b"fmt ", 16,
        1, 1, rate, rate * 2, 2, 16, b"data", data_len,
    )
    return hdr + bytes(samples)


def run_convert_assets(tmp: Path) -> dict[str, bytes]:
    """Generate JPEG, static WebP, animated WebP, animated GIF, and tiny MP4 via ffmpeg/convert."""
    assets: dict[str, bytes] = {}
    has_convert = shutil.which("convert") is not None
    has_ffmpeg = shutil.which("ffmpeg") is not None

    def save_tmp(name: str, data: bytes) -> Path:
        p = tmp / name
        p.write_bytes(data)
        return p

    card_p = save_tmp("card.png", make_opaque_card_png(240, 140))
    pano_p = save_tmp("pano.png", make_opaque_card_png(640, 90))
    webtoon_p = save_tmp("webtoon.png", make_opaque_card_png(160, 720))
    port_p = save_tmp("portrait.png", make_opaque_card_png(180, 260))

    if has_convert:
        for key, src_p, out_name in [
            ("std.jpg", card_p, "std.jpg"),
            ("pano.jpg", pano_p, "pano.jpg"),
            ("webtoon.jpg", webtoon_p, "webtoon.jpg"),
            ("portrait.jpg", port_p, "portrait.jpg"),
            ("static.webp", card_p, "static.webp"),
        ]:
            out_p = tmp / out_name
            subprocess.run(["convert", str(src_p), "-quality", "80", str(out_p)], check=True)
            assets[key] = out_p.read_bytes()

        # 2-frame animated GIF
        f1 = save_tmp("f1.png", make_solid_png(100, 60, (44, 130, 201, 255)))
        f2 = save_tmp("f2.png", make_solid_png(100, 60, (231, 76, 60, 255)))
        gif_p = tmp / "anim.gif"
        subprocess.run(["convert", "-delay", "40", "-loop", "0", str(f1), str(f2), str(gif_p)], check=True)
        assets["anim.gif"] = gif_p.read_bytes()

        # 2-frame animated WebP (fallback to ffmpeg if convert lacks webp anim)
        anim_webp_p = tmp / "anim.webp"
        try:
            subprocess.run(["convert", "-delay", "40", "-loop", "0", str(f1), str(f2), str(anim_webp_p)], check=True)
            assets["anim.webp"] = anim_webp_p.read_bytes()
        except subprocess.CalledProcessError:
            assets["anim.webp"] = assets["static.webp"]

    if has_ffmpeg:
        mp4_p = tmp / "clip.mp4"
        subprocess.run([
            "ffmpeg", "-y", "-loglevel", "error",
            "-f", "lavfi", "-i", "color=c=#2563eb:s=160x90:d=0.4:r=10",
            "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(mp4_p),
        ], check=True)
        assets["clip.mp4"] = mp4_p.read_bytes()
    return assets


def make_svg_current_color() -> bytes:
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 40" width="180" height="40">'
        '<path d="M8 20 L68 20 M112 20 L172 20" stroke="currentColor" stroke-width="2"/>'
        '<polygon points="90,6 104,20 90,34 76,20" fill="none" stroke="currentColor" stroke-width="2"/>'
        '<circle cx="90" cy="20" r="4" fill="currentColor"/>'
        '</svg>'
    ).encode("utf-8")


def make_svg_hardcoded_black() -> bytes:
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 44">'
        '<rect x="6" y="6" width="168" height="32" rx="4" fill="none" stroke="#000000" stroke-width="2"/>'
        '<text x="90" y="27" text-anchor="middle" font-size="14" fill="#000000">BLACK INK SVG</text>'
        '</svg>'
    ).encode("utf-8")


def make_svg_card_img() -> bytes:
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 220 72" width="220" height="72">'
        '<defs><linearGradient id="sg" x1="0" y1="0" x2="1" y2="1">'
        '<stop offset="0%" stop-color="#1e3a8a"/><stop offset="100%" stop-color="#0f766e"/>'
        '</linearGradient></defs>'
        '<rect x="2" y="2" width="216" height="68" rx="8" fill="url(#sg)" stroke="#67e8f9" stroke-width="2"/>'
        '<text x="110" y="42" text-anchor="middle" font-family="sans-serif" font-size="15" fill="#f8fafc">EXTERNAL SVG CARD</text>'
        '</svg>'
    ).encode("utf-8")


def xhtml_doc(title: str, body: str, head_extra: str = "", body_attrs: str = "", lang: str = "en") -> str:
    safe_title = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!DOCTYPE html>\n'
        f'<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="{lang}" lang="{lang}">\n'
        '<head>\n'
        '  <meta charset="utf-8" />\n'
        f'  <title>{safe_title}</title>\n'
        f'  {head_extra}\n'
        '</head>\n'
        f'<body{(" " + body_attrs) if body_attrs else ""}>\n'
        f'{body}\n'
        '</body>\n'
        '</html>\n'
    )


def validate_xml(name: str, content: str) -> None:
    try:
        ET.fromstring(content.encode("utf-8"))
    except ET.ParseError as exc:
        raise ValueError(f"Invalid XML in {name}: {exc}") from exc


def write_epub(path: Path, entries: dict[str, bytes]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(path, "w") as zf:
        # EPUB spec: mimetype MUST be first and stored uncompressed
        zi = zipfile.ZipInfo("mimetype")
        zi.compress_type = zipfile.ZIP_STORED
        zf.writestr(zi, b"application/epub+zip")
        for rel in sorted(entries.keys()):
            if rel == "mimetype":
                continue
            zf.writestr(rel, entries[rel], compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)


# ---------------------------------------------------------------------------
# EPUB 3 Torture Fixture Builder
# ---------------------------------------------------------------------------

def build_epub3(tmp: Path) -> Path:
    media = run_convert_assets(tmp)
    inline_png_b64 = base64.b64encode(make_icon_png(32, (234, 88, 12))).decode("ascii")
    inline_svg_uri = "data:image/svg+xml;utf8," + urllib.parse.quote(
        '<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32">'
        '<circle cx="16" cy="16" r="14" fill="#0ea5e9"/><text x="16" y="21" text-anchor="middle" font-size="14" fill="#fff">S</text></svg>'
    )
    special_img_name = "panel icon (α) 1.png"
    special_img_href = "../Images/" + urllib.parse.quote(special_img_name)
    upper_img_name = "UPPER_FRAME.PNG"

    # Optional tiny OFL-1.1 font embedded under a custom non-colliding alias
    font_file = FONT_SRC_DIR / "atkinson-hyperlegible-latin-400-normal.woff2"
    font_bold_file = FONT_SRC_DIR / "atkinson-hyperlegible-latin-700-normal.woff2"
    has_font = font_file.is_file() and font_bold_file.is_file()

    css_base = """/* Base publisher stylesheet */
@import url("imported.css");
:root { --accent: #38bdf8; --panel-ink: #e2e8f0; --pad-sm: 10px; }
body { font-family: Georgia, serif; line-height: 1.5; }
.tid { font-family: monospace; font-weight: 700; font-size: 0.85em; }
.exp { font-size: 0.82em; opacity: 0.82; margin: 2px 0 10px 0; border-bottom: 1px dashed rgba(128,128,128,0.45); padding-bottom: 4px; }
.test-block { margin: 12px 0; padding: 8px 10px; border-left: 3px solid var(--accent, #38bdf8); }
.imp-target { color: #b91c1c !important; }
.bad-decl { color: #16a34a; broken-prop: ; font-size: calc(1em + 1px); margin: 4px /* mid-comment */ 0; }
.cascade-box p { padding: 4px; }
:is(.sel-a, .sel-b) .badge::before { content: "[BADGE] "; font-weight: 700; }
:where(.sel-a) .badge::after { content: " ✓"; }
.has-demo:has(> strong) { border: 2px solid #0284c7; padding: 6px; border-radius: 6px; }
.frame-corner { position: relative; padding: 10px 14px; border: 1px solid #64748b; }
.frame-corner::before { content: "⌜"; position: absolute; top: 2px; left: 4px; }
.frame-corner::after { content: "⌟"; position: absolute; bottom: 2px; right: 4px; }
.fx-filter { filter: contrast(1.1) saturate(1.2); }
.fx-blend { mix-blend-mode: multiply; background: #fde68a; padding: 4px; color: #111827; }
.fx-backdrop { background: rgba(15, 23, 42, 0.72); color: #f8fafc; backdrop-filter: blur(6px); padding: 8px; }
.fx-clip { clip-path: polygon(0 0, 96% 0, 100% 50%, 96% 100%, 0 100%); background: #1e293b; color: #f1f5f9; padding: 8px 16px; }
.fx-mask { -webkit-mask-image: linear-gradient(to right, #000 75%, transparent 100%); mask-image: linear-gradient(to right, #000 75%, transparent 100%); background: #0f172a; color: #f8fafc; padding: 8px; }
.fx-transform { transform: rotate(-1deg); background: #334155; color: #f8fafc; padding: 6px; }
.fx-opacity { opacity: 0.78; }
@media (prefers-color-scheme: dark) { .media-dark { border: 2px dotted #38bdf8; padding: 6px; } }
@media print { .print-only { display: none; } }
@supports (color: color-mix(in srgb, red 50%, blue)) { .mix-color { color: color-mix(in srgb, #0ea5e9 70%, #ffffff 30%); background: #0f172a; padding: 4px 8px; } }
@page { margin: 12pt; }
"""
    css_imported = """/* Imported stylesheet */
.imported-badge { display: inline-block; padding: 2px 8px; background: #0f766e; color: #ffffff; border-radius: 4px; font-weight: 700; }
"""
    css_panels = """/* System panels, cards, boxes, callouts */
.sys { position: relative; border-radius: 10px; padding: 14px 16px; margin: 14px 0; overflow: hidden; }
.sys-dark { background: linear-gradient(135deg, #0d1b2a 0%, #1b263b 60%, #132a3e 100%); color: #e2e8f0; border: 1px solid #38bdf8; box-shadow: 0 0 14px rgba(56, 189, 248, 0.35); }
.sys-radial { background: radial-gradient(circle at top left, #312e81 0%, #0f172a 70%); color: #f1f5f9; border: 2px double #a78bfa; }
.sys-repeat { background: repeating-linear-gradient(45deg, #111827, #111827 8px, #1f2937 8px, #1f2937 16px); color: #f3f4f6; border: 2px dashed #f59e0b; }
.sys-conic { background: conic-gradient(from 90deg, #1e293b, #0f172a, #1d4ed8, #1e293b); color: #f8fafc; border: 2px groove #60a5fa; }
.sys-light { background: linear-gradient(180deg, #fef9c3 0%, #fde68a 100%); color: #1c1917; border: 2px inset #b45309; }
.sys-neon { background: #050814; color: #e0f2fe; border: 2px solid #22d3ee; outline: 2px solid rgba(34, 211, 238, 0.45); outline-offset: 2px; text-shadow: 0 0 8px rgba(34, 211, 238, 0.7); box-shadow: 0 0 12px rgba(34, 211, 238, 0.4); }
.sys-rgba { background: rgba(30, 58, 138, 0.85); color: #f8fafc; border: 1px solid rgba(147, 197, 253, 0.7); }
.sys-flex { display: flex; flex-wrap: wrap; gap: 8px; }
.sys-chip { background: rgba(255, 255, 255, 0.12); padding: 4px 8px; border-radius: 6px; font-family: monospace; }
.sys-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.bar-track { width: 100%; height: 10px; background: rgba(255, 255, 255, 0.18); border-radius: 999px; overflow: hidden; margin-top: 3px; }
.bar-hp { width: 78%; height: 100%; background: #ef4444; }
.bar-mp { width: 54%; height: 100%; background: #3b82f6; }
.bar-exp { width: 32%; height: 100%; background: #22c55e; }
.sys-chibi { position: absolute; right: 6px; bottom: 0; height: 96px; width: auto; pointer-events: none; z-index: 3; }
.sys-ribbon { position: absolute; top: 6px; right: 6px; background: #dc2626; color: #fff; font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 4px; z-index: 4; }
.sys-neg { margin-left: -4px; background: rgba(250, 204, 21, 0.22); padding: 2px 6px; border-radius: 4px; }
.card-nested { border: 1px solid #64748b; padding: 8px; margin: 4px 0; border-radius: 6px; background: rgba(100, 116, 139, 0.12); }
.float-box { float: right; width: 38%; margin: 0 0 8px 12px; padding: 8px; border: 1px solid #0284c7; background: rgba(2, 132, 199, 0.14); border-radius: 6px; }
.clearfix { clear: both; }
.sticky-note { position: sticky; top: 0; background: #1e40af; color: #fff; padding: 4px 8px; border-radius: 4px; font-size: 12px; }
.fixed-probe { position: fixed; bottom: 4px; right: 4px; background: #7c2d12; color: #fff; padding: 2px 6px; font-size: 11px; opacity: 0.9; z-index: 5; }
.ov-hidden { overflow: hidden; border: 1px solid #475569; padding: 6px; max-height: 70px; }
.ov-scroll { overflow-x: auto; border: 1px solid #475569; padding: 6px; white-space: nowrap; }
.callout { border-left: 4px solid #f59e0b; background: rgba(245, 158, 11, 0.12); padding: 8px 12px; margin: 10px 0; }
.pullquote { font-size: 1.15em; font-style: italic; text-align: center; margin: 12px 18px; padding: 8px; border-top: 1px solid #64748b; border-bottom: 1px solid #64748b; }
"""
    font_css = ""
    if has_font:
        font_css = (
            '@font-face { font-family: "AuditCustomFont"; src: url("../Fonts/audit-regular.woff2") format("woff2"); font-weight: 400; font-style: normal; }\n'
            '@font-face { font-family: "AuditCustomFont"; src: url("../Fonts/audit-bold.woff2") format("woff2"); font-weight: 700; font-style: normal; }\n'
            '@font-face { font-family: "AuditMissingFont"; src: url("../Fonts/missing.woff2") format("woff2"); }\n'
        )
    css_extra = font_css + """
.drop-css::first-letter { font-size: 2.6em; float: left; line-height: 0.85; padding-right: 6px; font-weight: 700; }
.dropcap { font-size: 2.4em; float: left; line-height: 0.85; padding-right: 5px; font-weight: 700; }
hr.orn-grad { border: 0; height: 2px; background: linear-gradient(to right, transparent, #d4a24c, transparent); margin: 14px 0; }
hr.orn-glyph { border: 0; text-align: center; height: 1.4em; }
hr.orn-glyph::after { content: "— ✦ —"; letter-spacing: 0.35em; }
.spoiler-black { color: #000000; background: #000000; padding: 1px 4px; }
.spoiler-trans { color: transparent; background: #111111; padding: 1px 4px; }
.spoiler-blur { filter: blur(4px); }
.spoiler-bar { position: relative; display: inline-block; padding: 0 4px; }
.spoiler-bar::after { content: ""; position: absolute; inset: 0; background: #0f172a; }
.ghost-stroke { -webkit-text-stroke: 1px currentColor; color: transparent; font-weight: 700; font-size: 1.25em; }
.ghost-shadow { color: transparent; text-shadow: 0 0 6px currentColor; font-size: 1.2em; }
.glitch { display: inline-block; transform: skewX(-8deg); text-shadow: -2px 0 #ef4444, 2px 0 #06b6d4; font-weight: 700; }
.orn-frame { border: 8px solid transparent; border-image: linear-gradient(45deg, #d4a24c, #0ea5e9) 1; padding: 10px; }
.watermark-wrap { position: relative; padding: 16px 10px; overflow: hidden; }
.watermark-bg { position: absolute; top: -8px; left: 8px; font-size: 4.5em; font-weight: 900; opacity: 0.14; z-index: -1; pointer-events: none; }
.zebra tbody tr:nth-child(even) { background: rgba(128, 128, 128, 0.15); }
.multi-col { column-count: 2; column-gap: 16px; column-rule: 1px solid #64748b; }
.multi-col-3 { column-count: 3; column-gap: 12px; column-rule: 1px dotted #64748b; }
.frac { display: inline-flex; flex-direction: column; align-items: center; vertical-align: middle; font-size: 0.8em; }
.frac > span:first-child { border-bottom: 1px solid currentColor; padding: 0 3px; }
.inline-icon-16 { width: 16px; height: 16px; vertical-align: middle; }
.inline-icon-24 { width: 24px; height: 24px; vertical-align: middle; }
.bg-bundle { background-image: url("../Images/card.png"); background-size: cover; color: #fff; padding: 18px; border-radius: 6px; text-shadow: 0 1px 2px #000; }
.bg-data { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16'%3E%3Crect width='8' height='8' fill='%231e3a8a'/%3E%3Crect x='8' y='8' width='8' height='8' fill='%231e3a8a'/%3E%3C/svg%3E"); background-repeat: repeat; padding: 10px; border: 1px solid #38bdf8; }
"""

    head_all = (
        '<link rel="stylesheet" type="text/css" href="../Styles/base.css" />\n'
        '  <link rel="stylesheet" type="text/css" href="../Styles/panels.css" />\n'
        '  <link rel="stylesheet" type="text/css" href="../Styles/extra.css" />'
    )

    # Chapter 1: CSS Cascade, Specificity, Variables & At-Rules
    ch1 = xhtml_doc(
        "01 CSS Cascade & Effects",
        """<h1>Chapter 1: CSS Cascade, Variables &amp; At-Rules</h1>
<div class="test-block" id="CSS-01"><div class="tid">[CSS-01]</div><div class="exp">Expected: Imported teal badge renders with white text; inline style overrides class.</div>
  <p class="cascade-box"><span class="imported-badge">IMPORTED CSS</span> <span class="imp-target" style="color: #0284c7;">!important beats inline color</span> <span style="color: #15803d; font-weight: 700;">inline beats class</span></p>
</div>
<div class="test-block" id="CSS-02"><div class="tid">[CSS-02]</div><div class="exp">Expected: var() fallback, calc/min/max/clamp sizing, and font shorthand stay legible.</div>
  <p style="font: italic 600 clamp(14px, 1.05em, 24px)/1.45 Georgia, serif; padding: min(12px, 3vw); background: var(--undef-bg, rgba(56,189,248,0.12));">Font shorthand + var(--undef-bg, fallback) + calc(<span style="font-size: max(12px, calc(0.85em + 2px));">max/calc</span>).</p>
</div>
<div class="test-block" id="CSS-03"><div class="tid">[CSS-03]</div><div class="exp">Expected: 3/4/6/8-digit hex, rgb/rgba, hsl/hsla, named, currentColor, and color-mix render visibly.</div>
  <p><span style="color:#f50;">#f50</span> · <span style="color:#0a8d;">#0a8d</span> · <span style="color:#2563eb;">#2563eb</span> · <span style="color:#7c3aeddd;">#7c3aeddd</span> · <span style="color:rgb(22,163,74);">rgb</span> · <span style="color:rgba(234,88,12,0.9);">rgba</span> · <span style="color:hsl(200,90%,45%);">hsl</span> · <span style="color:hsla(330,85%,55%,0.9);">hsla</span> · <span style="color:teal;">teal</span> · <span style="border-bottom:2px solid currentColor;">currentColor</span> · <span class="mix-color">color-mix()</span></p>
</div>
<div class="test-block sel-a" id="CSS-04"><div class="tid">[CSS-04]</div><div class="exp">Expected: :is/:where/:not/:has selectors and ::before/::after badges &amp; frame corners appear.</div>
  <p class="badge">Selector test text</p>
  <div class="has-demo"><strong>:has(&gt; strong)</strong> matched container.</div>
  <div class="frame-corner">Frame corner pseudo-elements.</div>
</div>
<div class="test-block" id="CSS-05"><div class="tid">[CSS-05]</div><div class="exp">Expected: CSS filter works; SVG filter: url(#bf-svg-blur-test) regression probe stays visible (I-01).</div>
  <p class="fx-filter">CSS filter contrast/saturate sample.</p>
  <svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs><filter id="bf-svg-blur-test"><feGaussianBlur stdDeviation="0.5"/></filter></defs></svg>
  <p id="svg-filter-probe" style="filter: url(#bf-svg-blur-test); background: rgba(14,165,233,0.18); padding: 6px;">Inline SVG filter url(#bf-svg-blur-test) visibility probe.</p>
</div>
<div class="test-block" id="CSS-06"><div class="tid">[CSS-06]</div><div class="exp">Expected: mix-blend, backdrop-filter, clip-path, mask-image, transform, and opacity remain readable.</div>
  <p class="fx-blend">mix-blend-mode multiply</p>
  <p class="fx-backdrop">backdrop-filter blur dark panel</p>
  <p class="fx-clip">clip-path polygon panel</p>
  <p class="fx-mask">mask-image right-edge fade panel</p>
  <p class="fx-transform fx-opacity">transform rotate(-1deg) + opacity 0.78</p>
</div>
<div class="test-block bad-decl media-dark" id="CSS-07"><div class="tid">[CSS-07]</div><div class="exp">Expected: Comments in values, malformed declaration, @media, @supports, @page, and mixed units do not abort CSS.</div>
  <p>Units: <span style="font-size:15px;">15px</span> <span style="font-size:11pt;">11pt</span> <span style="font-size:1em;">1em</span> <span style="font-size:1rem;">1rem</span> <span style="font-size:100%;">100%</span> <span style="letter-spacing:0.05ch;">ch</span> <span style="padding-left:2mm;">2mm</span> <span style="padding-right:0.2cm;">0.2cm</span> <span style="max-width:90vw;">vw</span>.</p>
</div>""",
        head_extra=head_all + '\n  <style>.head-style { border: 1px solid #8b5cf6; padding: 3px 6px; }</style>',
    )

    # Chapter 2: System Panels, Status Cards, Boxes & Callouts
    ch2 = xhtml_doc(
        "02 System Panels & Boxes",
        """<h1>Chapter 2: System Panels, Status Cards &amp; Callouts</h1>
<div class="test-block" id="BOX-01"><div class="tid">[BOX-01]</div><div class="exp">Expected: Dark gradient status card keeps dark background, light text, HP/MP/EXP bars, and chibi mascot visible &amp; sized.</div>
  <div class="sys sys-dark">
    <span class="sys-ribbon">SSS</span>
    <div style="padding-right:105px;">
      <div style="font-weight:700; color:#7dd3fc;">[SYSTEM STATUS] Kim Hajin</div>
      <div>HP 780 / 1000<div class="bar-track"><div class="bar-hp"></div></div></div>
      <div>MP 540 / 1000<div class="bar-track"><div class="bar-mp"></div></div></div>
      <div>EXP 32%<div class="bar-track"><div class="bar-exp"></div></div></div>
      <div style="margin-top:6px;"><progress value="65" max="100" style="width:100%;">65%</progress></div>
    </div>
    <img class="sys-chibi" src="../Images/chibi.png" alt="Chibi mascot overlay" />
  </div>
</div>
<div class="test-block" id="BOX-02"><div class="tid">[BOX-02]</div><div class="exp">Expected: Radial, repeating-linear, and conic gradient dark panels keep distinct fills and borders.</div>
  <div class="sys sys-radial">Radial gradient card with double border.</div>
  <div class="sys sys-repeat">Repeating-linear striped card with dashed border.</div>
  <div class="sys sys-conic">Conic gradient card with groove border.</div>
</div>
<div class="test-block" id="BOX-03"><div class="tid">[BOX-03]</div><div class="exp">Expected: Light gradient panel keeps dark ink readable even inside Dark/OLED themes.</div>
  <div class="sys sys-light">Light parchment panel inside any reader theme (inset amber border).</div>
</div>
<div class="test-block" id="BOX-04"><div class="tid">[BOX-04]</div><div class="exp">Expected: Neon glow box preserves cyan border, outline, text-shadow, and translucent rgba card.</div>
  <div class="sys sys-neon">NEON ALERT: Dungeon gate opening in 00:04:19.</div>
  <div class="sys sys-rgba">Translucent rgba(30, 58, 138, 0.85) card panel.</div>
</div>
<div class="test-block" id="BOX-05"><div class="tid">[BOX-05]</div><div class="exp">Expected: Flex stat chips wrap cleanly with gap; 2-column CSS Grid aligns key-value stats.</div>
  <div class="sys sys-dark">
    <div class="sys-flex"><span class="sys-chip">STR 42</span><span class="sys-chip">AGI 57</span><span class="sys-chip">INT 63</span><span class="sys-chip">LCK 18</span><span class="sys-chip">PER 49</span></div>
    <div class="sys-grid" style="margin-top:8px;">
      <div>Class: Sharpshooter</div><div>Rank: #147</div>
      <div>Trait: Observer's Eye</div><div>SP: <span class="sys-neg">12</span></div>
    </div>
  </div>
</div>
<div class="test-block" id="BOX-06"><div class="tid">[BOX-06]</div><div class="exp">Expected: 3-level nested cards, 3-level nested blockquotes, callout, pull quote, fieldset, details, float, and overflow boxes render distinctly.</div>
  <div class="card-nested">Level 1<div class="card-nested">Level 2<div class="card-nested">Level 3 nested card.</div></div></div>
  <blockquote><p>Quote level 1</p><blockquote><p>Quote level 2</p><blockquote><p>Quote level 3</p></blockquote></blockquote></blockquote>
  <div class="callout"><strong>Admonition:</strong> Important note callout block.</div>
  <div class="pullquote">“A well-structured panel survives every theme.”</div>
  <fieldset><legend>Character Meta</legend><p>Fieldset and legend content.</p></fieldset>
  <details><summary>Spoiler: Click to reveal</summary><p>Hidden detail revealed inside details/summary.</p></details>
  <div><div class="float-box">Floated right sidebar box.</div><p>Body prose flows beside the floated sidebar without overlapping borders or breaking pagination columns prematurely.</p><div class="clearfix"></div></div>
  <div class="sticky-note">Sticky header probe inside flow.</div>
  <div class="ov-hidden">overflow:hidden box content line 1.<br/>Line 2.<br/>Line 3 clipped.</div>
  <div class="ov-scroll">overflow-x:auto long unbroken line: 0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ</div>
  <div class="fixed-probe">FIXED</div>
</div>""",
        head_extra=head_all,
    )

    # Chapter 3: Images, Icons, Overlays, SVG & Media
    ch3 = xhtml_doc(
        "03 Images, SVG & Media",
        f"""<h1>Chapter 3: Images, Icons, Overlays, SVG &amp; Media</h1>
<div class="test-block" id="IMG-01"><div class="tid">[IMG-01]</div><div class="exp">Expected: Opaque card PNG, alpha chibi PNG, monochrome sketch, transparent black/white ink, glow art, and color LN art load cleanly.</div>
  <figure><img src="../Images/card.png" alt="Opaque PNG card" width="240" height="120"/><figcaption>Opaque PNG card</figcaption></figure>
  <figure><img src="../Images/chibi.png" alt="Alpha transparent chibi" width="140" height="160"/><figcaption>Alpha PNG chibi</figcaption></figure>
  <figure><img id="img-mono-sketch" src="../Images/mono_sketch.png" alt="Monochrome white-bg sketch" width="240" height="120"/><figcaption>Monochrome white-bg sketch</figcaption></figure>
  <figure><img id="img-black-ink" src="../Images/black_ink.png" alt="Transparent black-ink diagram" width="220" height="100"/><figcaption>Transparent black-ink line art</figcaption></figure>
  <figure><img id="img-white-ink" src="../Images/white_ink.png" alt="Transparent white-ink diagram" width="220" height="100"/><figcaption>Transparent white-ink line art</figcaption></figure>
  <figure><img src="../Images/dark_glow.png" alt="Dark background glow orb" width="240" height="120"/><figcaption>Dark-bg glow art</figcaption></figure>
  <figure><img src="../Images/color_ln.png" alt="Color LN illustration" width="240" height="140"/><figcaption>Color illustration with white border</figcaption></figure>
</div>
<div class="test-block" id="IMG-02"><div class="tid">[IMG-02]</div><div class="exp">Expected: Standard/panoramic/webtoon/portrait JPEGs, static/animated WebP, and animated GIF all decode (naturalWidth &gt; 0).</div>
  <p><img src="../Images/std.jpg" alt="Standard JPEG" width="200"/> <img src="../Images/pano.jpg" alt="Panoramic JPEG" width="320"/> <img src="../Images/webtoon.jpg" alt="Webtoon strip JPEG" style="max-height:220px;"/> <img src="../Images/portrait.jpg" alt="Portrait JPEG" style="max-height:180px;"/></p>
  <p><img src="../Images/static.webp" alt="Static WebP" width="160"/> <img src="../Images/anim.webp" alt="Animated WebP" width="100"/> <img src="../Images/anim.gif" alt="Animated GIF" width="100"/></p>
</div>
<div class="test-block" id="IMG-03"><div class="tid">[IMG-03]</div><div class="exp">Expected: URL-encoded Unicode/space/paren PNG, uppercase .PNG, data: PNG, data: SVG load; missing image degrades gracefully.</div>
  <p><img src="{special_img_href}" alt="Unicode encoded icon" class="inline-icon-24"/> <img src="../Images/{upper_img_name}" alt="Uppercase PNG" width="60"/> <img src="data:image/png;base64,{inline_png_b64}" alt="Data URI PNG" class="inline-icon-24"/> <img src="{inline_svg_uri}" alt="Data URI SVG" class="inline-icon-24"/> <img id="broken-img" data-expect-broken="true" src="../Images/does_not_exist.png" alt="Missing image fallback"/></p>
</div>
<div class="test-block" id="IMG-04"><div class="tid">[IMG-04]</div><div class="exp">Expected: Inline 16px and 24px icons stay inline-sized (not blown up to full width); 800x12 divider fits width.</div>
  <p id="inline-icon-p">Inline icons stay compact: <img id="icon-16" src="../Images/icon16.png" alt="16px icon" class="inline-icon-16"/> and <img id="icon-24" src="../Images/icon24.png" alt="24px icon" class="inline-icon-24"/> inside prose text.</p>
  <p><img src="../Images/divider.png" alt="Thin divider strip" style="width:100%; height:auto;"/></p>
</div>
<div class="test-block" id="IMG-05"><div class="tid">[IMG-05]</div><div class="exp">Expected: object-fit cover/contain, aspect-ratio, and 3000x4000 high-res PNG render bounded without overflow.</div>
  <div style="display:flex; gap:8px; align-items:center;">
    <img src="../Images/card.png" alt="object-fit cover" style="width:90px; height:90px; object-fit:cover; border:1px solid #64748b;"/>
    <img src="../Images/card.png" alt="aspect-ratio box" style="width:120px; aspect-ratio:16/9; object-fit:contain; border:1px solid #64748b;"/>
  </div>
  <figure><img src="../Images/highres_3000x4000.png" alt="3000x4000 high-res PNG" style="max-height:180px;"/><figcaption>3000×4000 PNG decode check</figcaption></figure>
</div>
<div class="test-block" id="IMG-06"><div class="tid">[IMG-06]</div><div class="exp">Expected: Inline currentColor SVG adapts to theme; hardcoded #000 SVG remains visible; external SVG &lt;img&gt; &amp; &lt;picture&gt; &amp; CSS background-image render.</div>
  <div><svg id="svg-current" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 40" width="180" height="40"><path d="M8 20 L68 20 M112 20 L172 20" stroke="currentColor" stroke-width="2"/><polygon points="90,6 104,20 90,34 76,20" fill="none" stroke="currentColor" stroke-width="2"/></svg></div>
  <div><svg id="svg-hardblack" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 44"><rect x="6" y="6" width="168" height="32" rx="4" fill="none" stroke="#000000" stroke-width="2"/><text x="90" y="27" text-anchor="middle" font-size="14" fill="#000000">HARDCODED BLACK</text></svg></div>
  <figure><img src="../Images/card.svg" alt="External SVG card" width="220" height="72"/><figcaption>External &lt;img src="card.svg"&gt;</figcaption></figure>
  <picture><source srcset="../Images/static.webp" type="image/webp"/><img src="../Images/card.png" alt="Picture fallback" width="180"/></picture>
  <div class="bg-bundle" style="margin-top:8px;">CSS background-image (bundled)</div>
  <div class="bg-data" style="margin-top:8px;">CSS background-image (data URI repeat)</div>
</div>
<div class="test-block" id="IMG-07"><div class="tid">[IMG-07]</div><div class="exp">Expected: &lt;audio&gt;, &lt;video&gt;, and &lt;object&gt; fallback cause zero CSP/console errors.</div>
  <audio controls="controls" preload="metadata" src="../Media/tone.wav">Audio fallback text</audio>
  <video controls="controls" preload="metadata" width="160" height="90" src="../Media/clip.mp4">Video fallback text</video>
  <object data="../Images/card.svg" type="image/svg+xml" width="120" height="40">Object fallback text</object>
</div>""",
        head_extra=head_all,
    )

    # Chapter 4: TOC, Links & Footnotes
    ch4 = xhtml_doc(
        "04 Links & Footnotes",
        """<h1>Chapter 4: In-Chapter TOC, Links &amp; Footnotes</h1>
<div class="test-block" id="TOC-01"><div class="tid">[TOC-01]</div><div class="exp">Expected: In-chapter links, cross-chapter #id jumps, broken #missing, external https://, and mailto: render cleanly.</div>
  <ul id="in-chapter-toc">
    <li><a href="#deep-target">Jump to local #deep-target</a></li>
    <li><a href="02_boxes_panels.xhtml#BOX-01">Cross-chapter jump to BOX-01</a></li>
    <li><a href="#missing-anchor">Broken #missing-anchor</a></li>
    <li><a href="https://example.org/bookflow-test">External https:// link</a></li>
    <li><a href="mailto:test@example.org">mailto: link</a></li>
  </ul>
</div>
<div class="test-block" id="FN-01"><div class="tid">[FN-01]</div><div class="exp">Expected: Real footnote refs trigger popups; x², m³, H₂O, 1st, [Note], and plain superscripts do NOT.</div>
  <p>Semantic noteref<a id="fnref-sem" epub:type="noteref" role="doc-noteref" href="#fn-sem">1</a> and plain bracketed sup<sup><a id="fnref-num" href="#fn-num">[2]</a></sup> and circled numeral <a id="fnref-circ" href="#fn-circ">①</a>.</p>
  <p id="fn-traps">False-positive traps: x<sup>2</sup>, m<sup>3</sup>, H<sub>2</sub>O, 1<sup>st</sup>, [Note], and <sup>plain note</sup>.</p>
</div>
<div class="test-block" id="deep-target"><div class="tid">[TOC-02]</div><div class="exp">Expected: Local deep-link target &amp; back-to-TOC link.</div>
  <p>Arrived at deep target. <a href="#in-chapter-toc">Back to chapter TOC</a></p>
</div>
<aside id="fn-sem" epub:type="footnote"><p><strong>Note 1:</strong> Multi-paragraph semantic note with <code>inline code</code>.</p><p>Second paragraph of note 1. <a href="#fnref-sem" epub:type="backlink">↩</a></p></aside>
<div id="fn-num" class="footnote"><p>[2] Plain bracketed note with inline icon <img src="../Images/icon16.png" alt="note icon" class="inline-icon-16"/>. <a href="#fnref-num">↑</a></p></div>
<div id="fn-circ" class="footnote"><p>① Circled numeral note body. <a href="#fnref-circ">☜</a></p></div>""",
        head_extra=head_all,
    )

    # Chapter 5: Paragraphs, Flow, Lists & Pagination
    ch5 = xhtml_doc(
        "05 Paragraphs & Pagination",
        """<h1>Chapter 5: Paragraphs, Flow, Lists &amp; Pagination</h1>
<div class="test-block" id="PAR-01"><div class="tid">[PAR-01]</div><div class="exp">Expected: Classic indented novel paragraphs vs modern spaced paragraphs; drop caps preserve quotes/CJK.</div>
  <p style="text-indent:1.5em; margin:0;">First classic paragraph with first-line indent and zero bottom margin to verify prose rhythm.</p>
  <p style="text-indent:1.5em; margin:0;">Second classic paragraph directly following the first one without blank spacing.</p>
  <p class="drop-css">Opening drop-cap paragraph rendered with CSS ::first-letter floating cleanly beside body text.</p>
  <p><span class="dropcap">T</span>he span drop-cap pattern should keep crisp alignment with the opening line.</p>
  <p class="drop-css">“Quoted opening paragraph must not mangle its quote mark.”</p>
  <p class="drop-css">短句。</p>
  <p class="drop-css">朝焼けの空に鐘が響いた。</p>
</div>
<div class="test-block" id="PAR-02"><div class="tid">[PAR-02]</div><div class="exp">Expected: Scene breaks, &lt;hr&gt; ornaments, empty paragraphs, alignment modes, and long unbroken URLs behave cleanly.</div>
  <p style="text-align:center;">* * *</p>
  <p style="text-align:center;">— ◆ —</p>
  <hr class="orn-grad"/>
  <hr class="orn-glyph"/>
  <p>&#160;</p>
  <p><br/></p>
  <p style="text-align:justify; hyphens:auto; text-align-last:center;">Justified hyphenated prose with extraordinarily long compound words like internationalization and antidisestablishmentarianism centered on the final line.</p>
  <p style="text-align:right;">Right-aligned attribution line.</p>
  <p style="overflow-wrap:anywhere;">Long URL: https://example.org/very/long/segment/0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ</p>
</div>
<div class="test-block" id="PAR-03"><div class="tid">[PAR-03]</div><div class="exp">Expected: Whitespace modes, soft hyphens, ZWSP, and deeply nested lists/dl preserve structure.</div>
  <p style="white-space:pre-wrap;">pre-wrap    preserved   spaces
and newline.</p>
  <p style="white-space:pre-line;">pre-line    collapsed
newline kept.</p>
  <p>Soft&#173;hyphenated&#173;word · ZWSP&#8203;break · non&#8209;breaking&#8209;hyphen.</p>
  <ul><li>UL 1<ul><li>UL 2<ol type="a"><li>OL a</li><li>OL b</li></ol></li></ul></li></ul>
  <ol type="I" start="4" reversed="reversed"><li>IV item</li><li>III item</li></ol>
  <dl><dt>Strength</dt><dd>Determines physical attack power.</dd><dt>Agility</dt><dd>Determines speed and evasion.</dd></dl>
</div>
<div class="test-block" id="PAG-01"><div class="tid">[PAG-01]</div><div class="exp">Expected: Tall break-inside:avoid box (&gt;1 viewport) must NOT vanish or hang pagination; multi-column prose stays bounded.</div>
  <div id="tall-avoid-box" style="break-inside:avoid; border:2px solid #0284c7; padding:10px; background:rgba(2,132,199,0.08);">""" + "".join(
            f"<p>Tall break-inside:avoid line {i}: verifying pagination never drops or loops infinitely on oversized unbreakable cards.</p>"
            for i in range(1, 24)
        ) + """</div>
  <div class="multi-col"><p>Two-column CSS layout specimen with a vertical column rule. Adding enough balanced words so both columns populate cleanly inside the reader container.</p><p>Second paragraph continuing the multi-column flow without clipping across viewport boundaries.</p></div>
</div>""",
        head_extra=head_all,
    )

    # Chapter 6: Typography, Fonts, Scripts, Math & Code
    ch6 = xhtml_doc(
        "06 Typography, Scripts & Code",
        """<h1>Chapter 6: Typography, Fonts, Scripts, Math &amp; Code</h1>
<div class="test-block" id="TYP-01"><div class="tid">[TYP-01]</div><div class="exp">Expected: Headings h1–h6, small-caps, weights 300–900, nested em revert, and wavy/double/dotted/dashed underlines render distinctly.</div>
  <h2>Heading 2</h2><h3>Heading 3</h3><h4>Heading 4</h4><h5>Heading 5</h5><h6>Heading 6</h6>
  <p style="font-variant:small-caps;">Small Caps Sample Text</p>
  <p>Weights: <span style="font-weight:300;">300</span> <span style="font-weight:400;">400</span> <span style="font-weight:600;">600</span> <span style="font-weight:700;">700</span> <span style="font-weight:900;">900</span></p>
  <p>Nested <em>italic <em>back-to-normal</em> italic</em> · <strong><u><del>combo</del></u></strong></p>
  <p><span style="text-decoration:underline wavy #ef4444; text-underline-offset:3px;">wavy</span> · <span style="text-decoration:underline double #3b82f6;">double</span> · <span style="text-decoration:underline dotted #10b981;">dotted</span> · <span style="text-decoration:underline dashed #f59e0b;">dashed</span></p>
</div>
<div class="test-block" id="TYP-02"><div class="tid">[TYP-02]</div><div class="exp">Expected: Embedded AuditCustomFont renders regular/bold; missing font falls back cleanly; nested em scaling stays sane.</div>
  <p style="font-family:'AuditCustomFont', sans-serif;">Embedded font regular and <strong>bold</strong> specimen.</p>
  <p style="font-family:'AuditMissingFont', Georgia, serif;">Missing font fallback specimen.</p>
  <div style="font-size:1.15em;"><p style="font-size:0.9em;">Nested em <span style="font-size:1.25em;">1.15×0.9×1.25</span> check, <span style="font-size:larger;">larger</span>, <span style="font-size:smaller;">smaller</span>.</p></div>
</div>
<div class="test-block" id="CODE-01"><div class="tid">[CODE-01]</div><div class="exp">Expected: Long pre/code line scrolls horizontally inside its own box without widening the document or hyphenating.</div>
  <pre id="wide-pre"><code>const longConfigurationSignature = { endpoint: "offline://local", pipeline: "bookflow-reader-runtime-js", verificationToken: "ABCDEFGHIJKLMNOPQRSTUVWXYZ-0123456789-ABCDEFGHIJKLMN" };
function greet(name) { return "Hello, " + name + "!"; }</code></pre>
  <p>Inline: <code>x = 1</code>, <kbd>Ctrl+F</kbd>, <samp>OK</samp>, <var>n</var>.</p>
</div>
<div class="test-block" id="TYP-03"><div class="tid">[TYP-03]</div><div class="exp">Expected: RTL Arabic/Hebrew with bidi, CJK ruby, Devanagari, ligatures, emoji ZWJ, nested quotes, and inline MathML render intact.</div>
  <p dir="rtl" lang="ar">مرحبا بالعالم <bdi dir="ltr">BookFlow 2.23</bdi> · שלום עולם <bdo dir="ltr">123</bdo></p>
  <p lang="ja">日本語の<ruby>漢字<rt>かんじ</rt></ruby>と<ruby>魔法<rt>まほう</rt></ruby>のテスト。</p>
  <p lang="hi">नमस्ते दुनिया — देवनागरी संयुक्त अक्षर: क्ष त्र ज्ञ</p>
  <p>Ligatures: fi fl ffi ffl · Emoji ZWJ: 👩‍💻 👨‍👩‍👧‍👦 🏳️‍🌈 · Nested <q>outer <q>inner</q></q></p>
  <p><mark>highlighted</mark> · <ins>inserted</ins> · <del>deleted</del> · <abbr title="Electronic Publication">EPUB</abbr></p>
  <p>MathML: <math xmlns="http://www.w3.org/1998/Math/MathML"><mfrac><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mn>2</mn></mfrac><mo>=</mo><msqrt><mi>x</mi></msqrt></math> · CSS fraction: <span class="frac"><span>3</span><span>4</span></span></p>
</div>""",
        head_extra=head_all,
    )

    # Chapter 7: Censored, Redacted, Masked, Glitch & Spoiler Text
    ch7 = xhtml_doc(
        "07 Censored & Spoiler Text",
        """<h1>Chapter 7: Censored, Redacted, Glitch &amp; Spoiler Text</h1>
<div class="test-block" id="CEN-01"><div class="tid">[CEN-01]</div><div class="exp">Expected: Block-character redactions render solid without missing glyphs.</div>
  <p>Classified target: ████████ (level ▓▓▓▓, sector ■■■■).</p>
</div>
<div class="test-block" id="CEN-02"><div class="tid">[CEN-02]</div><div class="exp">Expected: Same-color spoilers stay hidden with Publisher Styles ON; readable text never vanishes.</div>
  <p>Black spoiler: <span class="spoiler-black" data-expect-hidden="true">SECRET ALPHA</span> and transparent: <span class="spoiler-trans" data-expect-hidden="true">SECRET BETA</span>.</p>
</div>
<div class="test-block" id="CEN-03"><div class="tid">[CEN-03]</div><div class="exp">Expected: Blurred spoiler, ::after blackout bar, SVG blackout, and details reveal stay visually distinct.</div>
  <p>Blur: <span class="spoiler-blur" data-expect-hidden="true">BLURRED</span> · Bar: <span class="spoiler-bar" data-expect-hidden="true">BARRED</span></p>
  <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 28" width="180" height="28"><text x="4" y="20" font-size="14" fill="currentColor">Agent Name:</text><rect x="88" y="6" width="84" height="18" fill="#111827"/></svg>
  <details><summary>Tap spoiler</summary><p>Revealed text inside details element.</p></details>
</div>
<div class="test-block" id="CEN-04"><div class="tid">[CEN-04]</div><div class="exp">Expected: Zalgo diacritics, hollow/ghost text, glitch RGB-split, wavy red strike, and partial masks remain legible.</div>
  <p>Zalgo: H&#x0336;&#x0308;&#x0321;e&#x0334;&#x030A;&#x0329;l&#x0335;&#x030C;l&#x0338;&#x0311;o&#x0337;&#x030F;</p>
  <p><span class="ghost-stroke">HOLLOW</span> · <span class="ghost-shadow">GHOST</span> · <span class="glitch">GLITCH</span></p>
  <p><del style="text-decoration-style:wavy; text-decoration-color:#ef4444;">REDACTED</del> · <s>struck</s> · f*** · [EXPUNGED]</p>
</div>""",
        head_extra=head_all,
    )

    # Chapter 8: Ornaments, Tables & Interactive DOM Stress
    long_para_words = " ".join(
        f"word{i}" + (" Aetherial" if i % 150 == 0 else "")
        for i in range(1, 2550)
    )
    many_spans = "".join(
        f'<span style="color:{"#0284c7" if i % 2 == 0 else "#16a34a"};">s{i}</span> '
        for i in range(1, 520)
    )
    ch8 = xhtml_doc(
        "08 Ornaments, Tables & Stress",
        f"""<h1>Chapter 8: Ornaments, Tables &amp; Stress</h1>
<div class="test-block" id="ORN-01"><div class="tid">[ORN-01]</div><div class="exp">Expected: Fleurons, currentColor SVG flourish, PNG divider, gradient hr, border-image frame, and watermark render cleanly.</div>
  <p style="text-align:center; letter-spacing:0.4em;">❦ ❧ ⁂ ❖ ✦</p>
  <div><img src="../Images/flourish.svg" alt="SVG flourish" width="180" height="40"/></div>
  <div><img src="../Images/divider.png" alt="PNG divider" style="width:100%; height:auto;"/></div>
  <div class="orn-frame">border-image gradient frame box.</div>
  <div class="watermark-wrap"><div class="watermark-bg">08</div><p>Foreground heading/prose over faint watermark number.</p></div>
</div>
<div class="test-block" id="TBL-01"><div class="tid">[TBL-01]</div><div class="exp">Expected: Narrow table fits; 12-column wide table scrolls inside .bf-table-scroll without widening page.</div>
  <table class="zebra" style="width:100%; border-collapse:collapse; border:1px solid #64748b;">
    <caption>Compact Stats</caption>
    <thead><tr><th>Stat</th><th>Value</th></tr></thead>
    <tbody><tr><td>STR</td><td>42</td></tr><tr><td>INT</td><td>63</td></tr></tbody>
  </table>
  <table id="wide-table" class="zebra" style="border-collapse:collapse; margin-top:10px; border:1px solid #64748b;">
    <thead><tr>""" + "".join(f"<th style='padding:4px 10px; border:1px solid #64748b;'>Col{c}</th>" for c in range(1, 13)) + """</tr></thead>
    <tbody><tr>""" + "".join(f"<td style='padding:4px 10px; border:1px solid #64748b;'>Val{c}_Long</td>" for c in range(1, 13)) + f"""</tr>
    <tr><td colspan="3" style="padding:4px 8px; border:1px solid #64748b;">colspan=3</td><td rowspan="1" colspan="9" style="padding:4px 8px; border:1px solid #64748b;">remaining columns</td></tr></tbody>
    <tfoot><tr><td colspan="12" style="padding:4px 8px;">Table footer row</td></tr></tfoot>
  </table>
</div>
<div class="test-block" id="STR-01"><div class="tid">[STR-01]</div><div class="exp">Expected: Multi-span highlight/edit target crossing em, strong, a, code, ruby, and footnote stays intact.</div>
  <p id="multi-span-target">Alpha <em>bravo</em> <strong>charlie</strong> <a href="#fn-stress">delta</a> <code>echo</code> <ruby>漢<rt>かん</rt></ruby> foxtrot.<a epub:type="noteref" href="#fn-stress">1</a></p>
  <p id="stress-spans" style="font-size:12px; line-height:1.3;">{many_spans}</p>
  <p id="stress-long">{long_para_words}</p>
</div>
<aside id="fn-stress" epub:type="footnote"><p>1. Stress chapter footnote. <a href="#multi-span-target">↩</a></p></aside>""",
        head_extra=head_all,
    )

    ch9 = xhtml_doc(
        "09 Appendix (linear=no)",
        """<h1>Appendix: linear="no" Spine Item</h1>
<div class="test-block" id="TOC-04"><div class="tid">[TOC-04]</div><div class="exp">Expected: Accessible via nav/spine even when marked linear="no".</div>
  <p>This appendix verifies non-linear spine items remain parseable and readable.</p>
</div>""",
        head_extra=head_all,
    )

    nav_xhtml = xhtml_doc(
        "Table of Contents",
        """<nav epub:type="toc" id="toc">
  <h1>Contents</h1>
  <ol>
    <li><a href="Text/01_css_cascade.xhtml">1. CSS Cascade &amp; Variables (Long Wrapping Title for Truncation Check)</a>
      <ol>
        <li><a href="Text/01_css_cascade.xhtml#CSS-01">1.1 Stylesheet Cascade</a>
          <ol>
            <li><a href="Text/01_css_cascade.xhtml#CSS-04">1.1.1 Selectors</a>
              <ol><li><a href="Text/01_css_cascade.xhtml#CSS-05">1.1.1.1 Filter Probe (I-01)</a></li></ol>
            </li>
          </ol>
        </li>
      </ol>
    </li>
    <li><a href="Text/02_boxes_panels.xhtml">2. System Panels &amp; Status Cards</a></li>
    <li><a href="Text/03_images_media.xhtml">3. Images, SVG &amp; Media</a></li>
    <li><a href="Text/04_toc_links_fn.xhtml">4. Links &amp; Footnotes (日本語 · ★ · &amp;)</a></li>
    <li><a href="Text/05_paragraphs_flow.xhtml">5. Paragraphs, Lists &amp; Pagination</a></li>
    <li><a href="Text/06_typography_scripts.xhtml">6. Typography, Scripts &amp; Code</a></li>
    <li><a href="Text/07_censored_spoilers.xhtml">7. Censored &amp; Spoiler Text</a></li>
    <li><a href="Text/08_ornaments_tables_stress.xhtml">8. Ornaments, Tables &amp; Stress</a></li>
    <li><a href="Text/09_linear_no_appendix.xhtml">9. Appendix (linear="no")</a></li>
  </ol>
</nav>
<nav epub:type="landmarks" hidden="hidden">
  <ol>
    <li><a epub:type="toc" href="nav.xhtml">Contents</a></li>
    <li><a epub:type="bodymatter" href="Text/01_css_cascade.xhtml">Start</a></li>
  </ol>
</nav>
<nav epub:type="page-list" hidden="hidden">
  <ol>
    <li><a href="Text/01_css_cascade.xhtml#CSS-01">1</a></li>
    <li><a href="Text/02_boxes_panels.xhtml#BOX-01">2</a></li>
    <li><a href="Text/03_images_media.xhtml#IMG-01">3</a></li>
  </ol>
</nav>""",
    )

    toc_ncx = """<?xml version="1.0" encoding="utf-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
  <head><meta name="dtb:uid" content="urn:uuid:bookflow-torture-epub3"/></head>
  <docTitle><text>BookFlow Render Torture (EPUB 3)</text></docTitle>
  <navMap>
    <navPoint id="n1" playOrder="1"><navLabel><text>1. CSS Cascade</text></navLabel><content src="Text/01_css_cascade.xhtml"/></navPoint>
    <navPoint id="n2" playOrder="2"><navLabel><text>2. System Panels</text></navLabel><content src="Text/02_boxes_panels.xhtml"/></navPoint>
    <navPoint id="n3" playOrder="3"><navLabel><text>3. Images &amp; Media</text></navLabel><content src="Text/03_images_media.xhtml"/></navPoint>
    <navPoint id="n4" playOrder="4"><navLabel><text>4. Links &amp; Footnotes</text></navLabel><content src="Text/04_toc_links_fn.xhtml"/></navPoint>
    <navPoint id="n5" playOrder="5"><navLabel><text>5. Paragraphs &amp; Flow</text></navLabel><content src="Text/05_paragraphs_flow.xhtml"/></navPoint>
    <navPoint id="n6" playOrder="6"><navLabel><text>6. Typography &amp; Code</text></navLabel><content src="Text/06_typography_scripts.xhtml"/></navPoint>
    <navPoint id="n7" playOrder="7"><navLabel><text>7. Censored &amp; Spoilers</text></navLabel><content src="Text/07_censored_spoilers.xhtml"/></navPoint>
    <navPoint id="n8" playOrder="8"><navLabel><text>8. Ornaments, Tables &amp; Stress</text></navLabel><content src="Text/08_ornaments_tables_stress.xhtml"/></navPoint>
  </navMap>
</ncx>"""

    extra_manifest_items = []
    if has_font:
        extra_manifest_items.append('<item id="font-reg" href="Fonts/audit-regular.woff2" media-type="font/woff2"/>')
        extra_manifest_items.append('<item id="font-bold" href="Fonts/audit-bold.woff2" media-type="font/woff2"/>')
    for k, mtype in [
        ("std.jpg", "image/jpeg"), ("pano.jpg", "image/jpeg"),
        ("webtoon.jpg", "image/jpeg"), ("portrait.jpg", "image/jpeg"),
        ("static.webp", "image/webp"), ("anim.webp", "image/webp"),
        ("anim.gif", "image/gif"), ("clip.mp4", "video/mp4"),
    ]:
        if k in media:
            folder = "Media" if k.endswith(".mp4") else "Images"
            extra_manifest_items.append(f'<item id="m-{k.replace(".", "-")}" href="{folder}/{k}" media-type="{mtype}"/>')

    opf = f"""<?xml version="1.0" encoding="utf-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">urn:uuid:bookflow-torture-epub3</dc:identifier>
    <dc:title>BookFlow Render Torture (EPUB 3)</dc:title>
    <dc:creator>BookFlow Audit Suite</dc:creator>
    <dc:language>en</dc:language>
    <meta property="dcterms:modified">2026-12-31T00:00:00Z</meta>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
    <item id="css-base" href="Styles/base.css" media-type="text/css"/>
    <item id="css-imp" href="Styles/imported.css" media-type="text/css"/>
    <item id="css-pan" href="Styles/panels.css" media-type="text/css"/>
    <item id="css-ext" href="Styles/extra.css" media-type="text/css"/>
    <item id="c1" href="Text/01_css_cascade.xhtml" media-type="application/xhtml+xml"/>
    <item id="c2" href="Text/02_boxes_panels.xhtml" media-type="application/xhtml+xml"/>
    <item id="c3" href="Text/03_images_media.xhtml" media-type="application/xhtml+xml" properties="svg"/>
    <item id="c4" href="Text/04_toc_links_fn.xhtml" media-type="application/xhtml+xml"/>
    <item id="c5" href="Text/05_paragraphs_flow.xhtml" media-type="application/xhtml+xml"/>
    <item id="c6" href="Text/06_typography_scripts.xhtml" media-type="application/xhtml+xml" properties="mathml"/>
    <item id="c7" href="Text/07_censored_spoilers.xhtml" media-type="application/xhtml+xml" properties="svg"/>
    <item id="c8" href="Text/08_ornaments_tables_stress.xhtml" media-type="application/xhtml+xml"/>
    <item id="c9" href="Text/09_linear_no_appendix.xhtml" media-type="application/xhtml+xml"/>
    <item id="img-card" href="Images/card.png" media-type="image/png"/>
    <item id="img-chibi" href="Images/chibi.png" media-type="image/png"/>
    <item id="img-mono" href="Images/mono_sketch.png" media-type="image/png"/>
    <item id="img-bk" href="Images/black_ink.png" media-type="image/png"/>
    <item id="img-wh" href="Images/white_ink.png" media-type="image/png"/>
    <item id="img-glow" href="Images/dark_glow.png" media-type="image/png"/>
    <item id="img-ln" href="Images/color_ln.png" media-type="image/png"/>
    <item id="img-div" href="Images/divider.png" media-type="image/png"/>
    <item id="img-i16" href="Images/icon16.png" media-type="image/png"/>
    <item id="img-i24" href="Images/icon24.png" media-type="image/png"/>
    <item id="img-hr" href="Images/highres_3000x4000.png" media-type="image/png"/>
    <item id="img-sp" href="Images/{special_img_name}" media-type="image/png"/>
    <item id="img-up" href="Images/{upper_img_name}" media-type="image/png"/>
    <item id="svg-fl" href="Images/flourish.svg" media-type="image/svg+xml"/>
    <item id="svg-bk" href="Images/hardblack.svg" media-type="image/svg+xml"/>
    <item id="svg-cd" href="Images/card.svg" media-type="image/svg+xml"/>
    <item id="aud-tone" href="Media/tone.wav" media-type="audio/wav"/>
    {"".join(extra_manifest_items)}
  </manifest>
  <spine toc="ncx">
    <itemref idref="c1"/>
    <itemref idref="c2"/>
    <itemref idref="c3"/>
    <itemref idref="c4"/>
    <itemref idref="c5"/>
    <itemref idref="c6"/>
    <itemref idref="c7"/>
    <itemref idref="c8"/>
    <itemref idref="c9" linear="no"/>
  </spine>
</package>"""

    container_xml = """<?xml version="1.0" encoding="utf-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/xhtml+xml"/></rootfiles>
</container>"""
    # Fix media-type properly to OPF package XML
    container_xml = container_xml.replace("application/xhtml+xml", "application/oebps-package+xml")

    xml_checks = {
        "container.xml": container_xml,
        "OEBPS/content.opf": opf,
        "OEBPS/nav.xhtml": nav_xhtml,
        "OEBPS/toc.ncx": toc_ncx,
        "OEBPS/Text/01_css_cascade.xhtml": ch1,
        "OEBPS/Text/02_boxes_panels.xhtml": ch2,
        "OEBPS/Text/03_images_media.xhtml": ch3,
        "OEBPS/Text/04_toc_links_fn.xhtml": ch4,
        "OEBPS/Text/05_paragraphs_flow.xhtml": ch5,
        "OEBPS/Text/06_typography_scripts.xhtml": ch6,
        "OEBPS/Text/07_censored_spoilers.xhtml": ch7,
        "OEBPS/Text/08_ornaments_tables_stress.xhtml": ch8,
        "OEBPS/Text/09_linear_no_appendix.xhtml": ch9,
    }
    for name, txt in xml_checks.items():
        validate_xml(name, txt)

    entries: dict[str, bytes] = {
        "META-INF/container.xml": container_xml.encode("utf-8"),
        "OEBPS/content.opf": opf.encode("utf-8"),
        "OEBPS/nav.xhtml": nav_xhtml.encode("utf-8"),
        "OEBPS/toc.ncx": toc_ncx.encode("utf-8"),
        "OEBPS/Styles/base.css": css_base.encode("utf-8"),
        "OEBPS/Styles/imported.css": css_imported.encode("utf-8"),
        "OEBPS/Styles/panels.css": css_panels.encode("utf-8"),
        "OEBPS/Styles/extra.css": css_extra.encode("utf-8"),
        "OEBPS/Images/card.png": make_opaque_card_png(),
        "OEBPS/Images/chibi.png": make_alpha_chibi_png(),
        "OEBPS/Images/mono_sketch.png": make_mono_white_sketch_png(),
        "OEBPS/Images/black_ink.png": make_transparent_ink_png(rgb=(15, 15, 18)),
        "OEBPS/Images/white_ink.png": make_transparent_ink_png(rgb=(245, 245, 248)),
        "OEBPS/Images/dark_glow.png": make_dark_glow_png(),
        "OEBPS/Images/color_ln.png": make_color_ln_png(),
        "OEBPS/Images/divider.png": make_divider_png(),
        "OEBPS/Images/icon16.png": make_icon_png(16, (14, 165, 233)),
        "OEBPS/Images/icon24.png": make_icon_png(24, (245, 158, 11)),
        "OEBPS/Images/highres_3000x4000.png": make_highres_png(),
        f"OEBPS/Images/{special_img_name}": make_icon_png(24, (139, 92, 246)),
        f"OEBPS/Images/{upper_img_name}": make_icon_png(60, (16, 185, 129)),
        "OEBPS/Images/flourish.svg": make_svg_current_color(),
        "OEBPS/Images/hardblack.svg": make_svg_hardcoded_black(),
        "OEBPS/Images/card.svg": make_svg_card_img(),
        "OEBPS/Media/tone.wav": make_wav_tone(),
    }
    for name, txt in xml_checks.items():
        if name.startswith("OEBPS/Text/"):
            entries[name] = txt.encode("utf-8")
    for k, data in media.items():
        folder = "Media" if k.endswith(".mp4") else "Images"
        entries[f"OEBPS/{folder}/{k}"] = data
    if has_font:
        entries["OEBPS/Fonts/audit-regular.woff2"] = font_file.read_bytes()
        entries["OEBPS/Fonts/audit-bold.woff2"] = font_bold_file.read_bytes()

    out_path = OUT_DIR / "bookflow_render_torture_epub3.epub"
    write_epub(out_path, entries)
    return out_path


# ---------------------------------------------------------------------------
# EPUB 2 Quirks Companion Builder
# ---------------------------------------------------------------------------

def build_epub2_quirks() -> Path:
    quirks_css = """/* Malformed / commented legacy stylesheet */
body { font-family: "Times New Roman", serif; /* unclosed note */ }
.broken { color: #ff00; font-size: ; margin: 4px; }
p { color: #111; }
.legacy-panel { background: #1e293b; color: #f8fafc; padding: 10px; border: 1px solid #64748b; }
"""
    ch1 = """<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
  <meta http-equiv="Content-Type" content="text/html; charset=utf-8"/>
  <title>1</title>
  <link rel="stylesheet" type="text/css" href="quirks.css"/>
  <!-- <script>alert(1)</script> -->
</head>
<body>
  <!-- comment containing </body> should not break script injection -->
  <h1 align="center">Quirks Fixture: Messy EPUB 2</h1>
  <div><div><div><div><div><div><div><div>
    <p>[QRK-01] 8-level nested div wrapper with pseudo-paragraphs below.</p>
    <p>First line of pseudo-paragraph.&#160;&#160;Still same paragraph.<br/><br/>Second visual paragraph separated only by br tags.</p>
  </div></div></div></div></div></div></div></div>
  <center><font color="#d97706" size="4">Legacy font and center tags [QRK-02]</font></center>
  <table width="100%" bgcolor="#1a2433" cellpadding="6"><tr><td><font color="#f8fafc">Legacy bgcolor table cell [QRK-03]</font></td></tr></table>
  <p id="dup">First duplicate anchor id.</p>
  <p id="dup">Second duplicate anchor id.</p>
  <p><a href="#no-such-anchor">Link to missing anchor</a></p>
  <div class="legal-notice">
    <p><small>[QRK-04] Copyright 2026 BookFlow Audit Suite. First small legal paragraph preserved (R-24).</small></p>
    <p><small>Second small legal paragraph with enough text to test the 4-paragraph threshold.</small></p>
    <p><small>Third small legal paragraph must stay small rather than unwrapping into body prose.</small></p>
  </div>
  <div class="legacy-panel"><p>[QRK-05] Legacy dark panel inside EPUB 2 chapter.</p></div>
  <p><sup>[QRK-06] This is an intentionally long superscript paragraph exceeding eighty characters so the leaked-sup sanitizer can test unwrapping prose safely.</sup></p>
</body>
</html>
"""
    ncx = """<?xml version="1.0" encoding="utf-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
  <head><meta name="dtb:uid" content="urn:uuid:bookflow-quirks-epub2"/></head>
  <docTitle><text>BookFlow Render Quirks (EPUB 2)</text></docTitle>
  <navMap>
    <navPoint id="q1" playOrder="1"><navLabel><text>1</text></navLabel><content src="ch1.xhtml"/></navPoint>
    <navPoint id="q2" playOrder="2"><navLabel><text>Legacy Tags</text></navLabel><content src="ch1.xhtml#dup"/></navPoint>
  </navMap>
</ncx>"""
    opf = """<?xml version="1.0" encoding="utf-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">urn:uuid:bookflow-quirks-epub2</dc:identifier>
    <dc:title>BookFlow Render Quirks (EPUB 2)</dc:title>
    <dc:language>en</dc:language>
  </metadata>
  <manifest>
    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
    <item id="css" href="quirks.css" media-type="text/css"/>
    <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
  </manifest>
  <spine toc="ncx"><itemref idref="ch1"/></spine>
</package>"""
    container_xml = """<?xml version="1.0" encoding="utf-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
</container>"""

    entries = {
        "META-INF/container.xml": container_xml.encode("utf-8"),
        "OEBPS/content.opf": opf.encode("utf-8"),
        "OEBPS/toc.ncx": ncx.encode("utf-8"),
        "OEBPS/quirks.css": quirks_css.encode("utf-8"),
        "OEBPS/ch1.xhtml": ch1.encode("utf-8"),
    }
    out_path = OUT_DIR / "bookflow_render_quirks_edge.epub"
    write_epub(out_path, entries)
    return out_path


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp_str:
        tmp = Path(tmp_str)
        e3 = build_epub3(tmp)
        e2 = build_epub2_quirks()
    print(f"Generated {e3} ({e3.stat().st_size} bytes)")
    print(f"Generated {e2} ({e2.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
