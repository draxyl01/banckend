const http = require("node:http");

const PORT = Number(process.env.PORT || 3000);
const PHONE_TOKEN = process.env.PHONE_TOKEN || "";
const NETLIFY_ORIGIN = (process.env.NETLIFY_ORIGIN || "").replace(/\/$/, "");

const ALLOWED_EVENTS = new Set([
  "PHONE_CONNECTED",
  "PHONE_DISCONNECTED",
  "NFC_READY",
  "NFC_DISABLED",
  "CARD_DETECTED"
]);

let latest = { event: "PHONE_DISCONNECTED", at: Date.now() };

function send(res, status, data, extraHeaders = {}) {
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    ...extraHeaders
  });
  res.end(JSON.stringify(data));
}

function corsHeaders(req) {
  const origin = req.headers.origin || "";
  const headers = { "Vary": "Origin" };
  if (NETLIFY_ORIGIN && origin === NETLIFY_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = NETLIFY_ORIGIN;
    headers["Access-Control-Allow-Methods"] = "GET, POST, OPTIONS";
    headers["Access-Control-Allow-Headers"] = "Content-Type, Authorization";
  }
  return headers;
}

const server = http.createServer((req, res) => {
  const headers = corsHeaders(req);
  const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);

  if (req.method === "OPTIONS") {
    res.writeHead(204, headers);
    return res.end();
  }

  if (req.method === "GET" && url.pathname === "/") {
    return send(res, 200, { service: "NEXUS NFC status relay", ok: true }, headers);
  }

  if (req.method === "GET" && url.pathname === "/api/status") {
    return send(res, 200, latest, headers);
  }

  if (req.method === "POST" && url.pathname === "/api/event") {
    if (!PHONE_TOKEN || req.headers.authorization !== `Bearer ${PHONE_TOKEN}`) {
      return send(res, 401, { error: "Unauthorized" }, headers);
    }

    let body = "";
    req.on("data", chunk => {
      body += chunk;
      if (body.length > 2048) {
        req.destroy();
      }
    });

    req.on("end", () => {
      let parsed;
      try {
        parsed = JSON.parse(body || "{}");
      } catch {
        return send(res, 400, { error: "Invalid JSON" }, headers);
      }

      // Accept exactly one allow-listed event string. Ignore every other field.
      if (!parsed || typeof parsed.event !== "string" || !ALLOWED_EVENTS.has(parsed.event)) {
        return send(res, 400, { error: "Unsupported event" }, headers);
      }

      latest = { event: parsed.event, at: Date.now() };
      return send(res, 200, { ok: true, event: latest.event, at: latest.at }, headers);
    });
    return;
  }

  return send(res, 404, { error: "Not found" }, headers);
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`NEXUS NFC relay listening on ${PORT}`);
});
