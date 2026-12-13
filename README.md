# AETHER

Small, client-side only Minecraft **1.21.11** Fabric mod for low-RAM Android devices.
No combat, movement or packet changes: it only changes what your own game draws.

- Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Java 21
- **Yarn mappings** (`1.21.11+build.6`)
- No extra config or UI library: Gson (already in Minecraft) plus a screen drawn with `DrawContext`
- No PNG icons or texture atlas: the crosshair indicator, the menu icons and the switches are drawn with `DrawContext.fill`

## Features and settings

| Feature | Settings | Default | What it does |
|---|---|---|---|
| NoGlow | `noGlow` | `true` | Stops glow outlines from drawing (`MinecraftClient.hasOutline`). |
| No fire | `noFire` | `false` | Stops the fire overlay from drawing over the first-person view. |
| No water overlay | `noWaterOverlay` | `false` | Stops the underwater tint from drawing. |
| No vignette | `noVignette` | `false` | Stops the dark corner vignette (and the world-border tint that uses the same layer). |
| No hurt tilt | `noHurtTilt` | `false` | Stops the camera roll when you take damage. |
| No nausea | `noNausea` | `false` | Stops the nausea overlay and its warp, and the portal overlay warp. |
| No block particles | `noBlockParticles` | `false` | Stops the block bits that fly out of a breaking block, and the dust bits when you hit a block. Saves some work on low-end phones. |
| No sleep overlay | `noSleepOverlay` | `false` | Stops the black fade while you sleep. The sleep timer still works. |
| No spyglass overlay | `noSpyglassOverlay` | `false` | Stops the scope tint while you look through a spyglass. The zoom still works. |
| No fog | `noFog` | `false` | Removes all fog: distance, water, lava, blindness and darkness. Takes effect on the next frame. |
| No shade | `noShade` | `false` | Removes the fixed darkening of block faces (top 1.0, sides 0.8 and 0.6, bottom 0.5), so every face has the same brightness. Light levels still apply. It is hooked in three places: the flat and smooth block renderer paths, the client world brightness that every face asks (Sodium asks the same place), and Sodium's world slice. The darkening is baked into each chunk mesh, so changing this setting rebuilds all chunk meshes at once, the same way F3+A does. |
| Motion blur | `motionBlur`, `motionBlurStrength` | `false`, `0.5` | Keeps the last finished world frame in a GPU texture of its own and draws it over the new frame at a low alpha, so fast turns leave a soft trail. Two textures take turns, so the blur never feeds on its own output and the trail is exactly one frame long. The copy is GPU to GPU and the textures have no CPU pixels. No shader pack and no server work. Strength: 0.1 to 0.9. If a device driver refuses the copy, the feature turns itself off with one log line instead of failing every frame. |
| Fullbright | `fullbright` | `true` | Clears the finished lightmap texture to white, so every light level reads as full bright. `options.txt` is not touched. Toggle key: `F`. |
| Crosshair indicator | `crosshairIndicator`, `crosshairTint`, `crosshairBrackets`, `crosshairCritColor`, `crosshairScale` | all `true` except crit | Redy Crosshair look: the crosshair turns red (`#FF0000`) while you aim at an entity you can attack, and four corner brackets frame it (white when there is no target). Critical hits can use blue (`#0080FF`). Every switch works alone. Crosshair size: 0.5 to 2.5, and it changes the crosshair and the brackets. |
| Shield fixes | `shieldFixes`, `shieldOffsetY`, `shieldOffsetZ` | `true`, `-1.0`, `0.0` | Moves the first-person shield so it covers less of the screen. One unit is 0.1 block. Moving an offset slider turns Shield Fixes on. |
| Totems | `totemScale`, `hideTotemParticles`, `hideTotemPop` | `0.6`, `false`, `false` | **Totem Size** scales the totem that floats up when a totem saves you (0.25 to 2.5, vanilla look is `1.0`; the slider is the first row of the Totems page). The page also hides the particle burst, or hides the floating totem itself. The size always applies; no master switch sits in front of it. |

Keys: **Right Shift** opens the settings screen, **F** toggles Fullbright.
On a phone, tap **AETHER Settings** in the pause menu. No keyboard is needed. The button sits at the bottom left corner of the pause menu.
The settings screen is a sidebar: five modules on the left (World, Screen, Crosshair, Hands, Totems), each with a colour, and the switches of the picked module on the right. A switch is a sliding track with a round knob; the whole row is the button, so a thumb can hit it. A value slider can be dragged from anywhere on its track and shows its number in a small tag. Long pages scroll with the mouse wheel, the coloured bar, or the two triangle arrows, so a touch screen can reach every row. Rows are drawn at an offset and never rebuilt, so scrolling costs no frames. Every value is clamped when it loads.

Config file: `.minecraft/config/aether.json`.

## Mixins

| Class | Target | Hook |
|---|---|---|
| `NoGlowMixin` | `MinecraftClient` | `hasOutline(Entity)` HEAD, cancellable |
| `OverlayTweaksMixin` | `InGameOverlayRenderer` | `renderFireOverlay(...)` and `renderUnderwaterOverlay(...)` HEAD, cancellable |
| `NoVignetteMixin` | `InGameHud` | `renderVignetteOverlay(...)` HEAD, cancellable |
| `NoNauseaMixin` | `InGameHud` | `renderPortalOverlay(...)` and `renderNauseaOverlay(...)` HEAD, cancellable |
| `NoHurtTiltMixin` | `GameRenderer` | `tiltViewWhenHurt(...)` HEAD, cancellable |
| `NoBlockParticlesMixin` | `ParticleManager` | `addParticle(Particle particle)` HEAD, drops `BlockDustParticle`; also drops the `ParticleTypes.BLOCK` effect |
| `HudTweaksMixin` | `InGameHud` | `render(...)` HEAD: motion blur frame blend; `renderSleepOverlay(...)` and `renderSpyglassOverlay(...)` HEAD, cancellable |
| `NoFogMixin` | `FogRenderer` | `getFogBuffer(...)` HEAD, returns the empty fog buffer |
| `NoShadeMixin` | `BlockModelRenderer` | `BakedQuad.shade()` in `renderQuadsFlat` and `renderQuadsSmooth`, answers `false`; `getBrightness` in `renderQuadsFlat` answers `1.0` |
| `NoShadeWorldMixin` | `ClientWorld` | `getBrightness(Direction, boolean)` HEAD, answers `1.0` |
| `SodiumShadeMixin` | Sodium `LevelSlice` (optional) | `getBrightness` HEAD, returns `1.0` |
| `FullbrightMixin` | `LightmapTextureManager` | `update(float)` TAIL: clear `glTexture` to white |
| `CrosshairIndicatorMixin` | `InGameHud` | `renderCrosshair(DrawContext, RenderTickCounter)` TAIL |
| `ShieldFixesMixin` | `HeldItemRenderer` | `renderFirstPersonItem(...)` after the first `MatrixStack.push()` |
| `TotemsTweaksMixin` | `InGameOverlayRenderer` | `renderFloatingItem(...)`: redirect `MatrixStack.scale(FFF)` for the size, HEAD cancellable for Hide Totem Pop |
| `TotemParticlesMixin` | `ParticleManager` | `addEmitter(...)` and `addParticle(ParticleEffect, ...)` HEAD, drops `ParticleTypes.TOTEM_OF_UNDYING` |

## Build

```bash
gradle build
```

The jar is `build/libs/aether-1.9.0.jar`. GitHub Actions builds the same jar on every push to `main`.

## License

MIT. See `LICENSE`.
