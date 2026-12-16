import { env } from "cloudflare:test";
import { beforeEach, describe, expect, it } from "vitest";
import {
  deleteExpiredEvents,
  networkKey,
  RETENTION_CLEANUP_DAYS,
  RETENTION_POLICY_DAYS,
  RetentionExceededError,
  runRetention,
} from "../src/index";
import worker from "../src/index";

const validInstallId = "8dcf21e4-2372-4a43-8b78-53eb07bcf7fd";

function payload(overrides: Record<string, unknown> = {}) {
  return {
    installId: validInstallId,
    platform: "ios",
    appVersion: "1.8.0+30",
    events: [{ name: "app_opened", version: 1, timestamp: Date.now() }],
    ...overrides,
  };
}

async function post(body: string, headers: Record<string, string> = {}) {
  const request = new Request("https://analytics.example/v1/events/batch", {
    method: "POST",
    headers: { "content-type": "application/json", ...headers },
    body,
  });
  return worker.fetch(request, env);
}

beforeEach(async () => {
  await env.DB.prepare("DELETE FROM events").run();
});

describe("POST /v1/events/batch", () => {
  it("accepts a valid batch and inserts every event in D1", async () => {
    const response = await post(JSON.stringify(payload({
      events: [
        { name: "app_opened", version: 1, timestamp: Date.now() - 1000 },
        { name: "erp_session_completed", version: 1, timestamp: Date.now() },
      ],
    })));

    expect(response.status).toBe(202);
    expect(await response.json()).toEqual({ accepted: 2 });
    const result = await env.DB.prepare(
      "SELECT event_name, install_id, platform, app_version FROM events ORDER BY id",
    ).all();
    expect(result.results).toEqual([
      {
        event_name: "app_opened",
        install_id: validInstallId,
        platform: "ios",
        app_version: "1.8.0+30",
      },
      {
        event_name: "erp_session_completed",
        install_id: validInstallId,
        platform: "ios",
        app_version: "1.8.0+30",
      },
    ]);
  });

  it("accepts v2 events with a closed context and persists it", async () => {
    const response = await post(JSON.stringify(payload({
      events: [
        {
          name: "paywall_viewed",
          version: 2,
          timestamp: Date.now(),
          context: "exposure_hierarchy",
        },
      ],
    })));
    expect(response.status).toBe(202);
    const result = await env.DB.prepare(
      "SELECT event_name, event_version, event_context FROM events",
    ).first();
    expect(result).toEqual({
      event_name: "paywall_viewed",
      event_version: 2,
      event_context: "exposure_hierarchy",
    });
  });

  it("accepts onboarding step events with only a step number", async () => {
    const now = Date.now();
    const response = await post(JSON.stringify(payload({
      events: [
        { name: "onboarding_step_viewed", version: 2, timestamp: now, context: "step_9" },
        { name: "onboarding_step_completed", version: 2, timestamp: now, context: "step_11" },
        { name: "onboarding_skipped", version: 1, timestamp: now },
        { name: "first_tool_launched", version: 1, timestamp: now },
        { name: "paywall_viewed", version: 2, timestamp: now, context: "onboarding" },
        { name: "analytics_consent_granted", version: 2, timestamp: now, context: "onboarding" },
      ],
    })));
    expect(response.status).toBe(202);
  });

  it.each([
    ["step outside the flow", { name: "onboarding_step_viewed", version: 2, timestamp: Date.now(), context: "step_12" }],
    ["an answer as context", { name: "onboarding_step_completed", version: 2, timestamp: Date.now(), context: "contamination" }],
    ["a step on a paywall event", { name: "paywall_viewed", version: 2, timestamp: Date.now(), context: "step_10" }],
  ])("rejects onboarding %s", async (_label, event) => {
    const response = await post(JSON.stringify(payload({ events: [event] })));
    expect(response.status).toBe(400);
  });

  it.each([
    ["v1 context", { name: "paywall_viewed", version: 1, timestamp: Date.now(), context: "settings" }],
    ["unknown context", { name: "paywall_viewed", version: 2, timestamp: Date.now(), context: "journal_text" }],
    ["wrong event context", { name: "activation_completed", version: 2, timestamp: Date.now(), context: "settings" }],
    ["missing v2 context", { name: "paywall_viewed", version: 2, timestamp: Date.now() }],
  ])("rejects %s", async (_label, event) => {
    const response = await post(JSON.stringify(payload({ events: [event] })));
    expect(response.status).toBe(400);
  });

  it.each([
    ["unknown event", payload({ events: [{ name: "journal_text", version: 1, timestamp: Date.now() }] })],
    ["invalid UUID", payload({ installId: "not-a-uuid" })],
    ["invalid platform", payload({ platform: "iphone-15-pro" })],
    ["missing fields", { installId: validInstallId }],
    ["unexpected root field", payload({ journalEntry: "sensitive" })],
    ["unexpected event field", payload({ events: [{ name: "app_opened", version: 1, timestamp: Date.now(), properties: { note: "sensitive" } }] })],
  ])("rejects %s", async (_label, value) => {
    const response = await post(JSON.stringify(value));
    expect(response.status).toBe(400);
  });

  it("rejects batches larger than 50", async () => {
    const events = Array.from({ length: 51 }, () => ({
      name: "app_opened",
      version: 1,
      timestamp: Date.now(),
    }));
    expect((await post(JSON.stringify(payload({ events })))).status).toBe(400);
  });

  it("rejects malformed JSON", async () => {
    expect((await post("{nope")).status).toBe(400);
  });

  it("accepts only the application/json media type", async () => {
    expect((await post(JSON.stringify(payload()), { "content-type": "text/plain" })).status).toBe(400);
    expect((await post(JSON.stringify(payload()), { "content-type": "application/jsonp" })).status).toBe(400);
  });

  it("rejects oversized bodies", async () => {
    const response = await post("{}", { "content-length": "20000" });
    expect(response.status).toBe(413);

    const streamed = await post("x".repeat(16 * 1024 + 1));
    expect(streamed.status).toBe(413);
  });
});

describe("public routes", () => {
  it("exposes health but no analytics read endpoint", async () => {
    const health = await worker.fetch(new Request("https://analytics.example/health"), env);
    expect(health.status).toBe(200);
    expect(await health.json()).toEqual({ status: "ok" });

    for (const path of ["/events", "/analytics", "/users"]) {
      const response = await worker.fetch(new Request(`https://analytics.example${path}`), env);
      expect(response.status).toBe(404);
    }
  });
});

describe("retention", () => {
  it("uses a daily-cleanup margin that keeps retention within 90 days", async () => {
    const now = Date.UTC(2026, 7, 25);
    const dayMs = 24 * 60 * 60 * 1000;
    const insert = env.DB.prepare(`
      INSERT INTO events (
        event_name, event_version, install_id, platform, app_version,
        event_timestamp, received_at
      ) VALUES (?, 1, ?, 'ios', '1.8.0', ?, ?)
    `);
    await env.DB.batch([
      insert.bind("app_opened", validInstallId, now - 90 * dayMs, now - 90 * dayMs),
      insert.bind("app_opened", validInstallId, now - 89 * dayMs, now - 89 * dayMs),
      insert.bind(
        "app_opened",
        validInstallId,
        now - 89 * dayMs + 1,
        now - 89 * dayMs + 1,
      ),
    ]);

    expect(RETENTION_POLICY_DAYS).toBe(90);
    expect(RETENTION_CLEANUP_DAYS).toBe(89);
    await deleteExpiredEvents(env.DB, now);

    const result = await env.DB.prepare(
      "SELECT received_at FROM events ORDER BY received_at",
    ).all();
    expect(result.results).toEqual([{ received_at: now - 89 * dayMs + 1 }]);
  });
});

describe("abuse controls", () => {
  it("limits by network before reading the body", async () => {
    const keys: string[] = [];
    const limited = {
      ...env,
      NETWORK_RATE_LIMITER: {
        async limit({ key }: { key: string }) {
          keys.push(key);
          return { success: false };
        },
      },
    };
    const request = new Request("https://analytics.example/v1/events/batch", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "203.0.113.7" },
      body: "not even json",
    });
    const response = await worker.fetch(request, limited);
    expect(response.status).toBe(429);
    expect(keys).toHaveLength(1);
    expect(keys[0]).not.toContain("203.0.113.7");
    expect(keys[0]).toMatch(/^[0-9a-f]{32}$/);
  });

  it("derives a stable key that does not contain the address", async () => {
    const make = (ip: string) =>
      new Request("https://analytics.example/", { headers: { "cf-connecting-ip": ip } });
    const a = await networkKey(make("198.51.100.1"));
    expect(a).toBe(await networkKey(make("198.51.100.1")));
    expect(a).not.toBe(await networkKey(make("198.51.100.2")));
    expect(await networkKey(new Request("https://analytics.example/"))).toBeNull();
  });
});

describe("retention monitoring", () => {
  const dayMs = 24 * 60 * 60 * 1000;
  const insert = () =>
    env.DB.prepare(`
      INSERT INTO events (
        event_name, event_version, install_id, platform, app_version,
        event_timestamp, received_at
      ) VALUES ('app_opened', 1, ?, 'ios', '1.8.0', ?, ?)
    `);

  it("reports the oldest remaining age after cleanup", async () => {
    const now = Date.UTC(2026, 10, 25);
    await env.DB.batch([
      insert().bind(validInstallId, now - 95 * dayMs, now - 95 * dayMs),
      insert().bind(validInstallId, now - 10 * dayMs, now - 10 * dayMs),
    ]);
    expect(await runRetention(env.DB, now)).toBe(10);
  });

  it("fails loudly if rows past the policy survive cleanup", async () => {
    const now = Date.UTC(2026, 10, 25);
    await env.DB.batch([insert().bind(validInstallId, now, now - 91 * dayMs)]);
    // A database whose delete silently does nothing, as a failed or skipped run would.
    const stuck = {
      prepare: (sql: string) =>
        sql.startsWith("DELETE") ? { bind: () => ({ run: async () => ({}) }) } : env.DB.prepare(sql),
    } as unknown as D1Database;
    await expect(runRetention(stuck, now)).rejects.toBeInstanceOf(RetentionExceededError);
  });
});
