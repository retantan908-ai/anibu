# Anibu Android

Android native Java project for the Anibu anime catalog and community app.

## Current foundation

- Native Android Java application (no Kotlin).
- Dark purple interface with Home, Explore, central feature shortcut, Chat, and Profile navigation.
- Catalog index request: `GET /anime/stream/list`.
- Genre list: `GET /anime/stream/genres`.
- Anime by genre: `GET /anime/stream/genres/:slug/:page`.
- Anime detail and episode metadata: `GET /anime/stream/anime/:slug`.
- Local search over catalog data already loaded.
- Genre filter omits explicit adult categories from this teen-oriented build.
- Poster image loading and basic network error states.

## Streaming and account status

The player is intentionally not connected to third-party stream URLs in this foundation. Streaming can only be enabled for providers that authorize third-party playback and supply a documented integration method. The app does not collect, embed, or transmit browser cookies.

Firebase login, user IDs, clan backend, Anicoin ledger, creator marketplace, and admin authorization are not configured yet. They require a Firebase project and secure backend rules before being enabled.

## Build APK

GitHub Actions builds a debug APK on each push to `main`.

1. Open the repository's **Actions** tab.
2. Open **Build Anibu APK**.
3. Download the `anibu-debug-apk` artifact after the workflow succeeds.

## API base URL

The current API base URL is set in `ApiClient.java` to:

`https://www.sankavollerei.web.id`

The API host and response schema may change; check the API documentation before release.
