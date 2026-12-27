import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CURRENT_RELEASE_APK_NAME,
  CURRENT_RELEASE_VERSION,
  CURRENT_RELEASE_VERSION_CODE,
  computeReleaseVersionCode,
  evaluateUpgradePath,
  isPrereleaseVersion,
} from './releaseHelpers';

test('computeReleaseVersionCode preserves historical <= v2.22.0 releases and uses 2-digit stage slots after v2.22.0', () => {
  // Historical shipped releases (legacy major*10000 + minor*100 + patch)
  assert.equal(computeReleaseVersionCode('1.6.0'), 10600);
  assert.equal(computeReleaseVersionCode('v2.0.0'), 20000);
  assert.equal(computeReleaseVersionCode('2.10.1'), 21001);
  assert.equal(computeReleaseVersionCode('2.19.0'), 21900);
  assert.equal(computeReleaseVersionCode('2.20.0'), 22000);
  assert.equal(computeReleaseVersionCode('2.21.1'), 22101);
  assert.equal(computeReleaseVersionCode('2.22.0'), 22200);

  // Post-v2.22.0 2-digit stage slot formula
  assert.equal(computeReleaseVersionCode('2.22.1'), 2220199);
  assert.equal(computeReleaseVersionCode('2.23.0-alpha.1'), 2230001);
  assert.equal(computeReleaseVersionCode('2.23.0-alpha.29'), 2230029);
  assert.equal(computeReleaseVersionCode('2.23.0-beta.1'), 2230031);
  assert.equal(computeReleaseVersionCode('2.23.0-beta.29'), 2230059);
  assert.equal(computeReleaseVersionCode('2.23.0-rc.1'), 2230061);
  assert.equal(computeReleaseVersionCode('2.23.0-rc.38'), 2230098);
  assert.equal(computeReleaseVersionCode('2.23.0'), 2230099);

  // Strict monotonicity across shipped stable -> patch -> alpha -> beta -> rc -> next stable
  const sequence = [
    '2.21.1',
    '2.22.0',
    '2.22.1',
    '2.23.0-alpha.1',
    '2.23.0-alpha.2',
    '2.23.0-beta.1',
    '2.23.0-rc.1',
    '2.23.0-rc.2',
    '2.23.0',
  ];
  for (let i = 1; i < sequence.length; i += 1) {
    assert.ok(
      computeReleaseVersionCode(sequence[i]) > computeReleaseVersionCode(sequence[i - 1]),
      `Expected ${sequence[i]} > ${sequence[i - 1]}`
    );
  }

  // Current public stable showcase constants
  assert.equal(CURRENT_RELEASE_VERSION, '2.22.0');
  assert.equal(CURRENT_RELEASE_VERSION_CODE, 22200);
  assert.equal(CURRENT_RELEASE_APK_NAME, 'BookFlow-v2.22.0-universal.apk');
  assert.equal(isPrereleaseVersion('2.22.0'), false);
  assert.equal(isPrereleaseVersion('v2.23.0-rc.1'), true);
});

test('computeReleaseVersionCode rejects invalid tags and overflowing stage numbers', () => {
  const invalidVersions = [
    '',
    '2.23',
    '2.23.0-alpha.0',
    '2.23.0-alpha.30',
    '2.23.0-beta.0',
    '2.23.0-beta.30',
    '2.23.0-rc.0',
    '2.23.0-rc.39',
    '2.23.0-nightly.1',
    '2.23.0-rc',
    '2.22.0-rc.1',
    '2.100.0',
    '2.0.100',
    '9999.0.0',
  ];
  for (const bad of invalidVersions) {
    assert.throws(() => computeReleaseVersionCode(bad), `Expected rejection for "${bad}"`);
  }
});

test('evaluateUpgradePath handles v1.6.0, v2_beta, and fresh installs accurately', () => {
  const fromV1 = evaluateUpgradePath('v1_6_0');
  assert.equal(fromV1.canUpdateInPlace, true);
  assert.equal(fromV1.preservesLibraryAutomatically, true);
  assert.match(fromV1.summary, /app\.bookflow\.reader/);
  assert.match(fromV1.summary, /BookFlow-v2\.22\.0-universal\.apk/);

  const fromBeta = evaluateUpgradePath('v2_beta');
  assert.equal(fromBeta.canUpdateInPlace, false);
  assert.equal(fromBeta.preservesLibraryAutomatically, false);
  assert.match(fromBeta.summary, /\.debug/);

  const fresh = evaluateUpgradePath('fresh');
  assert.equal(fresh.canUpdateInPlace, true);
  assert.equal(fresh.steps.length, 3);
});
