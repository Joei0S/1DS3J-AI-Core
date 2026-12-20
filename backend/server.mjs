import http from "node:http";

const HOST = "127.0.0.1";
const PORT = Number(process.env.PORT || 8787);
const API_KEY = process.env.OPENAI_API_KEY;
const MODEL = process.env.OPENAI_MODEL;

const MAX_BODY_BYTES = 12 * 1024;
const WINDOW_MS = 60_000;
const MAX_REQUESTS_PER_WINDOW = 12;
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
      throw new Error("Request is too large.");
    }
  }
  return JSON.parse(body);
}

function extractOutputText(data) {
  for (const item of data.output || []) {
    if (item.type !== "message") continue;
    for (const part of item.content || []) {
      if (part.type === "output_text" && typeof part.text === "string") {
        return part.text;
      }
    }
  }
  return "";
}

const server = http.createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/health") {
    return sendJson(response, 200, {
      status: "ok",
      service: "1DS3J-local-ai-bridge",
      configured: Boolean(API_KEY && MODEL)
    });
  }

  if (request.method !== "POST" || request.url !== "/chat") {
    return sendJson(response, 404, { error: "Route not found." });
  }

  if (!API_KEY || !MODEL) {
    return sendJson(response, 503, {
      error: "The local AI bridge needs its server-side OpenAI configuration."
    });
  }

  const clientAddress = request.socket.remoteAddress || "local";
  if (!allowedByLocalLimit(clientAddress)) {
    return sendJson(response, 429, { error: "Please wait before sending another message." });
  }

  try {
    const payload = await readJson(request);
    const message = typeof payload.message === "string" ? payload.message.trim() : "";
    if (!message) return sendJson(response, 400, { error: "Message cannot be empty." });
    if (message.length > 4000) {
      return sendJson(response, 413, { error: "Message is too long. Keep it under 4,000 characters." });
    }

    const apiResponse = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: MODEL,
        instructions: "You are the language model behind 1DS3J, a helpful personal AI assistant. Be clear, honest, respectful, and concise. Do not claim to control the user's device or perform actions that were not actually executed.",
        input: message,
        store: false
      })
    });

    const responseData = await apiResponse.json().catch(() => ({}));
    if (!apiResponse.ok) {
      const safeMessage = responseData.error?.message || "The AI provider could not complete the request.";
      return sendJson(response, apiResponse.status, { error: safeMessage });
    }

    const text = extractOutputText(responseData);
    if (!text) return sendJson(response, 502, { error: "The AI provider returned no text response." });
    return sendJson(response, 200, { text });
  } catch (error) {
    const message = error instanceof SyntaxError
      ? "Request body must be valid JSON."
      : error.message || "Unexpected local bridge error.";
    return sendJson(response, 400, { error: message });
  }
});

server.listen(PORT, HOST, () => {
  console.log(`1DS3J local AI bridge listening at http://${HOST}:${PORT}`);
});
