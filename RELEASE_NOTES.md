# 1.0.29 NOVA

A full health check of the app.

- Security: your sign-in tokens are now excluded from Android backups and device transfers, and the app no longer allows unencrypted (http) connections.
- Settings: every switch now has a fitting icon instead of reused play and gear icons.
- New: Share button in the player card to send a stream link to friends.
- Faster and quieter: debug logging (including a log line on every screen redraw) now only runs in debug builds.
- Added automated tests for number formatting so future updates can't break it silently.
