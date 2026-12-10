import { describe, expect, it } from "vitest";
import worker, { type Env } from "../src/index";
import { MAX_MESSAGE_CHARS, composeEmail, validateFeedback } from "../src/validation";

type Sent = Parameters<Env["EMAIL"]["send"]>[0];

function makeEnv(options: { fail?: string; limited?: boolean } = {}) {
  const sent: Sent[] = [];
  const env: Env = {
    FROM_ADDRESS: "feedback@mail.gentlelooplabs.com",
    TO_ADDRESS: "owner@example.com",
    EMAIL: {
      async send(message) {
        if (options.fail) throw Object.assign(new Error("send failed"), { code: options.fail });
        sent.push(message);
        return { messageId: "m1" };
      },
    },
    NETWORK_RATE_LIMITER: { limit: async () => ({ success: !options.limited }) },
  };
  return { env, sent };
}

const valid = {
  message: "The Restore button did nothing for me.",
  replyEmail: "person@example.com",
  platform: "ios",
  appVersion: "2.0.3 (106)",
  osVersion: "27.0",
  device: "iPhone17,1",
};

function post(body: unknown, headers: Record<string, string> = {}) {
  return new Request("https://feedback.test/v1/feedback", {
    method: "POST",
    headers: { "content-type": "application/json", "cf-connecting-ip": "203.0.113.7", ...headers },
    body: typeof body === "string" ? body : JSON.stringify(body),
  });
}

async function outcome(response: Response) {
  return ((await response.json()) as { outcome: string }).outcome;
}

describe("POST /v1/feedback", () => {
  it("emails the message to the fixed inbox with a reply-to", async () => {
    const { env, sent } = makeEnv();
    const response = await worker.fetch(post(valid), env);
    expect(response.status).toBe(202);
    expect(await outcome(response)).toBe("sent");
    expect(sent).toHaveLength(1);
    expect(sent[0].to).toBe("owner@example.com");
    expect(sent[0].replyTo).toBe("person@example.com");
    expect(sent[0].subject).toBe("Patterns feedback (iOS 2.0.3 (106))");
    expect(sent[0].text).toContain("The Restore button did nothing for me.");
    expect(sent[0].text).toContain("Device: iPhone17,1");
  });

  it("works without a reply email", async () => {
    const { env, sent } = makeEnv();
    const response = await worker.fetch(post({ ...valid, replyEmail: "" }), env);
    expect(response.status).toBe(202);
    expect(sent[0].replyTo).toBeUndefined();
    expect(sent[0].text).toContain("Reply to: (no email given)");
  });

  it("rejects empty, unknown-field, bad-email and oversized messages", async () => {
    const { env, sent } = makeEnv();
    for (const body of [
      { ...valid, message: "   " },
      { ...valid, extra: "x" },
      { ...valid, replyEmail: "not an email" },
      { ...valid, platform: "web" },
      { ...valid, device: "iPhone\r\nBcc: x@y.z" },
      { ...valid, message: "a".repeat(MAX_MESSAGE_CHARS + 1) },
      "{not json",
    ]) {
      const response = await worker.fetch(post(body), env);
      expect(response.status, JSON.stringify(body).slice(0, 40)).toBe(400);
    }
    expect(sent).toHaveLength(0);
  });

  it("rejects a body over the byte limit", async () => {
    const { env } = makeEnv();
    const response = await worker.fetch(post({ ...valid, message: "a".repeat(20_000) }), env);
    expect(response.status).toBe(413);
    expect(await outcome(response)).toBe("too_large");
  });

  it("rate limits per network before reading the body", async () => {
    const { env, sent } = makeEnv({ limited: true });
    const response = await worker.fetch(post(valid), env);
    expect(response.status).toBe(429);
    expect(await outcome(response)).toBe("rate_limited");
    expect(sent).toHaveLength(0);
  });

  it("maps email service failures to rate_limited or unavailable", async () => {
    expect((await worker.fetch(post(valid), makeEnv({ fail: "E_DAILY_LIMIT_EXCEEDED" }).env)).status).toBe(429);
    const down = await worker.fetch(post(valid), makeEnv({ fail: "E_DELIVERY_FAILED" }).env);
    expect(down.status).toBe(503);
    expect(await outcome(down)).toBe("unavailable");
  });

  it("refuses other methods, content types and paths", async () => {
    const { env } = makeEnv();
    expect((await worker.fetch(new Request("https://feedback.test/v1/feedback"), env)).status).toBe(405);
    expect((await worker.fetch(post(valid, { "content-type": "text/plain" }), env)).status).toBe(415);
    expect((await worker.fetch(new Request("https://feedback.test/other"), env)).status).toBe(404);
    expect((await worker.fetch(new Request("https://feedback.test/health"), env)).status).toBe(200);
  });
});

describe("validation", () => {
  it("trims and keeps only known fields", () => {
    const feedback = validateFeedback({ ...valid, message: "  hi  " });
    expect(feedback.message).toBe("hi");
    expect(composeEmail(feedback).text.startsWith("hi\n")).toBe(true);
  });
});
