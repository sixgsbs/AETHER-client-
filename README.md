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

## Included in this build

- Independent Fabric client entrypoint and Right Shift GUI keybind.
- Dark GUI with Overview, Modules, HUD Editor, Friends, Waypoints and Settings pages.
- Responsive category tabs and module cards.
- Locally persisted module preference toggles (the listed gameplay modules are not yet implemented).
- Locally persisted violet/aqua accent selection.
- Local friends list with Minecraft username validation, duplicate prevention, add/remove, and a 256-entry limit.
- Local waypoint list with name validation, duplicate prevention, add/remove, and a 256-entry limit.
- Atomic local-data file replacement where the filesystem supports it.
- Draggable HUD preview widgets with saved editor positions.
- Local waypoint capture at the player's current block coordinates.
- GitHub Actions build workflow.

## Important feature status

This is still a foundation release, not a finished all-features Minecraft client.

- **Module cards:** currently save preferences only. The gameplay effects for Toggle Sprint, Fullbright, Zoom, Keystrokes, Armor Status, Coordinates, FPS Counter and Item Physics are not implemented yet. Enabling a card does not activate those effects.
- **HUD Editor:** draggable preview only. It is not yet a live in-game HUD overlay.
- **Friends:** entries are stored on this device only. There are no cross-player friend requests, online presence, or delivered private messages.
- **Waypoints:** saved coordinates are local to this Minecraft installation. There is no cross-player sharing or cloud sync.

Online social features require an authenticated Aether service, a secure backend, and a network protocol. They are not simulated by this client.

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

A successful workflow run is required before treating a build or release as verified. The release workflow publishes only after the Gradle test and build steps pass.

## Controls

- **Right Shift** — open or close the Aether GUI
- **Escape** — close the GUI

## Local files

- `config/aether-client.properties` — appearance, module preferences and HUD preview positions.
- `config/aether-data.properties` — local friends and waypoint data.

## Project layout

```text
src/main/java/dev/aether/client/
  AetherClient.java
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
