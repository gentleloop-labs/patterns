export const PACKAGE_NAME = process.env.PLAY_PACKAGE_NAME ?? 'com.maskedsyntax.patterns';

// https://developer.android.com/google/play/billing/rtdn-reference#one-time-product-notifications
export const ONE_TIME_PRODUCT_PURCHASED = 1;

/** The only products this function acknowledges (Patterns Pro). */
export const ALLOWED_PRODUCT_IDS: ReadonlySet<string> = new Set(
  (process.env.PLAY_ALLOWED_PRODUCT_IDS ?? 'com.maskedsyntax.patterns.pro')
    .split(',')
    .map((id) => id.trim())
    .filter(Boolean),
);

export interface OneTimeProductNotification {
  version: string;
  notificationType: number;
  purchaseToken: string;
  sku: string;
}

export interface DeveloperNotification {
  version: string;
  packageName: string;
  eventTimeMillis: string;
  oneTimeProductNotification?: OneTimeProductNotification;
  testNotification?: { version: string };
}

export function decodeNotification(pubsubMessageData: string): DeveloperNotification {
  const json = Buffer.from(pubsubMessageData, 'base64').toString('utf8');
  return JSON.parse(json) as DeveloperNotification;
}

export interface AcknowledgeTarget {
  productId: string;
  purchaseToken: string;
}

/**
 * Returns the purchase to acknowledge for a notification, or null if this
 * notification doesn't need any action (e.g. a cancellation, or Play Console's
 * test notification, which carries no real purchase).
 */
export function acknowledgeTargetFor(
  notification: DeveloperNotification,
): AcknowledgeTarget | null {
  if (notification.packageName !== PACKAGE_NAME) return null;
  const otp = notification.oneTimeProductNotification;
  if (!otp || otp.notificationType !== ONE_TIME_PRODUCT_PURCHASED) return null;
  if (typeof otp.sku !== 'string' || !ALLOWED_PRODUCT_IDS.has(otp.sku)) return null;
  if (typeof otp.purchaseToken !== 'string' || otp.purchaseToken.length === 0) return null;
  return { productId: otp.sku, purchaseToken: otp.purchaseToken };
}

/**
 * Shortens a purchase token for logs. Full tokens identify a specific
 * purchase, so logs carry only enough to correlate retries.
 */
export function redactToken(token: string | undefined): string {
  if (!token) return '(none)';
  return token.length <= 6 ? '…' : `…${token.slice(-6)}`;
}

/**
 * Describes a Play API error for logs without the response body, which can
 * echo request details.
 */
export function describeApiError(err: unknown): string {
  const e = err as { code?: unknown; status?: unknown; errors?: unknown };
  const reasons = Array.isArray(e?.errors)
    ? e.errors
        .map((item) => (item as { reason?: unknown })?.reason)
        .filter((reason): reason is string => typeof reason === 'string')
    : [];
  return JSON.stringify({ code: e?.code ?? e?.status, reasons });
}

/** A log-safe summary of a notification that needs no action. */
export function describeIgnored(notification: DeveloperNotification): string {
  const otp = notification.oneTimeProductNotification;
  return JSON.stringify({
    packageMatches: notification.packageName === PACKAGE_NAME,
    notificationType: otp?.notificationType ?? null,
    sku: otp?.sku && ALLOWED_PRODUCT_IDS.has(otp.sku) ? otp.sku : otp?.sku ? '(other)' : null,
  });
}
