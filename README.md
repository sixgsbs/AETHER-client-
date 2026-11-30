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

## Current functionality

- Independent Fabric client entrypoint and Right Shift GUI keybind.
- Dark GUI with Overview, Modules, HUD Editor, Friends, Waypoints and Settings pages.
- Locally persisted module preferences and accent selection.
- **Toggle Sprint:** holds the vanilla sprint key while moving forward, when not sneaking or using an item.
- **Zoom:** hold C while the module is enabled to temporarily reduce FOV to 30 degrees; the previous FOV is restored on release.
- **Live HUD:** enabled Coordinates, FPS Counter, Keystrokes and Armor Status modules render in-game.
- Local friends list and local waypoint list with validation, duplicate prevention and remove actions.
- Draggable HUD preview widgets with saved editor positions.
- GitHub Actions build and CI workflows.

## Feature status — read before using

The Modules page lists both implemented and planned features. A switch for a planned feature only saves its preference; it does not make that feature work.

| Feature | Status |
|---|---|
| Toggle Sprint | Implemented (client-side vanilla sprint input) |
| Zoom | Implemented (hold C; module must be enabled) |
| Coordinates HUD | Implemented |
| FPS Counter HUD | Implemented |
| Keystrokes HUD | Implemented |
| Armor Status HUD | Implemented |
| Fullbright | Not implemented yet; a proper fullbright renderer hook is still needed |
| Item Physics | Not implemented yet; custom dropped-item rendering/physics is still needed |
| HUD Editor live layout | Preview only; not yet connected to live HUD positions |
| Local friends | Implemented locally on this device only |
| Online friends, requests and presence | Not implemented; requires a deployed authenticated service |
| Private friend-to-friend chat | Not implemented; requires a deployed authenticated messaging service |
| See which server a friend plays on | Not implemented; requires friend presence and server privacy controls |
| Shared waypoints | Not implemented; local waypoints are not synchronized |

Online social features are not simulated. A real release of those features requires an authenticated backend, account linking, authorization rules, secure message delivery, deployment, and privacy controls. No backend host or account credentials are configured in this repository.

## Build

Install JDK 21. The GitHub Actions workflow provisions Gradle 8.14.3 and runs:

```sh
gradle build --no-daemon
```

The remapped mod jar should be produced under `build/libs/`.

To launch a development client locally:

```sh
gradle runClient
```

## GitHub Actions

The repository includes automated workflows under `.github/workflows/`:

- `build.yml` — builds the Fabric client on pushes and pull requests and uploads the JAR artifact.
- `ci.yml` — runs `clean test build` with Java 21 and Gradle 8.14.3, verifies that JAR output exists, and uploads build artifacts.
- `security.yml` — runs CodeQL Java/Kotlin analysis and reviews dependency changes on pull requests.
- `release.yml` — builds and tests when a `v*` tag is pushed, then publishes the distributable JAR as a GitHub Release.

A successful workflow run is required before treating a build or release as verified.

## Controls

- **Right Shift** — open or close the Aether GUI
- **C** — hold to zoom while Zoom is enabled
- **Escape** — close the GUI

## Local files

- `config/aether-client.properties` — appearance, module preferences and HUD preview positions.
- `config/aether-data.properties` — local friends and waypoint data.

## Project layout

```text
src/main/java/dev/aether/client/
  AetherClient.java
  AetherHud.java
  AetherScreen.java
  config/AetherConfig.java
  data/AetherDataStore.java
  module/ClientModule.java
  module/ModuleManager.java
src/main/resources/
  fabric.mod.json
  assets/aether/lang/en_us.json
```

## License

MIT. See [LICENSE](LICENSE).
