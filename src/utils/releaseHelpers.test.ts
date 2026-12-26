import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CURRENT_RELEASE_APK_NAME,
  CURRENT_RELEASE_VERSION,
  CURRENT_RELEASE_VERSION_CODE,
  computeReleaseVersionCode,
  evaluateUpgradePath,
} from './releaseHelpers';

test('computeReleaseVersionCode increases monotonically across major/minor/patch releases', () => {
  assert.equal(computeReleaseVersionCode('1.6.0'), 10600);
  assert.equal(computeReleaseVersionCode('v2.0.0'), 20000);
  assert.equal(computeReleaseVersionCode('2.0.1'), 20001);
  assert.equal(computeReleaseVersionCode('v2.0.2'), 20002);
  assert.equal(computeReleaseVersionCode('v2.0.3'), 20003);
  assert.equal(computeReleaseVersionCode('v2.0.4'), 20004);
  assert.equal(computeReleaseVersionCode('v2.0.5'), 20005);
  assert.equal(computeReleaseVersionCode('v2.0.6'), 20006);
  assert.equal(computeReleaseVersionCode('v2.0.7'), 20007);
  assert.equal(computeReleaseVersionCode('v2.0.8'), 20008);
  assert.equal(computeReleaseVersionCode('v2.0.9'), 20009);
  assert.equal(computeReleaseVersionCode('v2.0.10'), 20010);
  assert.equal(computeReleaseVersionCode('v2.0.11'), 20011);
  assert.equal(computeReleaseVersionCode('v2.0.12'), 20012);
  assert.equal(computeReleaseVersionCode('v2.0.13'), 20013);
  assert.equal(computeReleaseVersionCode('v2.0.14'), 20014);
  assert.equal(computeReleaseVersionCode('v2.0.15'), 20015);
  assert.equal(computeReleaseVersionCode('v2.0.16'), 20016);
  assert.equal(computeReleaseVersionCode('v2.0.17'), 20017);
  assert.equal(computeReleaseVersionCode('v2.0.18'), 20018);
  assert.equal(computeReleaseVersionCode('v2.0.19'), 20019);
  assert.equal(computeReleaseVersionCode('v2.0.20'), 20020);
  assert.equal(computeReleaseVersionCode('v2.0.21'), 20021);
  assert.equal(computeReleaseVersionCode('v2.0.22'), 20022);
  assert.equal(computeReleaseVersionCode('v2.0.23'), 20023);
  assert.equal(computeReleaseVersionCode('v2.0.24'), 20024);
  assert.equal(computeReleaseVersionCode('v2.0.25'), 20025);
  assert.equal(computeReleaseVersionCode('v2.0.26'), 20026);
  assert.equal(computeReleaseVersionCode('v2.0.27'), 20027);
  assert.equal(computeReleaseVersionCode('2.1.0'), 20100);
  assert.equal(computeReleaseVersionCode('2.2.0'), 20200);
  assert.equal(computeReleaseVersionCode('2.3.0'), 20300);
  assert.equal(computeReleaseVersionCode('2.4.0'), 20400);
  assert.equal(computeReleaseVersionCode('2.4.1'), 20401);
  assert.equal(computeReleaseVersionCode('2.4.2'), 20402);
  assert.equal(computeReleaseVersionCode('2.5.0'), 20500);
  assert.equal(computeReleaseVersionCode('2.5.1'), 20501);
  assert.equal(computeReleaseVersionCode('2.6.0'), 20600);
  assert.equal(computeReleaseVersionCode('2.7.0'), 20700);
  assert.equal(computeReleaseVersionCode('2.8.0'), 20800);
  assert.equal(computeReleaseVersionCode('2.9.0'), 20900);
  assert.equal(computeReleaseVersionCode('2.10.0'), 21000);
  assert.equal(computeReleaseVersionCode('2.10.1'), 21001);
  assert.equal(computeReleaseVersionCode('2.11.0'), 21100);
  assert.equal(computeReleaseVersionCode('2.12.0'), 21200);
  assert.equal(computeReleaseVersionCode('2.13.0'), 21300);
  assert.equal(computeReleaseVersionCode('2.14.0'), 21400);
  assert.equal(computeReleaseVersionCode('2.15.0'), 21500);
  assert.equal(computeReleaseVersionCode('2.15.1'), 21501);
  assert.equal(computeReleaseVersionCode('2.16.0'), 21600);
  assert.equal(computeReleaseVersionCode('2.17.0'), 21700);
  assert.equal(computeReleaseVersionCode('2.19.0'), 21900);
  assert.equal(CURRENT_RELEASE_VERSION, '2.19.0');
  assert.equal(CURRENT_RELEASE_VERSION_CODE, 21900);
  assert.equal(CURRENT_RELEASE_APK_NAME, 'BookFlow-v2.19.0-universal.apk');
  assert.ok(computeReleaseVersionCode('2.19.0') > computeReleaseVersionCode('2.18.0'));
});

test('evaluateUpgradePath handles v1.6.0, v2_beta, and fresh installs accurately', () => {
  const fromV1 = evaluateUpgradePath('v1_6_0');
  assert.equal(fromV1.canUpdateInPlace, true);
  assert.equal(fromV1.preservesLibraryAutomatically, true);
  assert.match(fromV1.summary, /app\.bookflow\.reader/);
  assert.match(fromV1.summary, /BookFlow-v2\.19\.0-universal\.apk/);

  const fromBeta = evaluateUpgradePath('v2_beta');
  assert.equal(fromBeta.canUpdateInPlace, false);
  assert.equal(fromBeta.preservesLibraryAutomatically, false);
  assert.match(fromBeta.summary, /\.beta/);

  const fresh = evaluateUpgradePath('fresh');
  assert.equal(fresh.canUpdateInPlace, true);
  assert.equal(fresh.steps.length, 3);
});
