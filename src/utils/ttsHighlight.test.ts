import test from 'node:test';
import assert from 'node:assert/strict';
import { computeFollowScrollTop } from './ttsHighlight';

test('centres the spoken block at the anchor line', () => {
  // Block sits 500px below the top of an 800px-tall viewport, anchor 0.32.
  const top = computeFollowScrollTop({
    elementTop: 900,
    containerTop: 400,
    containerScrollTop: 0,
    containerHeight: 800,
    anchor: 0.32,
  });
  assert.equal(top, 500 - Math.round(800 * 0.32));
});

test('accounts for the current scroll offset', () => {
  const top = computeFollowScrollTop({
    elementTop: 900,
    containerTop: 400,
    containerScrollTop: 300,
    containerHeight: 800,
    anchor: 0.32,
  });
  assert.equal(top, 300 + 500 - 256);
});

test('never scrolls above the top', () => {
  const top = computeFollowScrollTop({
    elementTop: 410,
    containerTop: 400,
    containerScrollTop: 0,
    containerHeight: 800,
    anchor: 0.32,
  });
  assert.equal(top, 0);
});

test('never scrolls past the end of the content', () => {
  const top = computeFollowScrollTop({
    elementTop: 5000,
    containerTop: 0,
    containerScrollTop: 0,
    containerHeight: 800,
    anchor: 0.32,
    maxScroll: 1200,
  });
  assert.equal(top, 1200);
});

test('honours a custom anchor and returns whole pixels', () => {
  const top = computeFollowScrollTop({
    elementTop: 700,
    containerTop: 100,
    containerScrollTop: 0,
    containerHeight: 600,
    anchor: 0.5,
  });
  assert.equal(top, 300);
  assert.equal(Number.isInteger(top), true);
});
