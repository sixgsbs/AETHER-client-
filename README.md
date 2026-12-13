# AETHER

Small, client-side only Minecraft **1.21.11** Fabric mod for low-RAM Android devices.
No combat, movement or packet changes: it only changes what your own game draws.

- Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Java 21
- **Yarn mappings** (`1.21.11+build.6`), so all mixin targets use Yarn names
- No extra config or UI library: Gson (already in Minecraft) plus vanilla `ButtonWidget` / `SliderWidget`
- No PNG icons or texture atlas: the crosshair indicator is drawn with `DrawContext.fill`

## Features

| Feature | Config name | Default | What it does |
|---|---|---|---|
| NoGlow | `noGlow` | `true` | Stops glow outlines from drawing (`MinecraftClient.hasOutline`). |
| Fullbright | `fullbright` | `true` | Hands the lightmap a gamma of `1.0` in memory. `options.txt` is not touched. Toggle key: `F`. |
| Crosshair indicator | `crosshairIndicator` | `true` | Four small ticks around the crosshair when you aim at a living entity. Green when the attack is charged. No objects per frame. |
| Shield fixes | `shieldFixes`, `shieldOffsetY` | `true`, `0.0` | Moves the first-person shield so it covers less of the screen. |
| Totems tweaks | `totemsTweaks`, `totemScale`, `hideTotemParticles` | `true`, `1.0`, `false` | Scales the totem pop animation and can hide the particle burst. |

Keys: **Right Shift** opens the settings screen, **F** toggles Fullbright.
The settings screen never opens from `Screen.removed()`, and never while `world` or
`networkHandler` is null.

Config file: `.minecraft/config/aether.json`.

## Mixins

| Class | Target | Hook |
|---|---|---|
| `NoGlowMixin` | `MinecraftClient` | `hasOutline(Entity)` HEAD, cancellable |
| `FullbrightMixin` | `LightmapTextureManager` | `update(float)`: redirect the gamma `SimpleOption.getValue()` |
| `CrosshairIndicatorMixin` | `InGameHud` | `renderCrosshair(DrawContext, RenderTickCounter)` TAIL |
| `ShieldFixesMixin` | `HeldItemRenderer` | `renderFirstPersonItem(...)` after the first `MatrixStack.push()` |
| `TotemsTweaksMixin` | `InGameOverlayRenderer` | `renderFloatingItem(...)`: redirect `MatrixStack.scale(FFF)` |
| `TotemParticlesMixin` | `ParticleManager` | `addParticle(ParticleEffect, ...)` HEAD, cancellable |

## Build

```bash
gradle build
```

The jar is `build/libs/aether-1.0.0.jar`. GitHub Actions builds the same jar on every push to `main`.
