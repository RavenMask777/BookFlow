import test from 'node:test';
import assert from 'node:assert/strict';
import { computeVerticalPull } from './pullPhysics.ts';

test('computeVerticalPull fills circular progress on pull up at bottom and unfills on ease back', () => {
  const threshold = 72;

  // 1. Anchor established at bottom
  const s0 = computeVerticalPull({
    atTop: false,
    atBottom: true,
    currentY: 600,
    anchorY: null,
    currentDirection: null,
    threshold,
  });
  assert.equal(s0.anchorY, 600);
  assert.equal(s0.distance, 0);

  // 2. Pull up 60px -> fills partway
  const s1 = computeVerticalPull({
    atTop: false,
    atBottom: true,
    currentY: 540,
    anchorY: s0.anchorY,
    currentDirection: s0.direction,
    threshold,
  });
  assert.equal(s1.direction, 'next');
  assert.ok(s1.progress > 0.4 && s1.progress < 0.7);

  // 3. Pull up 120px -> reaches 100% full circle
  const s2 = computeVerticalPull({
    atTop: false,
    atBottom: true,
    currentY: 480,
    anchorY: s1.anchorY,
    currentDirection: s1.direction,
    threshold,
  });
  assert.equal(s2.progress, 1);

  // 4. Ease pull back halfway (from 480 back down to 570) -> smoothly unfills
  const s3 = computeVerticalPull({
    atTop: false,
    atBottom: true,
    currentY: 570,
    anchorY: s2.anchorY,
    currentDirection: s2.direction,
    threshold,
  });
  assert.equal(s3.direction, 'next');
  assert.ok(s3.progress < s1.progress && s3.progress > 0);

  // 5. Ease past anchor -> clears pull state cleanly
  const s4 = computeVerticalPull({
    atTop: false,
    atBottom: true,
    currentY: 605,
    anchorY: s3.anchorY,
    currentDirection: s3.direction,
    threshold,
  });
  assert.equal(s4.direction, null);
  assert.equal(s4.distance, 0);
  assert.equal(s4.progress, 0);
});

test('computeVerticalPull fills and unfills cleanly when pulling down at top for previous chapter', () => {
  const threshold = 72;
  const s1 = computeVerticalPull({
    atTop: true,
    atBottom: false,
    currentY: 280,
    anchorY: 200,
    currentDirection: null,
    threshold,
  });
  assert.equal(s1.direction, 'prev');
  assert.ok(s1.progress > 0.6);

  const eased = computeVerticalPull({
    atTop: true,
    atBottom: false,
    currentY: 220,
    anchorY: s1.anchorY,
    currentDirection: s1.direction,
    threshold,
  });
  assert.equal(eased.direction, 'prev');
  assert.ok(eased.progress < s1.progress && eased.progress > 0);
});
