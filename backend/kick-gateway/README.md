# KICK Lite OAuth Gateway

A small Cloudflare Worker that does the "Log in with Kick" steps that need the client secret, so the secret never ships inside the APK.

## How a login works (4 steps)

1. **App → Worker** `POST /oauth/pkce`: the app registers its random `state` and PKCE `code_verifier`.
2. **Browser → Worker → Kick** `GET /oauth/start`: the Worker sends the user to `https://id.kick.com/oauth/authorize` (PKCE method `S256`).
3. **Kick → Worker** `GET /oauth/callback`: the Worker checks `state`, trades the code for tokens at `https://id.kick.com/oauth/token` (server-side, with the secret and the original verifier), stores them for 90 seconds under a one-time code, and shows a "Returning to Kick Lite" page that opens `kicklite://oauth/callback`.
4. **App → Worker** `POST /oauth/exchange`: the app trades the one-time code for the token.

Other routes: `GET /health`, `POST /oauth/refresh`, `POST /oauth/revoke`, and `/api/*` (authenticated proxy to `https://api.kick.com`).

## Settings the Worker needs

| Name | Where it lives | Secret? |
| --- | --- | --- |
| `KICK_CLIENT_ID` | `wrangler.toml` `[vars]` | No (public, also inside the app) |
| `KICK_REDIRECT_URI` | `wrangler.toml` `[vars]` | No |
| `KICK_CLIENT_SECRET` | Cloudflare dashboard, as a **Secret** | **Yes. Never put it in GitHub, chat or screenshots** |
| `OAUTH_SESSIONS` | KV binding in `wrangler.toml` | No |

`KICK_REDIRECT_URI` is `https://kick.boy82102.workers.dev/oauth/callback`. The same text must be saved, character for character, as the Redirect URL of your app at <https://kick.com/settings/developer>.

## One-time setup

1. **Kick developer page** (needs 2FA on your Kick account): open your app, set Redirect URL to the value above, and check the Client ID matches `KICK_CLIENT_ID` in `wrangler.toml`.
2. **Deploy the Worker.** Commit these files to `main` (Cloudflare builds it automatically), or from `backend/kick-gateway` run `npx wrangler deploy`.
3. **Add the secret.** Cloudflare dashboard → Workers & Pages → **kick** → Settings → Variables and Secrets → Add → Type **Secret**, name `KICK_CLIENT_SECRET`, paste the secret from the Kick developer page → Deploy.

## Check that it works

1. Open `https://kick.boy82102.workers.dev/health`. You want `"ready_for_login": true` and an empty `missing_settings` list. It never shows secret values.
2. In the app: Settings → Kick account → **Log in with Kick**. The message under the button shows each stage or a clear error.
3. After approving on Kick you should see "Returning to Kick Lite…" and then the app says "Signed in with Kick."

## If it fails

Cloudflare dashboard → **kick** → Observability → Logs. Each line names a step (`pkce_registered`, `redirect_to_kick`, `token_exchange_failed`, ...). Codes, tokens and secrets are never logged. The browser error pages name the step too ("Step 3 of 4 · token exchange").
