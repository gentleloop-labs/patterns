import { cloudEvent, type CloudEvent } from '@google-cloud/functions-framework';
import { google } from 'googleapis';
import {
  acknowledgeTargetFor,
  decodeNotification,
  describeApiError,
  describeIgnored,
  PACKAGE_NAME,
  redactToken,
} from './lib';

interface PubSubMessage {
  data?: string;
  attributes?: Record<string, string>;
}

const ACKNOWLEDGED = 1;

const auth = new google.auth.GoogleAuth({
  scopes: ['https://www.googleapis.com/auth/androidpublisher'],
});
const androidpublisher = google.androidpublisher('v3');

async function acknowledgeIfNeeded(productId: string, purchaseToken: string): Promise<void> {
  const ref = `${productId}/${redactToken(purchaseToken)}`;
  let purchase;
  try {
    purchase = await androidpublisher.purchases.products.get({
      auth,
      packageName: PACKAGE_NAME,
      productId,
      token: purchaseToken,
    });
  } catch (err: unknown) {
    console.error(
      `get() failed for ${ref}: ${describeApiError(err)}`,
    );
    throw sanitizedError('get', err);
  }

  if (purchase.data.acknowledgementState === ACKNOWLEDGED) {
    console.log(`Already acknowledged: ${ref}`);
    return;
  }

  try {
    await androidpublisher.purchases.products.acknowledge({
      auth,
      packageName: PACKAGE_NAME,
      productId,
      token: purchaseToken,
      requestBody: {},
    });
    console.log(`Acknowledged purchase: ${ref}`);
  } catch (err: unknown) {
    // A retried delivery of the same notification may have already
    // acknowledged this purchase between our get() and acknowledge() calls.
    const code = (err as { code?: number })?.code;
    if (code === 400 || code === 410) {
      console.log(`Already handled by a concurrent retry: ${ref}`);
      return;
    }
    console.error(
      `acknowledge() failed for ${ref}: ${describeApiError(err)}`,
    );
    throw sanitizedError('acknowledge', err);
  }
}

/**
 * Rethrown so Pub/Sub retries the delivery. The original error can carry the
 * request (including the purchase token), and the runtime logs a rethrown
 * error in full, so only a summary leaves this function.
 */
function sanitizedError(operation: string, err: unknown): Error {
  return new Error(`Play API ${operation}() failed: ${describeApiError(err)}`);
}

cloudEvent('acknowledgePurchase', async (event: CloudEvent<unknown>) => {
  const message = (event.data as { message?: PubSubMessage } | undefined)?.message;
  if (!message?.data) {
    console.log('No Pub/Sub message data; ignoring.');
    return;
  }

  const notification = decodeNotification(message.data);

  if (notification.testNotification) {
    console.log('Received a Play Console test notification.');
    return;
  }

  const target = acknowledgeTargetFor(notification);
  if (!target) {
    console.log(`No action needed for notification: ${describeIgnored(notification)}`);
    return;
  }

  await acknowledgeIfNeeded(target.productId, target.purchaseToken);
});
