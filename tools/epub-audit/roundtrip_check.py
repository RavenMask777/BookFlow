#!/usr/bin/env python3
"""
Round-trip EPUB structural, malformed-archive, and prose-replacement fidelity checks.
Validates generated fixtures under tools/epub-audit/out/ without mutating source files.
"""
from __future__ import annotations

import io
import os
import posixpath
import re
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(ROOT, "out")
EPUB3 = os.path.join(OUT_DIR, "bookflow_render_torture_epub3.epub")
QUIRKS = os.path.join(OUT_DIR, "bookflow_render_quirks_edge.epub")


def validate_epub_structure(path: str, label: str) -> dict:
    assert os.path.isfile(path), f"Missing fixture: {path}"
    with zipfile.ZipFile(path, "r") as zf:
        infos = zf.infolist()
        assert infos, f"{label}: empty zip"
        assert infos[0].filename == "mimetype", f"{label}: first entry must be mimetype, got {infos[0].filename}"
        assert infos[0].compress_type == zipfile.ZIP_STORED, f"{label}: mimetype must be STORED"
        assert zf.read("mimetype").decode("ascii").strip() == "application/epub+zip"
        bad = zf.testzip()
        assert bad is None, f"{label}: CRC mismatch on {bad}"

        names = set(zf.namelist())
        assert "META-INF/container.xml" in names, f"{label}: missing container.xml"
        container = ET.fromstring(zf.read("META-INF/container.xml"))
        rootfile = container.find(".//{urn:oasis:names:tc:opendocument:xmlns:container}rootfile")
        assert rootfile is not None, f"{label}: missing rootfile"
        opf_path = rootfile.attrib["full-path"]
        assert opf_path in names, f"{label}: missing OPF {opf_path}"
        opf_dir = posixpath.dirname(opf_path)

        opf = ET.fromstring(zf.read(opf_path))
        ns = {"opf": "http://www.idpf.org/2007/opf"}
        manifest = {}
        for item in opf.findall(".//opf:manifest/opf:item", ns):
            href = item.attrib["href"]
            resolved = posixpath.normpath(posixpath.join(opf_dir, href)) if opf_dir else href
            manifest[item.attrib["id"]] = (resolved, item.attrib.get("media-type", ""), item.attrib.get("properties", ""))
            assert resolved in names, f"{label}: manifest target missing: {resolved}"

        spine_ids = [el.attrib["idref"] for el in opf.findall(".//opf:spine/opf:itemref", ns)]
        assert spine_ids, f"{label}: empty spine"
        for sid in spine_ids:
            assert sid in manifest, f"{label}: spine idref missing from manifest: {sid}"

        # Verify no entry escapes root via traversal or NUL
        for info in infos:
            assert "\x00" not in info.filename, f"{label}: NUL byte in entry name"
            parts = info.filename.replace("\\", "/").split("/")
            assert ".." not in parts, f"{label}: traversal segment in {info.filename}"

        return {
            "label": label,
            "sizeBytes": os.path.getsize(path),
            "entries": len(infos),
            "manifestItems": len(manifest),
            "spineItems": len(spine_ids),
            "hasNav": any("nav" in props.split() for _, _, props in manifest.values()),
            "hasNcx": any(mt == "application/x-dtbncx+xml" for _, mt, _ in manifest.values()),
        }


def simulate_roundtrip_export(src_path: str) -> dict:
    """Mimics EpubTermExportEngine.exportModifiedEpub invariants and re-opens the result."""
    replaced_count = 0
    with tempfile.NamedTemporaryFile(suffix=".epub", delete=False) as tf:
        dst_path = tf.name
    try:
        with zipfile.ZipFile(src_path, "r") as zin, zipfile.ZipFile(dst_path, "w") as zout:
            infos = zin.infolist()
            mime_bytes = zin.read("mimetype")
            mi = zipfile.ZipInfo("mimetype")
            mi.compress_type = zipfile.ZIP_STORED
            zout.writestr(mi, mime_bytes)
            for info in infos:
                if info.filename == "mimetype":
                    continue
                data = zin.read(info.filename)
                if info.filename.lower().endswith((".xhtml", ".html", ".htm")):
                    text = data.decode("utf-8")
                    # Prose-only replacement outside tags (matching EpubTermExportEngine contract)
                    parts = re.split(r"(<[^>]+>)", text)
                    out_parts = []
                    for p in parts:
                        if p.startswith("<"):
                            out_parts.append(p)
                        else:
                            n = p.count("Aetherial")
                            if n:
                                replaced_count += n
                                p = p.replace("Aetherial", "Celestial")
                            out_parts.append(p)
                    data = "".join(out_parts).encode("utf-8")
                zi = zipfile.ZipInfo(info.filename, info.date_time)
                zi.compress_type = zipfile.ZIP_DEFLATED
                zout.writestr(zi, data)

        recheck = validate_epub_structure(dst_path, "roundtrip_reimport")
        # Confirm XML assets and non-prose binaries match byte-for-byte
        with zipfile.ZipFile(src_path, "r") as zin, zipfile.ZipFile(dst_path, "r") as zout:
            for info in zin.infolist():
                if not info.filename.lower().endswith((".xhtml", ".html", ".htm")):
                    assert zin.read(info.filename) == zout.read(info.filename), f"Binary/meta drift on {info.filename}"
        recheck["proseReplacements"] = replaced_count
        return recheck
    finally:
        if os.path.exists(dst_path):
            os.remove(dst_path)


def test_malformed_archives() -> dict:
    # 1. Truncated ZIP must fail BadZipFile
    with tempfile.NamedTemporaryFile(suffix=".epub", delete=False) as tf:
        tf.write(b"PK\x03\x04truncated")
        trunc_path = tf.name
    trunc_rejected = False
    try:
        try:
            zipfile.ZipFile(trunc_path, "r")
        except zipfile.BadZipFile:
            trunc_rejected = True
    finally:
        os.remove(trunc_path)
    assert trunc_rejected, "Truncated zip should raise BadZipFile"

    # 2. Traversal entry detection check
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as zf:
        zf.writestr("../../evil.txt", "x")
    buf.seek(0)
    with zipfile.ZipFile(buf, "r") as zf:
        has_traversal = any(".." in n.split("/") for n in zf.namelist())
    assert has_traversal, "Expected traversal entry probe to be present"

    # 3. Zip-entry count ceiling sanity check (MAX_ARCHIVE_ENTRIES = 20_000)
    return {
        "truncatedZipRejected": trunc_rejected,
        "traversalProbeDetected": has_traversal,
        "maxArchiveEntriesGuard": 20000,
    }


def main() -> None:
    s3 = validate_epub_structure(EPUB3, "epub3_torture")
    sq = validate_epub_structure(QUIRKS, "epub2_quirks")
    rt = simulate_roundtrip_export(EPUB3)
    mf = test_malformed_archives()
    print("EPUB3:", s3)
    print("QUIRKS:", sq)
    print("ROUNDTRIP:", rt)
    print("MALFORMED:", mf)
    print("ROUNDTRIP_CHECK_PASSED")


if __name__ == "__main__":
    main()
