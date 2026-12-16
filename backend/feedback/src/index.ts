import { composeEmail, MAX_BODY_BYTES, ValidationError, validateFeedback } from "./validation";

interface RateLimitBinding {
  limit(options: { key: string }): Promise<{ success: boolean }>;
}

interface EmailBinding {
  send(message: {
    from: string | { email: string; name: string };
    to: string;
    subject: string;
    text: string;
    replyTo?: string;
  }): Promise<{ messageId: string }>;
}

export interface Env {
  EMAIL: EmailBinding;
  FROM_ADDRESS: string;
  TO_ADDRESS: string;
  /**
   * Per network. The key is a hash of the connecting address that exists
   * only in memory for this request; the Worker never stores or logs it.
   */
  NETWORK_RATE_LIMITER?: RateLimitBinding;
}

/** Outcomes the app maps to its own short messages. */
export type Outcome = "sent" | "invalid" | "too_large" | "rate_limited" | "unavailable";

function reply(outcome: Outcome, status: number): Response {
  return Response.json(
    { outcome },
    { status, headers: { "cache-control": "no-store", "content-type": "application/json; charset=utf-8" } },
  );
}

export async function networkKey(request: Request): Promise<string | null> {
  const address = request.headers.get("cf-connecting-ip");
  if (!address) return null;
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(`patterns-feedback-rl:${address}`));
  return [...new Uint8Array(digest)]
    .slice(0, 16)
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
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
  const bytes = new Uint8Array(size);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(bytes);
}

async function handleFeedback(request: Request, env: Env): Promise<Response> {
  if (!(request.headers.get("content-type") ?? "").toLowerCase().startsWith("application/json")) {
    return reply("invalid", 415);
  }
  const key = await networkKey(request);
  if (key && env.NETWORK_RATE_LIMITER && !(await env.NETWORK_RATE_LIMITER.limit({ key })).success) {
    return reply("rate_limited", 429);
  }

  let feedback;
  try {
    feedback = validateFeedback(JSON.parse(await readBody(request)));
  } catch (error) {
    if (error instanceof BodyTooLargeError) return reply("too_large", 413);
    if (error instanceof ValidationError || error instanceof SyntaxError) return reply("invalid", 400);
    throw error;
  }

  const { subject, text } = composeEmail(feedback);
  try {
    await env.EMAIL.send({
      from: { email: env.FROM_ADDRESS, name: "Patterns feedback" },
      to: env.TO_ADDRESS,
      subject,
      text,
      ...(feedback.replyEmail ? { replyTo: feedback.replyEmail } : {}),
    });
  } catch (error) {
    // Only the error code is surfaced, never the message text.
    const code = (error as { code?: unknown }).code;
    if (code === "E_RATE_LIMIT_EXCEEDED" || code === "E_DAILY_LIMIT_EXCEEDED") return reply("rate_limited", 429);
    return reply("unavailable", 503);
  }
  return reply("sent", 202);
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { pathname } = new URL(request.url);
    if (pathname === "/health" && request.method === "GET") return Response.json({ status: "ok" });
    if (pathname === "/v1/feedback") {
      if (request.method !== "POST") return reply("invalid", 405);
      return handleFeedback(request, env);
    }
    return reply("invalid", 404);
  },
} satisfies ExportedHandler<Env>;
