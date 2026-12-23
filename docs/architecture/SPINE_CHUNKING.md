# Spine Chunking (Z-4) — Architecture & Migration Design

## Problem Statement
Some web-novel and omnibus EPUBs ship single spine XHTML documents exceeding 180 KB–2 MB. Inside WebView, giant documents raise initial layout measurement time, memory pressure, and pagination reflow jitter.

## Current Phase 6 Deliverable
- `app.bookflow.core.epub.SpineChunkPlanner` (pure threshold-based splitter planner with unit tests) computes deterministic character-range chunks aligned to closing block tags (`</p>`, `</div>`, `</section>`, `</article>`, `</blockquote>`, `</li>`).
- Live reader indexing remains untouched in v2.0.25 so existing bookmarks, highlights, glossary rules, and durable anchors remain 100% compatible without a risky unverified migration.

## Migration Plan for Virtualized Spine Indexes
1. **Virtual Spine Mapping:** Map `(logicalSpineIndex, chunkIndex)` → `(virtualIndex)` in an immutable `SpineChunkMap` cached per `fileSha256`.
2. **Anchor Continuity:** Extend `DurableAnchor` with optional `chunkIndex: Int?` while preserving `elementPath` and `chapterProgress` relative to the *original* unsplit spine item (`virtualOffset + localOffset`).
3. **TOC & Fragment Resolution:** Resolve TOC `#fragment` links via a lightweight element-id → chunk lookup built once on chapter chunking.
4. **Search & Annotations:** Translate character offsets bidirectionally between unsplit chapter coordinates and active chunk DOM coordinates before highlighting or editing paragraphs.
5. **Rollout Gate:** Enable behind a feature flag only after on-device memory/latency benchmarks on 1 MB+ synthetic omnibus fixtures verify ≥ 30% faster initial layout with zero anchor drift.
