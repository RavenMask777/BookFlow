import test from 'node:test';
import assert from 'node:assert/strict';
import { computeReleaseVersionCode, evaluateUpgradePath } from './releaseHelpers';

test('computeReleaseVersionCode increases monotonically across major/minor/patch releases', () => {
  assert.equal(computeReleaseVersionCode('1.6.0'), 10600);
  assert.equal(computeReleaseVersionCode('v2.0.0'), 20000);
  assert.equal(computeReleaseVersionCode('2.0.1'), 20001);
  assert.equal(computeReleaseVersionCode('v2.0.2'), 20002);
  assert.equal(computeReleaseVersionCode('2.1.0'), 20100);
  assert.ok(computeReleaseVersionCode('2.0.2') > computeReleaseVersionCode('1.6.0'));
});

test('evaluateUpgradePath handles v1.6.0, v2_beta, and fresh installs accurately', () => {
  const fromV1 = evaluateUpgradePath('v1_6_0');
  assert.equal(fromV1.canUpdateInPlace, true);
  assert.equal(fromV1.preservesLibraryAutomatically, true);
  assert.match(fromV1.summary, /app\.bookflow\.reader/);
  assert.match(fromV1.summary, /BookFlow-v2\.0\.2-universal\.apk/);

  const fromBeta = evaluateUpgradePath('v2_beta');
  assert.equal(fromBeta.canUpdateInPlace, false);
  assert.equal(fromBeta.preservesLibraryAutomatically, false);
  assert.match(fromBeta.summary, /\.beta/);

  const fresh = evaluateUpgradePath('fresh');
  assert.equal(fresh.canUpdateInPlace, true);
  assert.equal(fresh.steps.length, 3);
});
