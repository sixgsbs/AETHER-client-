# AETHER

Small, client-side only Minecraft **1.21.11** Fabric mod for low-RAM Android devices.
No combat, movement or packet changes: it only changes what your own game draws.

- Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Java 21
- **Yarn mappings** (`1.21.11+build.6`)
- No extra config or UI library: Gson (already in Minecraft) plus vanilla `ButtonWidget` / `SliderWidget`
- No PNG icons or texture atlas: the crosshair indicator is drawn with `DrawContext.fill`

## Features and settings

| Feature | Settings | Default | What it does |
|---|---|---|---|
| NoGlow | `noGlow` | `true` | Stops glow outlines from drawing (`MinecraftClient.hasOutline`). |
| No fire | `noFire` | `false` | Stops the fire overlay from drawing over the first-person view. |
| No water overlay | `noWaterOverlay` | `false` | Stops the underwater tint from drawing. |
| No vignette | `noVignette` | `false` | Stops the dark corner vignette (and the world-border tint that uses the same layer). |
| No hurt tilt | `noHurtTilt` | `false` | Stops the camera roll when you take damage. |
| No nausea | `noNausea` | `false` | Stops the nausea screen warp and the portal overlay warp. |
| No block particles | `noBlockParticles` | `false` | Stops the block bits that fly out of a breaking block. Saves some work on low-end phones. |
| Fullbright | `fullbright` | `true` | Clears the finished lightmap texture to white, so every light level reads as full bright. `options.txt` is not touched. Toggle key: `F`. |
| Crosshair indicator | `crosshairIndicator`, `crosshairTint`, `crosshairBrackets`, `crosshairCritColor`, `crosshairScale` | all `true` except crit | Redy Crosshair look: the crosshair turns red (`#FF0000`) and four corner brackets frame it while you aim at an entity you can attack. Critical hits can use blue (`#0080FF`). Size: 0.5 to 2.5. |
| Shield fixes | `shieldFixes`, `shieldOffsetY`, `shieldOffsetZ` | `true`, `-1.0`, `0.0` | Moves the first-person shield so it covers less of the screen. One unit is 0.1 block. |
| Totems tweaks | `totemsTweaks`, `totemScale`, `hideTotemParticles` | `true`, `0.6`, `false` | Scales the totem pop animation (vanilla look is `1.0`) and can hide the particle burst. |

Keys: **Right Shift** opens the settings screen, **F** toggles Fullbright.
The settings screen scrolls, so it fits small phone screens. Every value is clamped when it loads.

Config file: `.minecraft/config/aether.json`.

## Mixins

| Class | Target | Hook |
|---|---|---|
| `NoGlowMixin` | `MinecraftClient` | `hasOutline(Entity)` HEAD, cancellable |
| `OverlayTweaksMixin` | `InGameOverlayRenderer` | `renderFireOverlay(...)` and `renderUnderwaterOverlay(...)` HEAD, cancellable |
| `NoVignetteMixin` | `InGameHud` | `renderVignetteOverlay(...)` HEAD, cancellable |
| `NoNauseaMixin` | `InGameHud` | `renderPortalOverlay(...)` and `renderNauseaOverlay(...)` HEAD, cancellable |
| `NoHurtTiltMixin` | `GameRenderer` | `tiltViewWhenHurt(...)` HEAD, cancellable |
| `NoBlockParticlesMixin` | `ParticleManager` | `addParticle(ParticleEffect, ...)` HEAD, drops `ParticleTypes.BLOCK` |
| `FullbrightMixin` | `LightmapTextureManager` | `update(float)` TAIL: clear `glTexture` to white |
| `CrosshairIndicatorMixin` | `InGameHud` | `renderCrosshair(DrawContext, RenderTickCounter)` TAIL |
| `ShieldFixesMixin` | `HeldItemRenderer` | `renderFirstPersonItem(...)` after the first `MatrixStack.push()` |
| `TotemsTweaksMixin` | `InGameOverlayRenderer` | `renderFloatingItem(...)`: redirect `MatrixStack.scale(FFF)` |
| `TotemParticlesMixin` | `ParticleManager` | `addParticle(ParticleEffect, ...)` HEAD, cancellable |

## Build

```bash
gradle build
```

The jar is `build/libs/aether-1.4.0.jar`. GitHub Actions builds the same jar on every push to `main`.

## License

MIT. See `LICENSE`.
