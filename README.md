<div align="center">

<img src="docs/logo.png" width="120" alt="Kick Lite logo" />

# Kick Lite

**A fast, native Android client for Kick — built with Jetpack Compose, Material 3 Expressive and Media3.**

[![Latest release](https://img.shields.io/github/v/release/qp76/kick?color=53fc18&label=release)](https://github.com/qp76/kick/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/qp76/kick/total?color=53fc18)](https://github.com/qp76/kick/releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-53fc18)](LICENSE)
![Android](https://img.shields.io/badge/Android-8.0%2B-53fc18)

<a href="docs/banner.png"><img src="docs/banner.png" alt="Kick Lite" width="100%" /></a>

</div>

## 🌟 About the project

Kick Lite is a lightweight, good-looking way to watch Kick on Android. It talks to Kick's **official public API**, keeps every secret on a small server-side gateway, and wraps everything in a smooth dark-green interface with fluid motion.

## ✨ Key features

### 📺 Watching
- **Live previews:** a muted live preview plays right on Home, like the official app.
- **Player:** quality picker inside an HD button, a tappable LIVE pill that jumps to the live edge, swipe for brightness and volume, picture-in-picture, background play and a 16:9 portrait layout with a rounded chat panel.
- **Ambient glow:** a soft glow behind the player coloured from the stream itself.
- **Chat:** live chat with Kick emotes, usernames in colour and role badges (broadcaster, moderator, VIP, OG, founder, verified, subscriber, gifters, staff).

### 🎨 Interface
- **Hold-and-slide navigation:** press and hold the floating pill, slide to a tab and let go. A label bubble follows your finger.
- **Account drop-down:** tap your avatar on Home to pull down a menu with your channel, profile, settings and updates.
- **Glass blur:** translucent menus and navigation bar, and the page blurs behind the account menu. Strength is adjustable.
- **Themes:** Material You, colour presets, pure black, interface size slider.
- **Effects:** falling snowflakes, sakura petals or shining stars behind the content, plus a particle launch animation.
- **Customize:** choose which tabs and Home buttons you want to see.

### 🔔 Updates
- **In-app updater:** new versions are announced with a notification and installed from inside the app.

## 📥 Download & installation

Grab `app-release.apk` from the [latest release](https://github.com/qp76/kick/releases/latest) and install it. Android will ask you to allow installs from your browser or file manager the first time.

> Every build is currently signed with a CI-generated key, so installing a new version over an old one may require uninstalling first until a fixed signing key is set up.

### Building from source
See [docs/SETUP.md](docs/SETUP.md) for the OAuth gateway (Cloudflare Worker), Codemagic and GitHub Actions setup.

```bash
./gradlew assembleRelease
```

The repository intentionally contains no signing keys, client secrets or tokens.

## 🏛️ Architecture & tech stack
- **UI:** Jetpack Compose, Material 3 Expressive, custom `designsystem` module (`Kds*` components, motion tokens).
- **Playback:** Media3 ExoPlayer with HLS, shared `PlayerManager`, PiP and background service.
- **Data:** Retrofit + Gson, Kick Public API, Coil for images, Hilt for dependency injection.
- **Auth:** OAuth 2.1 with PKCE. The client secret never leaves the Cloudflare Worker in `backend/kick-gateway`.
- **Updates:** GitHub Releases API, WorkManager notifications and a FileProvider install flow.

## 💡 Contributing

Issues and pull requests are welcome. Please keep secrets out of commits.

### 👥 Contributors

| | |
|---|---|
| <a href="https://github.com/qp76"><img src="https://github.com/qp76.png" width="72" alt="qp76" /></a><br />**Nord ([@qp76](https://github.com/qp76))**<br />Creator, product direction and testing | <img src="docs/logo.png" width="72" alt="Claude" /><br />**Claude (Anthropic)**<br />AI pair programmer — design and code, co-author of the commits |

## 🤝 Acknowledgments
- **[YumaPlayer](https://github.com/MuwMx/YumaPlayer)** by MuwMix — the particle launch animation engine is adapted from it (GPL-3.0). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- **[Kick](https://kick.com)** — public API and platform.

## ⚖️ License & disclaimer

Kick Lite is released under the **GNU General Public License v3.0** (see [LICENSE](LICENSE)), the same license as the YumaPlayer code it builds on.

Kick Lite is an unofficial, community project. It is not affiliated with, endorsed by or sponsored by Kick.
