import test from 'node:test';
import assert from 'node:assert/strict';
import { computePageCurlGeometry, shouldCommitPageTurn } from './pageCurlMath';

test('computePageCurlGeometry keeps vertical spine straight when finger is centered', () => {
  const geo = computePageCurlGeometry('next', 0.5, 0.5);
  assert.equal(geo.topFoldX, 50);
  assert.equal(geo.bottomFoldX, 50);
  assert.ok(geo.flapWidthPercent > 20);
  assert.ok(geo.flapOuterTopX < geo.topFoldX);
  assert.match(geo.frontClipPath, /^polygon\(/);
  assert.match(geo.flapClipPath, /^polygon\(/);
});

test('computePageCurlGeometry tilts diagonal corner when dragging from lower right', () => {
  const geo = computePageCurlGeometry('next', 0.45, 0.85);
  assert.ok(geo.topFoldX > geo.bottomFoldX, 'Lower-right pull reveals bottom corner first');
  assert.ok(geo.shadowOpacity > 0.5);
});

test('computePageCurlGeometry supports left-to-right prev turn', () => {
  const geo = computePageCurlGeometry('prev', 0.35, 0.5);
  assert.equal(geo.topFoldX, 35);
  assert.ok(geo.flapOuterTopX > geo.topFoldX);
});

test('shouldCommitPageTurn respects distance threshold and fling velocity', () => {
  assert.equal(shouldCommitPageTurn(0.35, 0, 'next'), true);
  assert.equal(shouldCommitPageTurn(0.18, 0, 'next'), false);
  // Fast leftward fling commits next even at small drag distance
  assert.equal(shouldCommitPageTurn(0.12, -0.6, 'next'), true);
  // Fast rightward fling cancels next
  assert.equal(shouldCommitPageTurn(0.55, 0.6, 'next'), false);
  // Fast rightward fling commits prev
  assert.equal(shouldCommitPageTurn(0.1, 0.5, 'prev'), true);
});
