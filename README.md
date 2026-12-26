# Artifacts [![CurseForge](https://img.shields.io/curseforge/dt/312353?label=CurseForge&color=F16436&style=flat&logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/artifacts) [![Modrinth](https://img.shields.io/modrinth/dt/artifacts?color=00AF5C&label=Modrinth&style=flat)](https://modrinth.com/mod/artifacts) [![](https://discordapp.com/api/guilds/298798089068609537/widget.png?style=shield)](https://discord.gg/87pXJadaRr)
Artifacts is a minecraft mod that adds various powerful items which can be found through exploration.
More information can be found on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/artifacts), [Modrinth](https://modrinth.com/mod/artifacts), or the [wiki](https://github.com/ochotonida/artifacts/wiki) here on GitHub.

## NeoForge 1.21.1 Performance & Bugfix Fork (`13.2.5.1`)

This repository is an MIT-licensed fork of [`ochotonida/artifacts`](https://github.com/ochotonida/artifacts) (branch `1.21.1`, commit `efed5652`) focused on **NeoForge 1.21.1** drop-in compatibility (`modId = "artifacts"`, `version = "13.2.5.1"`). All original rights and attribution belong to `ochotonida` under [LICENSE.txt](LICENSE.txt).

### Artifact Invalidation Fixes
- **Toggle tooltip & state visibility**: Fixed inverted client-side check in `ItemStackMixin` (`!player.level().isClientSide()` → `player.level().isClientSide()`), and added clear `[Disabled]` / `[已关闭]` tooltip text with keybind/wheel hints (`en_us` / `zh_cn`).
- **Keybind & radial-wheel input**: Updated `ToggleKeyHandlers` and `SwimInAirInputHooks` to handle both `isDown()` and single-tick `consumeClick()`, guarded `ToggleKeyHandlers` against null player/connection when disconnected, and preserved dedicated Helium Flamingo key activation even when unbound (e.g. EZActions radial wheel).
- **Curios 9.6.0 & attribute lifecycle**: Respected `ICurioStacksHandler#getActiveStates()` in `CuriosSlotProvider`, added `WearableArtifactCurio#onUnequip` to prevent leaked modifiers on slot shrink (`loseStacks`), restricted `AttributeModifiers#wornTick` to server side with duplicate-active checks, and added `ArtifactAttributeReconciler` (using `AttributeMapAccessor` to cover both syncable and non-syncable vanilla attributes such as `ATTACK_DAMAGE`, `ATTACK_KNOCKBACK`, and `KNOCKBACK_RESISTANCE`) on login, respawn, and dimension change.
- **State machine fixes**: Added server/disabled/cooldown/cosmetic guards in `FluidCollision#wornTick`, fixed `SwimData` divide-by-zero (`flightDuration == 0`), `NaN`/`Infinity` recovery, and mid-air unequip lockups, and fixed the `EquipmentMobEffects#onUnequip` duration-unit bug (`getDuration(1)` was multiplied by `20` twice).

### Performance & Network Optimizations
- **Server-side ticking cache**: Added `ArtifactTickCache` to avoid 5× per-tick full equipment/Curios scans, with instant invalidation on equipment/Curio/toggle events and 20-tick re-verification.
- **Short-circuiting & reduced allocations**: Added `anyMatchEquipment` / `forEachEquipment` fast paths, batched armor change cache refreshes in `LivingEntityMixin#handleEquipmentChanges`, skipped client-side/non-ore/non-creeper work in hooks (`BlockDropsEvent`, `onKittySlippersLivingUpdate`, `CureEffects`, `EquipmentMobEffects`, `PostDamageEffects`, `DynamicAttributeModifier`, `MagnetismMobEffect`).
- **Mixin hot-path caches**: Per-`Item` tooltip component fast guard in `ItemStackMixin` + `TooltipHelper`, per-`EntityType` `EntityEquipmentLootCache` and zero-chance early return in `NaturalSpawnerMixin`, `GameRendererMixin` (skips disabled goggles) and `CuriosRenderingHandler` caches keyed with `(id, identityHashCode, tickCount)`, `CooldownOverlayRenderer` empty-map guard, and `pocketpiston` idle entity early return.
- **Networking & thread safety**: Added `SyncItemConfigsPacket` (registered as `optional()` on NeoForge with `hasChannel` fallback to `UpdateItemConfigPacket` for bidirectional `13.2.5` compatibility), made `ConfigValue#value` `volatile`, marshaled `ItemConfigs#onConfigChanged` to the server thread, batched `DoubleJumpPacket` particles into a single packet with server-side `DoubleJumpStateTracker` (reset on `handleMovePlayer` ground updates and water/elytra/riding/flying), and optimized `SurfaceFlatnessFilter`, `CeilingHeightFilter`, `CampsiteFeature`, and `MimicEntity`.

### Build Instructions
- **Requirements**: JDK 21 (standalone NeoForge ModDevGradle `2.0.141`, Gradle wrapper included).
- **Compile-only local dependencies**: Place the following jars into `libs/` before building:
  - `curios-neoforge-9.6.0-1.21.1.jar`
  - `cloth-config-15.0.140-neoforge.jar`
  - `lootr-neoforge-1.21.1-1.11.38.128.jar`
- Build with `./gradlew build` (note: `expandability-neoforge-12.0.0.jar` is resolved via Maven/jarJar and embedded in the output jar).

