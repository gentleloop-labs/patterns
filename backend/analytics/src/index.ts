import { MAX_BODY_BYTES, ValidationError, validateBatch } from "./validation";

interface RateLimitBinding {
  limit(options: { key: string }): Promise<{ success: boolean }>;
}

export interface Env {
  DB: D1Database;
  /** Per installation, after validation. */
  RATE_LIMITER?: RateLimitBinding;
  /**
   * Per network, before the body is read, so clients that rotate their
   * self-generated installation ID still hit a bound. The key is a hash of
   * the connecting address that exists only in memory for this request and
   * is passed to the limiter; the Worker never stores or logs it.
   */
  NETWORK_RATE_LIMITER?: RateLimitBinding;
}

/** Hex SHA-256 of the connecting address, used only as a rate-limit key. */
export async function networkKey(request: Request): Promise<string | null> {
  const address = request.headers.get("cf-connecting-ip");
  if (!address) return null;
  const digest = await crypto.subtle.digest(
    "SHA-256",
    new TextEncoder().encode(`patterns-analytics-rl:${address}`),
  );
  return [...new Uint8Array(digest)]
    .slice(0, 16)
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
}

const INSERT_EVENT = `
  INSERT INTO events (
    event_name,
    event_version,
    install_id,
    platform,
    app_version,
    event_timestamp,
    event_context,
    received_at
  ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
`;

export const RETENTION_POLICY_DAYS = 90;
// Cleanup starts one day before the public maximum. Because the cron runs daily,
// this margin prevents rows received just after one run from crossing 90 days
// before the next run.
export const RETENTION_CLEANUP_DAYS = RETENTION_POLICY_DAYS - 1;
const RETENTION_CLEANUP_MS = RETENTION_CLEANUP_DAYS * 24 * 60 * 60 * 1000;

function json(body: unknown, status = 200): Response {
  return Response.json(body, {
    status,
    headers: {
      "cache-control": "no-store",
      "content-type": "application/json; charset=utf-8",
    },
  });
}

class BodyTooLargeError extends Error {}

async function readBody(request: Request): Promise<string> {
  if (!request.body) return "";
  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let size = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    size += value.byteLength;
    if (size > MAX_BODY_BYTES) {
      await reader.cancel();
      throw new BodyTooLargeError();
    }
    chunks.push(value);
  }
  const body = new Uint8Array(size);
  let offset = 0;
  for (const chunk of chunks) {
    body.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(body);
}

async function ingest(request: Request, env: Env): Promise<Response> {
  const contentType = request.headers.get("content-type")?.toLowerCase() ?? "";
  if (!/^application\/json(?:\s*;|$)/.test(contentType)) {
    return json({ error: "Content-Type must be application/json" }, 400);
  }

  if (env.NETWORK_RATE_LIMITER) {
    const key = await networkKey(request);
    if (key) {
      const { success } = await env.NETWORK_RATE_LIMITER.limit({ key });
      if (!success) return json({ error: "Rate limit exceeded" }, 429);
    }
  }

  const declaredLength = Number(request.headers.get("content-length"));
  if (Number.isFinite(declaredLength) && declaredLength > MAX_BODY_BYTES) {
    return json({ error: "Request body is too large" }, 413);
  }

  let bodyText: string;
  try {
    bodyText = await readBody(request);
  } catch (error) {
    if (error instanceof BodyTooLargeError) {
      return json({ error: "Request body is too large" }, 413);
    }
    return json({ error: "Could not read request body" }, 400);
  }
  if (new TextEncoder().encode(bodyText).byteLength > MAX_BODY_BYTES) {
    return json({ error: "Request body is too large" }, 413);
  }

  let rawBody: unknown;
  try {
    rawBody = JSON.parse(bodyText);
  } catch {
    return json({ error: "Malformed JSON" }, 400);
  }

  let batch;
  try {
    batch = validateBatch(rawBody);
  } catch (error) {
    if (error instanceof ValidationError) {
      return json({ error: error.message }, 400);
    }
    return json({ error: "Invalid request" }, 400);
  }

  if (env.RATE_LIMITER) {
    const { success } = await env.RATE_LIMITER.limit({ key: batch.installId });
    if (!success) return json({ error: "Rate limit exceeded" }, 429);
  }

  const receivedAt = Date.now();
  const statement = env.DB.prepare(INSERT_EVENT);
  try {
    await env.DB.batch(
      batch.events.map((event) =>
        statement.bind(
          event.name,
          event.version,
          batch.installId,
          batch.platform,
          batch.appVersion,
          event.timestamp,
          event.context,
          receivedAt,
        ),
      ),
    );
  } catch {
    // Never log request bodies or installation identifiers.
    console.error("Analytics D1 batch insertion failed");
    return json({ error: "Event ingestion failed" }, 500);
  }

  return json({ accepted: batch.events.length }, 202);
}

export async function deleteExpiredEvents(
  db: D1Database,
  now = Date.now(),
): Promise<void> {
  const cutoff = now - RETENTION_CLEANUP_MS;
  await db.prepare("DELETE FROM events WHERE received_at <= ?").bind(cutoff).run();
}

export class RetentionExceededError extends Error {}

/**
 * Age in whole days of the oldest stored event, or null when there are none.
 * Logged after every cleanup so a missed or failing run is visible before it
 * breaks the public 90-day maximum.
 */
export async function oldestEventAgeDays(
  db: D1Database,
  now = Date.now(),
): Promise<number | null> {
  const row = await db
    .prepare("SELECT MIN(received_at) AS oldest FROM events")
    .first<{ oldest: number | null }>();
  if (row?.oldest == null) return null;
  return Math.floor((now - row.oldest) / (24 * 60 * 60 * 1000));
}

/** Cleanup followed by a check that nothing older than the policy remains. */
export async function runRetention(db: D1Database, now = Date.now()): Promise<number | null> {
  await deleteExpiredEvents(db, now);
  const age = await oldestEventAgeDays(db, now);
  // Counts only: never rows or installation identifiers.
  console.log(`Analytics retention: oldest event is ${age ?? "none"} days old`);
  if (age != null && age >= RETENTION_POLICY_DAYS) {
    throw new RetentionExceededError(
      `Analytics retention exceeded: oldest event is ${age} days old`,
    );
  }
  return age;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/health") {
      return json({ status: "ok" });
    }
    if (request.method === "POST" && url.pathname === "/v1/events/batch") {
      return ingest(request, env);
    }
    return json({ error: "Not found" }, 404);
  },
  scheduled(
    _controller: ScheduledController,
    env: Env,
    context: ExecutionContext,
  ): void {
    context.waitUntil(
      runRetention(env.DB).catch((error: unknown) => {
        // Never log rows or installation identifiers. Rethrow so the cron
        // invocation is recorded as failed and can alert.
        console.error(
          error instanceof RetentionExceededError
            ? error.message
            : "Analytics retention cleanup failed",
        );
        throw error instanceof RetentionExceededError
          ? error
          : new Error("Analytics retention cleanup failed");
      }),
    );
  },
} satisfies ExportedHandler<Env>;
