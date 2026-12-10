/** Upper bound on the request body, checked while reading. */
export const MAX_BODY_BYTES = 16 * 1024;
/** The app enforces the same limit with a character counter. */
export const MAX_MESSAGE_CHARS = 4000;
const MAX_EMAIL_CHARS = 254;
const MAX_META_CHARS = 64;

export const PLATFORMS = ["ios", "android"] as const;
export type Platform = (typeof PLATFORMS)[number];

export interface Feedback {
  message: string;
  replyEmail: string | null;
  platform: Platform;
  appVersion: string;
  osVersion: string;
  device: string;
}

export class ValidationError extends Error {}

const EMAIL = /^[^\s@<>()",;:]+@[^\s@<>()",;:]+\.[^\s@<>()",;:]+$/;
// Version and model strings: letters, digits and a little punctuation only.
const META = /^[A-Za-z0-9 ._,()+-]+$/;

function meta(value: unknown, field: string): string {
  if (typeof value !== "string") throw new ValidationError(`${field} must be a string`);
  const trimmed = value.trim();
  if (!trimmed || trimmed.length > MAX_META_CHARS || !META.test(trimmed)) {
    throw new ValidationError(`${field} is invalid`);
  }
  return trimmed;
}

/** Accepts exactly the fields the app sends; anything else is rejected. */
export function validateFeedback(input: unknown): Feedback {
  if (typeof input !== "object" || input === null || Array.isArray(input)) {
    throw new ValidationError("body must be an object");
  }
  const allowed = new Set(["message", "replyEmail", "platform", "appVersion", "osVersion", "device"]);
  for (const key of Object.keys(input)) {
    if (!allowed.has(key)) throw new ValidationError(`unexpected field ${key}`);
  }
  const body = input as Record<string, unknown>;

  if (typeof body.message !== "string") throw new ValidationError("message must be a string");
  const message = body.message.trim();
  if (!message) throw new ValidationError("message is empty");
  if ([...message].length > MAX_MESSAGE_CHARS) throw new ValidationError("message is too long");

  let replyEmail: string | null = null;
  if (body.replyEmail !== undefined && body.replyEmail !== null && body.replyEmail !== "") {
    if (typeof body.replyEmail !== "string") throw new ValidationError("replyEmail must be a string");
    const email = body.replyEmail.trim();
    if (email.length > MAX_EMAIL_CHARS || !EMAIL.test(email)) throw new ValidationError("replyEmail is invalid");
    replyEmail = email;
  }

  if (typeof body.platform !== "string" || !PLATFORMS.includes(body.platform as Platform)) {
    throw new ValidationError("platform is invalid");
  }

  return {
    message,
    replyEmail,
    platform: body.platform as Platform,
    appVersion: meta(body.appVersion, "appVersion"),
    osVersion: meta(body.osVersion, "osVersion"),
    device: meta(body.device, "device"),
  };
}

/** The plain-text email the developer receives. */
export function composeEmail(feedback: Feedback): { subject: string; text: string } {
  const os = feedback.platform === "ios" ? "iOS" : "Android";
  return {
    subject: `Patterns feedback (${os} ${feedback.appVersion})`,
    text: [
      feedback.message,
      "",
      "--",
      `App: Patterns ${feedback.appVersion}`,
      `${os}: ${feedback.osVersion}`,
      `Device: ${feedback.device}`,
      `Reply to: ${feedback.replyEmail ?? "(no email given)"}`,
    ].join("\n"),
  };
}
