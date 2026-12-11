interface Env {
  KICK_CLIENT_ID: string;
  KICK_CLIENT_SECRET: string;
  KICK_REDIRECT_URI?: string;
  OAUTH_SESSIONS: KVNamespace;
}

const KICK_AUTH = "https://id.kick.com/oauth/authorize";
const KICK_TOKEN = "https://id.kick.com/oauth/token";
const KICK_API = "https://api.kick.com";
const APP_SCHEME_CALLBACK = "kicklite://oauth/callback";
const SCOPES = "user:read channel:read chat:write events:subscribe kicks:read";

// ---------- small helpers ----------

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" }
  });
}

function randomCode(): string {
  const bytes = new Uint8Array(32);
  crypto.getRandomValues(bytes);
  return btoa(String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=/g, "");
}

function escapeHtml(value: string): string {
  return value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

/** Writes one line to the Worker logs. Never pass codes, tokens, secrets or the state value here. */
function log(step: string, extra: Record<string, unknown> = {}): void {
  console.log(JSON.stringify({ step, ...extra }));
}

function redirectUriFor(env: Env, requestUrl: URL): string {
  return env.KICK_REDIRECT_URI?.trim() || new URL("/oauth/callback", requestUrl.origin).toString();
}

/** Names (never values) of settings the login flow needs but cannot find. */
function missingLoginConfig(env: Env): string[] {
  const missing: string[] = [];
  if (!env.KICK_CLIENT_ID?.trim()) missing.push("KICK_CLIENT_ID");
  if (!env.KICK_CLIENT_SECRET?.trim()) missing.push("KICK_CLIENT_SECRET");
  if (!env.OAUTH_SESSIONS) missing.push("OAUTH_SESSIONS (KV binding)");
  return missing;
}

function htmlPage(title: string, body: string, status = 200, nonce?: string): Response {
  const csp = nonce
    ? `default-src 'none'; style-src 'unsafe-inline'; script-src 'nonce-${nonce}'`
    : "default-src 'none'; style-src 'unsafe-inline'";
  const html = `<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>${escapeHtml(title)}</title>
<style>
body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;background:#0d1512;color:#e6ede2;font-family:system-ui,sans-serif}
main{max-width:420px;margin:24px;padding:28px;border-radius:28px;background:#17221e}
h1{font-size:22px;margin:0 0 12px}p{line-height:1.5;color:#b4c1ae;margin:8px 0}
code{background:#21302b;padding:2px 6px;border-radius:6px;color:#e6ede2;word-break:break-all}
a.btn{display:inline-block;margin-top:16px;padding:14px 22px;border-radius:999px;background:#dce6d5;color:#0d1512;font-weight:700;text-decoration:none}
.step{font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#7fa089}
</style></head><body><main>${body}</main></body></html>`;
  return new Response(html, {
    status,
    headers: {
      "content-type": "text/html; charset=utf-8",
      "cache-control": "no-store",
      "referrer-policy": "no-referrer",
      "x-content-type-options": "nosniff",
      "content-security-policy": csp
    }
  });
}

function errorPage(step: string, message: string, detail?: string, status = 400): Response {
  const detailHtml = detail ? `<p>Details: <code>${escapeHtml(detail.slice(0, 300))}</code></p>` : "";
  return htmlPage("Kick Lite sign-in problem", `
<p class="step">${escapeHtml(step)}</p>
<h1>Sign-in did not finish</h1>
<p>${escapeHtml(message)}</p>${detailHtml}
<p>Go back to Kick Lite and try again. If it keeps failing, note the step name above.</p>`, status);
}

/** Sends the user back to the app. A tappable button is included because browsers can block automatic jumps to app links. */
function returnToAppPage(params: Record<string, string>): Response {
  const link = new URL(APP_SCHEME_CALLBACK);
  for (const [key, value] of Object.entries(params)) link.searchParams.set(key, value);
  const target = link.toString();
  const nonce = randomCode();
  const safeTarget = JSON.stringify(target).replace(/</g, "\\u003c");
  return htmlPage("Returning to Kick Lite", `
<p class="step">Step 4 of 4</p>
<h1>Returning to Kick Lite…</h1>
<p>If the app does not open by itself, tap the button.</p>
<a class="btn" href="${escapeHtml(target)}">Open Kick Lite</a>
<script nonce="${nonce}">setTimeout(function(){window.location.href=${safeTarget};},350);</script>`, 200, nonce);
}

// ---------- Kick app token (public API proxy) ----------

async function getAppAccessToken(env: Env): Promise<string> {
  const cacheKey = "app:access_token";
  const cached = await env.OAUTH_SESSIONS.get(cacheKey);
  if (cached) return cached;
  if (missingLoginConfig(env).length > 0) throw new Error("Public API gateway is not configured");

  const body = new URLSearchParams({
    client_id: env.KICK_CLIENT_ID,
    client_secret: env.KICK_CLIENT_SECRET,
    grant_type: "client_credentials"
  });
  const response = await fetch(KICK_TOKEN, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body
  });
  if (!response.ok) {
    const details = (await response.text()).slice(0, 300);
    throw new Error(`Kick app-token request failed (HTTP ${response.status}): ${details}`);
  }

  const data = await response.json() as { access_token?: unknown; expires_in?: unknown };
  if (typeof data.access_token !== "string" || !data.access_token) {
    throw new Error("Kick app-token response did not contain an access token");
  }
  const expiresIn = typeof data.expires_in === "number" ? data.expires_in : Number(data.expires_in) || 3600;
  const ttl = Math.max(60, Math.min(86400, Math.floor(expiresIn) - 60));
  await env.OAUTH_SESSIONS.put(cacheKey, data.access_token, { expirationTtl: ttl });
  return data.access_token;
}

// ---------- routes ----------

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);

    // Health check. Shows WHICH settings exist (never their values) so you can test setup from a browser.
    if (url.pathname === "/health") {
      const missing = missingLoginConfig(env);
      let kvWorks = false;
      if (env.OAUTH_SESSIONS) {
        try {
          await env.OAUTH_SESSIONS.list({ limit: 1 });
          kvWorks = true;
        } catch {
          kvWorks = false;
        }
      }
      return json({
        ok: true,
        service: "kick-lite-oauth-gateway",
        ready_for_login: missing.length === 0 && kvWorks,
        missing_settings: missing,
        kv_binding_works: kvWorks,
        redirect_uri_in_use: redirectUriFor(env, url)
      });
    }

    // Step 1 (app -> Worker): the app stores its PKCE verifier here, keyed by the random state value.
    if (url.pathname === "/oauth/pkce" && request.method === "POST") {
      const missing = missingLoginConfig(env);
      if (missing.length > 0) {
        log("pkce_register_blocked", { missing });
        return json({ error: "OAuth gateway is not fully configured", missing }, 503);
      }
      const payload = await request.json().catch(() => null) as { state?: string; code_verifier?: string } | null;
      if (!payload?.state || !payload.code_verifier) {
        return json({ error: "state and code_verifier are required" }, 400);
      }
      if (!/^[A-Za-z0-9_-]{20,128}$/.test(payload.state) ||
          !/^[A-Za-z0-9_-]{43,128}$/.test(payload.code_verifier)) {
        return json({ error: "Invalid state or code_verifier format" }, 400);
      }
      await env.OAUTH_SESSIONS.put(`pkce:${payload.state}`, payload.code_verifier, { expirationTtl: 600 });
      log("pkce_registered");
      return json({ ok: true });
    }

    // Step 2 (browser -> Worker -> Kick): send the user to Kick's authorization page.
    if (url.pathname === "/oauth/start") {
      const missing = missingLoginConfig(env);
      if (missing.length > 0) {
        log("start_blocked", { missing });
        return errorPage("Step 2 of 4 · start", "The sign-in service is missing some settings.", `Missing: ${missing.join(", ")}`, 503);
      }
      const state = url.searchParams.get("state");
      const codeChallenge = url.searchParams.get("code_challenge");
      if (!state || !codeChallenge) {
        return errorPage("Step 2 of 4 · start", "The sign-in link is missing information. Start again from the app.");
      }
      if (!/^[A-Za-z0-9_-]{20,128}$/.test(state) || !/^[A-Za-z0-9_-]{43,128}$/.test(codeChallenge)) {
        return errorPage("Step 2 of 4 · start", "The sign-in link has an invalid format. Start again from the app.");
      }
      // The verifier must have been registered by the app first; otherwise the callback could never finish.
      const registered = await env.OAUTH_SESSIONS.get(`pkce:${state}`);
      if (!registered) {
        log("start_no_pkce");
        return errorPage("Step 2 of 4 · start", "This sign-in attempt was not registered or has expired. Start again from the app.");
      }

      const auth = new URL(KICK_AUTH);
      auth.searchParams.set("response_type", "code");
      auth.searchParams.set("client_id", env.KICK_CLIENT_ID.trim());
      auth.searchParams.set("redirect_uri", redirectUriFor(env, url));
      auth.searchParams.set("scope", SCOPES);
      auth.searchParams.set("code_challenge", codeChallenge);
      auth.searchParams.set("code_challenge_method", "S256");
      auth.searchParams.set("state", state);
      log("redirect_to_kick");
      return Response.redirect(auth.toString(), 302);
    }

    // Step 3 (Kick -> Worker): Kick sends the user back here with ?code=...&state=...
    if (url.pathname === "/oauth/callback") {
      const code = url.searchParams.get("code");
      const state = url.searchParams.get("state");
      const providerError = url.searchParams.get("error");

      if (providerError) {
        log("callback_provider_error", { error: providerError.slice(0, 80) });
        const params: Record<string, string> = { error: providerError.slice(0, 80) };
        if (state) params.state = state;
        const description = url.searchParams.get("error_description");
        if (description) params.error_description = description.slice(0, 300);
        if (state) await env.OAUTH_SESSIONS.delete(`pkce:${state}`);
        return returnToAppPage(params);
      }
      if (!code || !state) {
        log("callback_missing_params", { has_code: Boolean(code), has_state: Boolean(state) });
        return errorPage("Step 3 of 4 · callback", "Kick did not send back the expected sign-in details. Start again from the app.");
      }
      const missing = missingLoginConfig(env);
      if (missing.length > 0) {
        return errorPage("Step 3 of 4 · callback", "The sign-in service is missing some settings.", `Missing: ${missing.join(", ")}`, 503);
      }

      const pkceKey = `pkce:${state}`;
      const verifier = await env.OAUTH_SESSIONS.get(pkceKey);
      if (!verifier) {
        log("callback_unknown_state");
        return errorPage("Step 3 of 4 · state check", "This sign-in attempt is unknown or expired (it is valid for 10 minutes). Start again from the app.");
      }
      // A state value may only be used once.
      await env.OAUTH_SESSIONS.delete(pkceKey);

      const body = new URLSearchParams({
        code,
        client_id: env.KICK_CLIENT_ID.trim(),
        client_secret: env.KICK_CLIENT_SECRET.trim(),
        redirect_uri: redirectUriFor(env, url),
        grant_type: "authorization_code",
        code_verifier: verifier
      });
      let tokenResponse: Response;
      try {
        tokenResponse = await fetch(KICK_TOKEN, {
          method: "POST",
          headers: { "content-type": "application/x-www-form-urlencoded" },
          body
        });
      } catch {
        log("token_exchange_unreachable");
        return errorPage("Step 3 of 4 · token exchange", "The sign-in service could not reach Kick. Try again in a moment.", undefined, 502);
      }

      if (!tokenResponse.ok) {
        const raw = await tokenResponse.text();
        let kickError = `HTTP ${tokenResponse.status}`;
        try {
          const parsed = JSON.parse(raw) as { error?: unknown; error_description?: unknown; message?: unknown };
          const parts = [parsed.error, parsed.error_description, parsed.message]
            .filter((x): x is string => typeof x === "string" && x.length > 0);
          if (parts.length > 0) kickError += `: ${parts.join(" - ")}`;
        } catch {
          // Body was not JSON; keep the status code only.
        }
        log("token_exchange_failed", { status: tokenResponse.status, kick_error: kickError.slice(0, 200) });
        return errorPage(
          "Step 3 of 4 · token exchange",
          "Kick rejected the sign-in code. Common causes: the Redirect URL in the Kick developer settings does not match exactly, or the client ID/secret is wrong.",
          kickError,
          502
        );
      }

      const token = await tokenResponse.json().catch(() => null) as Record<string, unknown> | null;
      if (!token || typeof token.access_token !== "string" || !token.access_token) {
        log("token_exchange_no_access_token");
        return errorPage("Step 3 of 4 · token exchange", "Kick answered, but without an access token.", undefined, 502);
      }

      // Hand the app a one-time, 90-second exchange code. The real token is never put in a URL.
      const exchangeCode = randomCode();
      await env.OAUTH_SESSIONS.put(`token:${exchangeCode}`, JSON.stringify({ state, token }), { expirationTtl: 90 });
      log("token_exchange_ok");
      return returnToAppPage({ code: exchangeCode, state });
    }

    // Step 4 (app -> Worker): the app trades the one-time code for the token.
    if (url.pathname === "/oauth/exchange" && request.method === "POST") {
      if (!env.OAUTH_SESSIONS) return json({ error: "OAuth gateway is not fully configured" }, 503);
      const payload = await request.json().catch(() => null) as { code?: string; state?: string } | null;
      if (!payload?.code || !payload.state) return json({ error: "code and state are required" }, 400);
      const key = `token:${payload.code}`;
      const raw = await env.OAUTH_SESSIONS.get(key);
      if (!raw) return json({ error: "Exchange code expired or already used. Please sign in again." }, 400);

      let record: { state?: string; token?: Record<string, unknown> };
      try {
        record = JSON.parse(raw) as { state?: string; token?: Record<string, unknown> };
      } catch {
        await env.OAUTH_SESSIONS.delete(key);
        return json({ error: "Invalid exchange session. Please sign in again." }, 400);
      }
      if (!record.state || record.state !== payload.state || !record.token) {
        return json({ error: "OAuth state mismatch. Please sign in again." }, 400);
      }

      await env.OAUTH_SESSIONS.delete(key);
      log("app_exchange_ok");
      return json(record.token);
    }

    // Trade a refresh token for a fresh access token (needs the client secret, so it happens here).
    if (url.pathname === "/oauth/refresh" && request.method === "POST") {
      const missing = missingLoginConfig(env);
      if (missing.length > 0) return json({ error: "OAuth gateway is not fully configured", missing }, 503);
      const payload = await request.json().catch(() => null) as { refresh_token?: string } | null;
      const refreshToken = payload?.refresh_token;
      if (typeof refreshToken !== "string" || refreshToken.length < 10 || refreshToken.length > 4096) {
        return json({ error: "refresh_token is required" }, 400);
      }
      let upstream: Response;
      try {
        upstream = await fetch(KICK_TOKEN, {
          method: "POST",
          headers: { "content-type": "application/x-www-form-urlencoded" },
          body: new URLSearchParams({
            grant_type: "refresh_token",
            refresh_token: refreshToken,
            client_id: env.KICK_CLIENT_ID.trim(),
            client_secret: env.KICK_CLIENT_SECRET.trim()
          })
        });
      } catch {
        log("refresh_unreachable");
        return json({ error: "Could not reach Kick" }, 502);
      }
      if (!upstream.ok) {
        log("refresh_failed", { status: upstream.status });
        // 401 tells the app the session is really over and the user must sign in again.
        return json({ error: "refresh_failed", kick_status: upstream.status },
          upstream.status === 400 || upstream.status === 401 ? 401 : 502);
      }
      const refreshed = await upstream.json().catch(() => null) as Record<string, unknown> | null;
      if (!refreshed || typeof refreshed.access_token !== "string") {
        return json({ error: "Kick answered without an access token" }, 502);
      }
      log("refresh_ok");
      return json(refreshed);
    }

    if (url.pathname === "/oauth/revoke" && request.method === "POST") {
      const auth = request.headers.get("authorization");
      if (!auth) return json({ error: "authorization required" }, 401);
      const token = auth.replace(/^Bearer\s+/i, "");
      const revokeUrl = new URL("https://id.kick.com/oauth/revoke");
      revokeUrl.searchParams.set("token", token);
      revokeUrl.searchParams.set("token_hint_type", "access_token");
      const response = await fetch(revokeUrl, { method: "POST" });
      return new Response(await response.text(), {
        status: response.status,
        headers: { "cache-control": "no-store" }
      });
    }

    // Authenticated proxy to Kick's public API (unchanged behaviour).
    if (url.pathname.startsWith("/api/")) {
      let auth = request.headers.get("authorization");
      if (!auth) {
        try {
          auth = `Bearer ${await getAppAccessToken(env)}`;
        } catch (error) {
          return json({
            error: "Could not authorize the public KICK API request",
            details: error instanceof Error ? error.message : "Unknown token error"
          }, 502);
        }
      }
      const upstreamPath = url.pathname.substring("/api".length);
      const upstream = new URL(KICK_API + upstreamPath + url.search);
      const headers = new Headers(request.headers);
      headers.set("authorization", auth);
      if (!headers.has("origin")) headers.set("origin", "https://kick.com");
      if (!headers.has("referer")) headers.set("referer", "https://kick.com/");
      headers.delete("host");
      const response = await fetch(upstream, {
        method: request.method,
        headers,
        body: request.method === "GET" || request.method === "HEAD" ? undefined : request.body
      });
      const out = new Response(response.body, response);
      out.headers.set("cache-control", "no-store");
      return out;
    }

    return json({ error: "not found" }, 404);
  }
};
