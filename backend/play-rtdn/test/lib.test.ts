import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  acknowledgeTargetFor,
  decodeNotification,
  describeApiError,
  describeIgnored,
  ONE_TIME_PRODUCT_PURCHASED,
  redactToken,
} from '../src/lib';

function encode(obj: unknown): string {
  return Buffer.from(JSON.stringify(obj), 'utf8').toString('base64');
}

const purchaseNotification = {
  version: '1.0',
  packageName: 'com.maskedsyntax.patterns',
  eventTimeMillis: '1234567890',
  oneTimeProductNotification: {
    version: '1.0',
    notificationType: ONE_TIME_PRODUCT_PURCHASED,
    purchaseToken: 'token-abc',
    sku: 'com.maskedsyntax.patterns.pro',
  },
};

test('decodeNotification parses a base64-encoded Pub/Sub payload', () => {
  assert.deepEqual(decodeNotification(encode(purchaseNotification)), purchaseNotification);
});

test('acknowledgeTargetFor returns the purchase for a ONE_TIME_PRODUCT_PURCHASED notification', () => {
  assert.deepEqual(acknowledgeTargetFor(purchaseNotification), {
    productId: 'com.maskedsyntax.patterns.pro',
    purchaseToken: 'token-abc',
  });
});

test('acknowledgeTargetFor ignores other one-time-product notification types', () => {
  const canceled = {
    ...purchaseNotification,
    oneTimeProductNotification: {
      ...purchaseNotification.oneTimeProductNotification,
      notificationType: 2, // ONE_TIME_PRODUCT_CANCELED
    },
  };
  assert.equal(acknowledgeTargetFor(canceled), null);
});

test('acknowledgeTargetFor ignores notifications without a one-time-product payload', () => {
  const testNotification = {
    version: '1.0',
    packageName: 'com.maskedsyntax.patterns',
    eventTimeMillis: '1234567890',
    testNotification: { version: '1.0' },
  };
  assert.equal(acknowledgeTargetFor(testNotification), null);
});

test('acknowledgeTargetFor ignores another package', () => {
  assert.equal(
    acknowledgeTargetFor({ ...purchaseNotification, packageName: 'com.example.other' }),
    null,
  );
});

test('acknowledgeTargetFor ignores a product outside the allowlist', () => {
  assert.equal(
    acknowledgeTargetFor({
      ...purchaseNotification,
      oneTimeProductNotification: { ...purchaseNotification.oneTimeProductNotification, sku: 'other.sku' },
    }),
    null,
  );
});

test('acknowledgeTargetFor ignores an empty purchase token', () => {
  assert.equal(
    acknowledgeTargetFor({
      ...purchaseNotification,
      oneTimeProductNotification: { ...purchaseNotification.oneTimeProductNotification, purchaseToken: '' },
    }),
    null,
  );
});

test('redactToken keeps only the last six characters', () => {
  const token = 'abcdefghijklmnopqrstuvwxyz0123456789';
  assert.equal(redactToken(token), '…456789');
  assert.ok(!redactToken(token).includes('abcdef'));
  assert.equal(redactToken('short'), '…');
  assert.equal(redactToken(undefined), '(none)');
});

test('describeApiError drops the response body', () => {
  const err = {
    code: 400,
    errors: [{ reason: 'invalid', message: 'token-abc is bad' }],
    response: { data: { token: 'token-abc' } },
  };
  const text = describeApiError(err);
  assert.equal(text, JSON.stringify({ code: 400, reasons: ['invalid'] }));
  assert.ok(!text.includes('token-abc'));
});

test('describeIgnored never includes the purchase token', () => {
  const text = describeIgnored({
    ...purchaseNotification,
    oneTimeProductNotification: { ...purchaseNotification.oneTimeProductNotification, notificationType: 2 },
  });
  assert.ok(!text.includes('token-abc'));
  assert.ok(text.includes('com.maskedsyntax.patterns.pro'));
});
