import http from "node:http";

const HOST = "127.0.0.1";
const PORT = Number(process.env.PORT || 8787);
const ENV_API_KEY = process.env.OPENAI_API_KEY || "";
const ENV_MODEL = process.env.OPENAI_MODEL || "gpt-4.1-mini";
const MAX_BODY_BYTES = 12 * 1024;
const WINDOW_MS = 60_000;
const MAX_REQUESTS_PER_WINDOW = 12;
const UPSTREAM_TIMEOUT_MS = 45_000;
const requestCounts = new Map();

function sendJson(response, status, payload) {
  response.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store"
  });
  response.end(JSON.stringify(payload));
}

function allowedByLocalLimit(address) {
  const now = Date.now();
  const entry = requestCounts.get(address);
  if (!entry || now - entry.startedAt >= WINDOW_MS) {
    requestCounts.set(address, { startedAt: now, count: 1 });
    return true;
  }
  if (entry.count >= MAX_REQUESTS_PER_WINDOW) return false;
  entry.count += 1;
  return true;
}

async function readJson(request) {
  let body = "";
  for await (const chunk of request) {
    body += chunk;
    if (Buffer.byteLength(body, "utf8") > MAX_BODY_BYTES) {
      const error = new Error("Request is too large.");
      error.statusCode = 413;
      throw error;
    }
  }
  try {
    return JSON.parse(body);
  } catch {
    const error = new Error("Request body must be valid JSON.");
    error.statusCode = 400;
    throw error;
  }
}

function extractOutputText(data) {
  for (const item of data.output || []) {
    if (item.type !== "message") continue;
    for (const part of item.content || []) {
      if (part.type === "output_text" && typeof part.text === "string") return part.text;
    }
  }
  return "";
}

async function callProvider(apiKey, model, input, maxOutputTokens = 500) {
  const result = await fetch("https://api.openai.com/v1/responses", {
    method: "POST",
    headers: {
      "Authorization": `Bearer ${apiKey}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify({
      model,
      instructions: "You are the language model behind 1DS3J, a helpful personal AI assistant. Be clear, honest, respectful, and concise. Do not claim to control the user's device or perform actions that were not actually executed.",
      input,
      max_output_tokens: maxOutputTokens,
      store: false
    }),
    signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
  });
  const data = await result.json().catch(() => ({}));
  if (!result.ok) {
    const status = result.status === 401 ? 401 : result.status === 429 ? 429 : 502;
    const message = result.status === 401
      ? "The API key was rejected. Replace it with a valid key."
      : result.status === 429
        ? "The provider rejected this request because of quota, billing, or rate limits. Check the API account, then replace the key if needed."
        : "The AI provider could not complete the request. Check the model and API account.";
    const error = new Error(message);
    error.statusCode = status;
    throw error;
  }
  return { data, text: extractOutputText(data) };
}

const server = http.createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/health") {
    return sendJson(response, 200, {
      status: "ok",
      service: "1DS3J-local-ai-bridge",
      provider: "openai",
      configured: Boolean(ENV_API_KEY && ENV_MODEL),
      acceptsAppSecret: true
    });
  }

  if (request.method !== "POST" || !["/chat", "/validate-key"].includes(request.url)) {
    return sendJson(response, 404, { error: "Route not found." });
  }

  const clientAddress = request.socket.remoteAddress || "local";
  if (!allowedByLocalLimit(clientAddress)) {
    return sendJson(response, 429, { error: "Please wait before sending another message." });
  }

  try {
    const payload = await readJson(request);
    const apiKey = typeof payload.apiKey === "string" && payload.apiKey.trim()
      ? payload.apiKey.trim() : ENV_API_KEY;
    const model = typeof payload.model === "string" && payload.model.trim()
      ? payload.model.trim() : ENV_MODEL;
    if (!apiKey) return sendJson(response, 503, { error: "Add an API secret in 1DS3J Settings first." });
    if (!model || model.length > 100) return sendJson(response, 400, { error: "Enter a valid model name." });

    if (request.url === "/validate-key") {
      await callProvider(apiKey, model, "Reply with OK.", 16);
      return sendJson(response, 200, { valid: true });
    }

    const message = typeof payload.message === "string" ? payload.message.trim() : "";
    if (!message) return sendJson(response, 400, { error: "Message cannot be empty." });
    if (message.length > 4000) return sendJson(response, 413, { error: "Message is too long. Keep it under 4,000 characters." });

    const result = await callProvider(apiKey, model, message, 700);
    if (!result.text) return sendJson(response, 502, { error: "The AI provider returned no text response." });
    return sendJson(response, 200, { text: result.text });
  } catch (error) {
    return sendJson(response, error.statusCode || 502, {
      error: error.message || "Unexpected local bridge error."
    });
  }
});

server.listen(PORT, HOST, () => {
  console.log(`1DS3J local AI bridge listening at http://${HOST}:${PORT}`);
});
