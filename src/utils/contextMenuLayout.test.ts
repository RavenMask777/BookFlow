import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeContextMenuPosition,
  filterVisibleSecondaryActions,
} from './contextMenuLayout';

test('filterVisibleSecondaryActions preserves reader-priority groups and excludes disabled actions', () => {
  const grouped = filterVisibleSecondaryActions(['translate', 'gemini', 'wikipedia'], true);

  assert.deepEqual(
    grouped.reading.map((i) => i.id),
    ['speak', 'quoteCard']
  );
  assert.deepEqual(
    grouped.lookup.map((i) => i.id),
    ['translate', 'wikipedia']
  );
  assert.deepEqual(
    grouped.ai.map((i) => i.id),
    ['gemini']
  );

  const withoutSpeak = filterVisibleSecondaryActions(['replace', 'chatgpt'], false);
  assert.deepEqual(
    withoutSpeak.reading.map((i) => i.id),
    ['quoteCard', 'replace']
  );
  assert.deepEqual(
    withoutSpeak.lookup.map((i) => i.id),
    []
  );
  assert.deepEqual(
    withoutSpeak.ai.map((i) => i.id),
    ['chatgpt']
  );
});

test('computeContextMenuPosition prefers placing above selection when room allows', () => {
  const pos = computeContextMenuPosition({
    anchorRect: { top: 280, bottom: 304, left: 120, right: 260, width: 140 },
    startHandle: { x: 120, y: 304 },
    endHandle: { x: 260, y: 304 },
    menuWidth: 324,
    menuHeight: 92,
    viewport: { offsetLeft: 0, offsetTop: 0, width: 390, height: 844 },
  });

  assert.equal(pos.placement, 'above');
  assert.ok(pos.top + 92 <= 280);
  assert.ok(pos.left >= 10);
  assert.ok(pos.left + 324 <= 380);
});

test('computeContextMenuPosition flips below teardrop handles when selection is near top edge', () => {
  const pos = computeContextMenuPosition({
    anchorRect: { top: 48, bottom: 72, left: 10, right: 180, width: 170 },
    startHandle: { x: 10, y: 72 },
    endHandle: { x: 180, y: 72 },
    menuWidth: 324,
    menuHeight: 96,
    viewport: { offsetLeft: 0, offsetTop: 0, width: 390, height: 844 },
  });

  assert.equal(pos.placement, 'below');
  assert.ok(pos.top >= 72 + 28);
  assert.ok(pos.left >= 10);
});

test('computeContextMenuPosition caps maxMenuHeight on expanded drawer so it never overlaps selected text', () => {
  const pos = computeContextMenuPosition({
    anchorRect: { top: 390, bottom: 414, left: 330, right: 620, width: 290 },
    startHandle: { x: 330, y: 414 },
    endHandle: { x: 620, y: 414 },
    menuWidth: 340,
    menuHeight: 466,
    viewport: { offsetLeft: 0, offsetTop: 0, width: 1280, height: 800 },
  });

  assert.equal(pos.placement, 'above');
  assert.ok(pos.top >= 10);
  assert.ok(pos.top + pos.maxMenuHeight <= 390);
});

