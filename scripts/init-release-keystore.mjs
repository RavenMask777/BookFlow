import crypto from 'node:crypto';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const rootDir = process.cwd();
const signingDir = path.join(rootDir, 'android-signing');
const keystorePath = path.join(signingDir, 'bookflow-release.jks');
const propsPath = path.join(rootDir, 'keystore.properties');
const keyAlias = 'bookflow';

if (fs.existsSync(keystorePath)) {
  console.log(`Existing permanent keystore found at ${path.relative(rootDir, keystorePath)}; preserving untouched.`);
  process.exit(0);
}

fs.mkdirSync(signingDir, { recursive: true, mode: 0o700 });

const tmpKey = path.join(signingDir, '.tmp-bookflow-key.pem');
const tmpCert = path.join(signingDir, '.tmp-bookflow-cert.pem');
const password = crypto.randomBytes(24).toString('base64url');

try {
  execFileSync(
    'openssl',
    [
      'req',
      '-x509',
      '-newkey',
      'rsa:4096',
      '-nodes',
      '-keyout',
      tmpKey,
      '-out',
      tmpCert,
      '-days',
      '10950',
      '-sha256',
      '-subj',
      '/CN=BookFlow/O=BookFlow Reader/C=US',
    ],
    { stdio: 'pipe' }
  );

  execFileSync(
    'openssl',
    [
      'pkcs12',
      '-export',
      '-in',
      tmpCert,
      '-inkey',
      tmpKey,
      '-out',
      keystorePath,
      '-name',
      keyAlias,
      '-passout',
      'env:BOOKFLOW_KS_PASS',
    ],
    {
      env: { ...process.env, BOOKFLOW_KS_PASS: password },
      stdio: 'pipe',
    }
  );

  fs.chmodSync(keystorePath, 0o600);

  if (!fs.existsSync(propsPath)) {
    const propsBody = [
      '# Git-ignored permanent Android release signing properties for BookFlow',
      'storeFile=android-signing/bookflow-release.jks',
      `storePassword=${password}`,
      `keyAlias=${keyAlias}`,
      `keyPassword=${password}`,
      '',
    ].join('\n');
    fs.writeFileSync(propsPath, propsBody, { mode: 0o600 });
  }

  const fingerprintOutput = execFileSync(
    'openssl',
    ['x509', '-in', tmpCert, '-noout', '-fingerprint', '-sha256', '-subject', '-dates'],
    { encoding: 'utf8' }
  );

  console.log(`Created permanent release keystore: ${path.relative(rootDir, keystorePath)}`);
  console.log(`Key alias: ${keyAlias}`);
  console.log(`Properties written to git-ignored: ${path.relative(rootDir, propsPath)}`);
  console.log(fingerprintOutput.trim());
} finally {
  for (const tmp of [tmpKey, tmpCert]) {
    if (fs.existsSync(tmp)) fs.unlinkSync(tmp);
  }
}
