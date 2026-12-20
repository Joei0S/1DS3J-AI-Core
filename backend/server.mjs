import http from "node:http";

const HOST = "127.0.0.1";
const PORT = Number(process.env.PORT || 8787);
const ENV_API_KEY = process.env.OPENAI_API_KEY || "";
const ENV_MODEL = process.env.OPENAI_MODEL || "gpt-4.1-mini";
const CLOUD_GATEWAY_URL = process.env.CLOUD_GATEWAY_URL || "";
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

function providerError(status) {
  const error = new Error(status === 401
    ? "The provider rejected this API key. Check or replace the saved key."
    : status === 429
      ? "Provider quota, billing, or rate limit reached. Check the account before trying another approved key."
      : "The AI provider could not complete the request. Check provider, model, and account settings.");
  error.statusCode = status === 401 ? 401 : status === 429 ? 429 : 502;
  return error;
}

async function callOpenAi(apiKey, model, input, validate = false) {
  const result = await fetch("https://api.openai.com/v1/responses", {
    method: "POST",
    headers: { "Authorization": `Bearer ${apiKey}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      model,
      instructions: "You are the language model behind 1DS3J, a helpful personal AI assistant. Be clear, honest, respectful, and concise. Do not claim to control the user's device or perform actions that were not actually executed.",
      input,
      max_output_tokens: validate ? 16 : 700,
      store: false
    }),
    signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
  });
  const data = await result.json().catch(() => ({}));
  if (!result.ok) throw providerError(result.status);
  const text = (data.output || []).flatMap(item => item.content || [])
    .find(part => part.type === "output_text" && typeof part.text === "string")?.text || "";
  return text;
}

async function callGemini(apiKey, model, input, validate = false) {
  const safeModel = encodeURIComponent(model);
  const result = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/${safeModel}:generateContent`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
      body: JSON.stringify({
        contents: [{ role: "user", parts: [{ text: validate ? "Reply with OK." : input }] }],
        generationConfig: { maxOutputTokens: validate ? 16 : 700 }
      }),
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
    }
  );
  const data = await result.json().catch(() => ({}));
  if (!result.ok) throw providerError(result.status);
  return (data.candidates || []).flatMap(candidate => candidate.content?.parts || [])
    .map(part => part.text || "").join("").trim();
}

async function callCloudGateway(apiKey, model, input, validate = false) {
  if (!CLOUD_GATEWAY_URL) {
    const error = new Error("Cloud gateway is not configured. Set CLOUD_GATEWAY_URL on the trusted gateway host.");
    error.statusCode = 503;
    throw error;
  }
  if (!CLOUD_GATEWAY_URL.startsWith("https://")) {
    const error = new Error("Cloud gateway must use HTTPS.");
    error.statusCode = 400;
    throw error;
  }
  const result = await fetch(CLOUD_GATEWAY_URL, {
    method: "POST",
    headers: {
      "Authorization": `Bearer ${apiKey}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify({
      model,
      messages: [{ role: "user", content: validate ? "Reply with OK." : input }],
      max_tokens: validate ? 16 : 700
    }),
    signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
  });
  const data = await result.json().catch(() => ({}));
  if (!result.ok) throw providerError(result.status);
  return data.choices?.[0]?.message?.content || data.output_text || "";
}

async function callProvider(provider, apiKey, model, input, validate = false) {
  if (provider === "openai") return callOpenAi(apiKey, model, input, validate);
  if (provider === "gemini") return callGemini(apiKey, model, input, validate);
  if (provider === "cloud") return callCloudGateway(apiKey, model, input, validate);
  const error = new Error("Unsupported provider. Choose openai, gemini, or cloud.");
  error.statusCode = 400;
  throw error;
}

const server = http.createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/health") {
    return sendJson(response, 200, {
      status: "ok",
      service: "1DS3J-hybrid-ai-bridge",
      providers: ["openai", "gemini", "cloud"],
      cloudGatewayConfigured: Boolean(CLOUD_GATEWAY_URL),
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
    const provider = typeof payload.provider === "string" ? payload.provider.trim().toLowerCase() : "openai";
    if (request.url === "/validate-key") {
      const apiKey = typeof payload.apiKey === "string" ? payload.apiKey.trim() : "";
      const model = typeof payload.model === "string" ? payload.model.trim() : "";
      if (!apiKey) return sendJson(response, 503, { error: "Save an API secret for the selected provider in 1DS3J Settings." });
      if (!model || model.length > 100) return sendJson(response, 400, { error: "Enter a valid model name." });
      await callProvider(provider, apiKey, model, "Reply with OK.", true);
      return sendJson(response, 200, { valid: true, provider });
    }

    const message = typeof payload.message === "string" ? payload.message.trim() : "";
    if (!message) return sendJson(response, 400, { error: "Message cannot be empty." });
    if (message.length > 4000) return sendJson(response, 413, { error: "Message is too long. Keep it under 4,000 characters." });

    const mode = ["auto", "manual", "all"].includes(payload.mode) ? payload.mode : "manual";
    const supplied = Array.isArray(payload.providers) ? payload.providers : [];
    const configured = supplied.filter(item =>
      item && ["openai", "gemini", "cloud"].includes(item.provider) &&
      typeof item.apiKey === "string" && item.apiKey.trim() &&
      typeof item.model === "string" && item.model.trim() && item.model.length <= 100
    );
    if (mode === "all") {
      if (configured.length === 0) return sendJson(response, 503, { error: "Save at least one provider key before using All mode." });
      const outcomes = await Promise.allSettled(configured.map(item =>
        callProvider(item.provider, item.apiKey.trim(), item.model.trim(), message, false)
      ));
      const results = outcomes.map((outcome, index) => ({
        provider: configured[index].provider,
        ok: outcome.status === "fulfilled" && Boolean(outcome.value),
        text: outcome.status === "fulfilled" ? outcome.value : "",
        error: outcome.status === "rejected" ? (outcome.reason?.message || "Provider request failed.") : ""
      }));
      const successful = results.filter(item => item.ok);
      if (!successful.length) return sendJson(response, 502, { error: results.map(item => item.provider + ": " + item.error).join("\\n") });
      const combined = successful.map(item => "[" + item.provider.toUpperCase() + "]\\n" + item.text).join("\\n\\n----------------\\n\\n");
      return sendJson(response, 200, { text: combined, mode, results });
    }

    let selected = configured.find(item => item.provider === provider);
    if (mode === "auto") {
      const codingTask = /\\b(code|coding|program|debug|kotlin|java|javascript|python|compile|error|build)\\b/i.test(message);
      const preference = codingTask ? ["openai", "cloud", "gemini"] : ["gemini", "openai", "cloud"];
      selected = preference.map(name => configured.find(item => item.provider === name)).find(Boolean);
    }
    if (!selected) {
      const apiKey = typeof payload.apiKey === "string" ? payload.apiKey.trim() : "";
      const model = typeof payload.model === "string" ? payload.model.trim() : "";
      if (!apiKey || !model) return sendJson(response, 503, { error: "No configured key found for this mode. Add provider keys in Settings." });
      selected = { provider, apiKey, model };
    }
    const text = await callProvider(selected.provider, selected.apiKey, selected.model, message, false);
    if (!text) return sendJson(response, 502, { error: "The AI provider returned no text response." });
    return sendJson(response, 200, { text, provider: selected.provider, mode });
  } catch (error) {
    return sendJson(response, error.statusCode || 502, {
      error: error.message || "Unexpected local bridge error."
    });
  }
});

server.listen(PORT, HOST, () => {
  console.log(`1DS3J hybrid AI bridge listening at http://${HOST}:${PORT}`);
});
