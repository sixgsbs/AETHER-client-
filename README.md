# Aether Utility

A lightweight, client-side Fabric mod for **Minecraft 1.21.11**.

## Design goals

- One small mod instead of several separate utility mods.
- No required Fabric API, Mod Menu, Cloth Config, or other third-party runtime mod.
- Java 21 and Fabric Loader only.
- Settings stored in `.minecraft/config/aether-utility.properties`.
- Features are independently configurable.

## Planned feature set

| Feature | Status | Intended behavior |
|---|---|---|
| NoGlow | First implementation | Hides entity glowing outlines; press **N** to toggle |
| Optimized Fullbright | Planned | Optional fullbright rendering mode; must be profiled before claiming performance gains |
| Shield Fixes | Planned | Correct blocking display timing and missing shield feedback sounds |
| Totem Tweaks | Planned | Configurable pop size, duration, rotation, and equip animation |
| Hurt-Cam Control | Planned | Adjustable camera shake strength |
| Crosshair Indicator / RedyCrosshair | **Removed** | Not included in this project |

## Build

Requires JDK 21 and Gradle 8.14+.

```sh
gradle build
```

The remapped mod jar is produced in `build/libs/`.

## Current implementation notes

The initial implementation includes the config file and NoGlow mixin. The other settings are stored as groundwork only; they are **not active yet**. They will be implemented one at a time and checked against Minecraft 1.21.11 before being marked complete.

## License

This project is an independent implementation. It does not bundle code or assets from the referenced mods.
