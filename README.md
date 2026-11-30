# Aether Client

**Your game. Your community. Your style.**

Current version: `0.1.4`

Aether is an independent Minecraft Java client project. It is separate from NovaClient and does not modify it.

## Target toolchain

| Component | Version |
|---|---|
| Minecraft | 1.21.11 |
| Java | 21 |
| Fabric Loader | 0.18.1 |
| Fabric API | 0.141.6+1.21.11 |
| Yarn | 1.21.11+build.6 |
| Fabric Loom | 1.13.6 |
| Gradle | 8.14.3 |

## Client functionality

- Right Shift opens the Aether GUI.
- Dark GUI pages: Overview, Modules, HUD Editor, Account, Friends, Chat, Waypoints and Settings.
- Module preferences and appearance settings persist locally.
- **Toggle Sprint:** automatically sprints while moving forward when normal sprint conditions permit.
- **Zoom:** hold C while enabled to reduce FOV to 30 degrees; previous FOV is restored when released.
- **Fullbright:** raises the client gamma while enabled and restores the previous gamma when disabled.
- **Item Physics:** applies client-side bounce and horizontal friction to nearby dropped item entities. This is a visual client-side effect, not server-authoritative item simulation.
- **Live HUD:** Coordinates, FPS Counter, Keystrokes and Armor Status render in-game.
- Local friends and waypoint entries remain available offline.
- The HUD Editor currently provides a draggable saved preview; its positions are not yet connected to each live HUD widget.

## Online social features

The client now includes an Account page and asynchronous API integration for the Aether Social Server:

- Account registration and login.
- Friend requests, incoming request acceptance, online/offline presence and friend removal.
- Optional server-name visibility. It is OFF by default and can be enabled under Settings → Social Privacy.
- Private messages between accepted friends.
- Cloud waypoint upload, listing and sharing with accepted friends.
- Removing a friend also revokes waypoint shares between those accounts.

**Important:** the backend source is included under `backend/`, but no public Aether server has been deployed or configured. Online features will work only after you or a host deploys the service and enters its HTTPS URL on the Account page. The default URL is `http://127.0.0.1:8765` for local testing. Do not send account credentials over public plain HTTP.

## Run the social server

Requires Java 21. See [backend/README.md](backend/README.md).

```sh
cd backend
gradle installDist
AETHER_HOST=127.0.0.1 AETHER_PORT=8765 gradle run
```

For friends connecting from different networks, deploy the server on a host with a public HTTPS endpoint, persistent storage and appropriate firewall/rate limits. The service uses SQLite. Session tokens are memory-only and are cleared when the server restarts. You can start the container with `docker compose up -d --build` from the repository root.

## Build the Minecraft client

Install JDK 21. The GitHub Actions workflows provision Gradle 8.14.3.

```sh
gradle clean build --no-daemon
```

The remapped mod jar should be produced under `build/libs/`.

To launch a development client locally:

```sh
gradle runClient
```

## GitHub Actions

- `build.yml` — builds the Fabric client and uploads the mod JAR.
- `ci.yml` — runs tests/build and verifies JAR output.
- `backend.yml` — builds and packages the self-hosted social server.
- `security.yml` — CodeQL Java/Kotlin analysis and dependency review on pull requests.
- `release.yml` — builds and publishes the mod JAR when a `v*` tag is pushed.

A successful workflow run is required before treating a build or release as verified.

## Controls

- **Right Shift** — open or close the Aether GUI.
- **C** — hold to zoom while Zoom is enabled.
- **Account** — configure your social server URL, register, sign in or sign out.
- **Friends** — add local names or send online friend requests; click incoming requests to accept.
- **Chat** — load and send private messages to accepted friends.
- **Waypoints** — save locally and, when signed in, upload to your account; enter a friend username to share a cloud waypoint.
- **Settings → Social Privacy** — opt in to sharing the server name with accepted friends.

## Local files

- `config/aether-client.properties` — appearance, module preferences, HUD preview positions, social endpoint and server-visibility preference.
- `config/aether-data.properties` — local friends and waypoint data.
- Social login tokens are kept in memory for the current game session, not written to the local config.

## Project layout

```text
src/main/java/dev/aether/client/
  AetherClient.java
  AetherHud.java
  AetherScreen.java
  config/AetherConfig.java
  data/AetherDataStore.java
  module/
  social/AetherSocialClient.java
backend/
  src/main/java/dev/aether/server/AetherSocialServer.java
  Dockerfile
  README.md
```

## License

MIT. See [LICENSE](LICENSE).
