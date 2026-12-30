# Daily Watch

Daily Watch is a client-only Fabric mod for Minecraft Java 26.4. Put a vanilla clock in your offhand and it becomes a small wristwatch: a thin gold case, a narrow leather strap, and two hands that follow world time.

The clock stays a normal clock everywhere else: main hand, hotbar, inventory, item frames, dropped items. No new items, recipes, keybinds, or server mods. You can join a vanilla or Fabric server without anyone else installing Daily Watch.

## What you see

- **First person:** the offhand clock is replaced by the watch on that wrist. The off arm is drawn so the watch can sit on it. Idle bob, walking sway, swinging, and the equip animation stay attached to the arm.
- **Third person:** if *you* have Daily Watch, you see the watch on your own wrist in F5, and on other players who have a clock in the offhand. Those other players do not need the mod. A viewer without Daily Watch still sees the vanilla clock in the offhand.
- **Dominant hand:** right-handed players wear the watch on the left wrist; left-handed players wear it on the right wrist.
- **Time:** tick 0 is 6:00 AM, tick 6000 is noon, tick 18000 is midnight. The analog face is a 12-hour clock. Day time is wrapped with modulo 24000.
- **Broken clocks:** in dimensions where the vanilla clock does not work, the hands spin. 26.4 decides that in `assets/minecraft/items/clock.json`: the overworld uses daytime, and every other dimension uses the random fallback. Daily Watch uses the same dimension check.
- **Evening glow:** when vanilla first allows sleeping, the ivory face pulses twice in a soft lavender for about 3 seconds, then fades back. Hands stay readable.
- **Morning glow:** when sunlight first becomes strong enough for an exposed zombie under open sky to burn, the face pulses twice in warm gold, then fades back.
- These glows fire once per transition. Joining a world or changing dimension does not fire them. They stay off wherever the clock hands spin.

## Install

1. Install Minecraft Java 26.4 (or 26.4.1), Fabric Loader 0.20.1 or newer, and Fabric API for 26.4.
2. Use Java 25.
3. Put `dailywatch-1.0.0.jar` in your `mods` folder.
4. Hold a clock in the offhand.

This jar is built against Minecraft 26.4 and Fabric API 0.170.1+26.4.1. The same jar loads and renders on Minecraft 26.4.1 with Fabric Loader 0.20.1 and Fabric API 0.170.1+26.4.1.

## Build

```bash
./gradlew build
```

The mod jar is `build/libs/dailywatch-1.0.0.jar`.

Unit tests for the time-to-hand math and the glow transition rules:

```bash
./gradlew test
```

Client screenshots, when a display and OpenGL/EGL are available:

```bash
./gradlew runClientGameTest
```

Punchy 3.2d first-person checks used a normal `./gradlew runClient` on a virtual display, with Punchy in the mods folder. Fabric's client gametest option restore crashes when Punchy is present (`InputConstants.getKey` with a null key name), so that path was not used for the Punchy screenshots.

On this development machine the vanilla client failed to create a GLX window because the display has no sRGB framebuffer visual. The client starts if SDL is forced onto EGL (`SDL_VIDEO_FORCE_EGL=1`). That is a local test workaround, not something players need.

## Design notes

The watch is a delicate vintage ladies' wristwatch built from Minecraft cuboids. The face is about 30% smaller than the first version, the case is thin, and the strap is one skin pixel wide. Detail comes from the geometry: a simple bezel, short lugs, a tiny crown, twelve small markers, and separate hour and minute hands raised above the dial.

The texture is a 16×16 atlas of flat color clusters, close to player-skin pixel density, using warm gold, ivory, and brown.

Geometry is authored in pixels and scaled by 1/16, matching player arms. Wide arms are 4 pixels across; slim arms are 3. The strap grows a little when the sleeve layer is shown, and a little more over a chestplate so the band sits outside the armor.

First person puts the dial on the camera-facing side of the forearm, because the vanilla first-person arm pose turns the outer wrist edge-on. The resting tilt is stored in the model file so the face stays readable without covering the crosshair. Third person puts the dial on the outer wrist so other players can see it from the side.

## Resource packs

The classic watch is data, so a pack can restyle it without changing the mod:

- Model: `assets/dailywatch/watch/classic.json`
- Texture: the path named by that file's `texture` field, currently `assets/dailywatch/textures/watch.png`

The JSON lists the case cuboids, strap size, markers, both hands, the pivot, and the first-person tilt, yaw, and roll. The renderer still fits the strap to the arm and rotates the hands from world time. A pack that replaces the JSON or the texture is enough for another watch style.

An optional `glow` object may set `evening` and `morning` RGB colours, either as 0–255 or 0–1 triples. Packs that omit `glow` still get the default lavender and gold. No extra texture is required.

## Hooks

Minecraft 26.4 draws the world from extracted render state, then submits features. These hooks were taken from the 26.4 client sources, not from older item-in-hand renderers.

| Hook | Why |
| --- | --- |
| Mixin `FirstPersonHandsAndItemsRenderer.submitArmWithItem` at HEAD, cancellable | Only the offhand clock is replaced. Main hand, maps, and every other item stay vanilla. |
| Invoker `FirstPersonHandsAndItemsRenderer.submitPlayerArm` | Vanilla does not draw the off arm while an item is held. The empty-arm path already applies bob, sway, swing, and equip height. |
| Fabric `LivingEntityRenderLayerRegistrationCallback` adding `WristWatchLayer` | Third-person players are drawn by `AvatarRenderer`. A layer runs after the arm is posed, so the watch follows walking, sneaking, and swinging. |
| Mixin `AvatarRenderer.extractRenderState` at TAIL | If the offhand clock would use the "holding an item" arm pose, switch that arm to the empty pose so the wrist is not stuck in a hold. Two-handed poses are left alone. |
| Mixin `PlayerItemInHandLayer.submitArmWithItem` at HEAD, cancellable | Hides the third-person offhand clock mesh so the watch is not drawn on top of a held clock. |

`fabric.mod.json` sets `"environment": "client"`. Nothing here runs on a dedicated server.

## Punchy

Punchy 3.2d (`punchy-3.2d-fabric-26.4-26.4.1.jar`) replaces first-person arms and cancels `submitArmWithItem`, so the vanilla Daily Watch mixin never runs while Punchy owns the hand.

Daily Watch talks to Punchy only through the public `PunchyApi`:

- `drawOnArm` draws the watch on the posed off arm.
- `drawItem` returns true for the offhand clock so Punchy does not also draw the held clock.
- The vanilla mixin yields when `PunchyApi.handOwner(false)` says Punchy owns the offhand.

Punchy is a compile-only dependency and is not bundled. If Punchy leaves a hand to Minecraft, the vanilla path still draws the watch.

## Glow thresholds in Minecraft 26.4

These values were read from the mapped 26.4 sources in this project's Loom cache, not from older wiki tick lists.

**Sleeping becomes available**

- Beds ask `AbstractBedBlock.getBedRule`, which reads `EnvironmentAttributes.BED_RULE`.
- Overworld dimension data in `DimensionTypes.bootstrap` sets that to `BedRule.CAN_SLEEP_WHEN_DARK`.
- `ServerPlayer.startSleepInBed` calls `BedRule.canSleep(level)`.
- `BedRule.Rule.WHEN_DARK` calls `Level.isDarkOutside()`.
- `Level.isDarkOutside()` is true when the dimension does not have fixed time and `Level.isBrightOutside()` is false.
- `Level.isBrightOutside()` is `skyDarken < 4`.
- `Level.updateSkyBrightness()` sets `skyDarken = (int)(15.0F - SKY_LIGHT_LEVEL)`.
- The overworld day timeline `Timelines.OVERWORLD_DAY` multiplies `SKY_LIGHT_LEVEL` from 15 toward 4. In clear weather that crosses `skyDarken` 3 → 4 at day tick **12523**. Rain and thunder blend sky light toward 4, so sleep can become available earlier; the watch follows the live `BedRule`, not a hardcoded tick.

**Exposed zombies begin burning**

- `Mob.aiStep` burns entities in `EntityTypeTags.BURN_IN_DAYLIGHT`, which includes `minecraft:zombie`.
- `Mob.isSunBurnTick` requires `EnvironmentAttributes.MONSTERS_BURN`, `getLightLevelDependentMagicValue() > 0.5F`, no water/rain/powder snow, and `canSeeSky`.
- `Timelines.OVERWORLD_DAY` sets `MONSTERS_BURN` true from tick **23460** until tick **12542**.
- Brightness comes from `LevelReader.getLightLevelDependentMagicValue`: `v = raw/15`, `curved = v/(4-3v)`, then lerp with dimension ambient light. Overworld ambient light is 0.
- Under open sky, raw brightness is `15 - skyDarken`. At raw 12 the float curve is just above 0.5, so the `> 0.5F` check passes. That happens when `skyDarken` falls from 4 to 3, at day tick **23478** in clear weather. Tick 23460 is when the burn flag turns on, but sunlight is not yet strong enough.

The watch samples those live vanilla checks. The tick numbers above are the clear-overworld results of that logic.

## Verified

- `./gradlew build` and the clock-angle and glow-transition unit tests.
- First-person evening lavender glow at tick 12523, morning gold glow at tick 23478, and the ivory face after the evening pulse faded. Hands stayed readable. Captured with `./gradlew runClientGameTest` on Minecraft 26.4.
- Client launch on Minecraft 26.4 with Fabric Loader 0.20.1 and Fabric API 0.170.1+26.4.1.
- The installable `dailywatch-1.0.0.jar` loads on Minecraft 26.4.1 with the same loader and Fabric API, and the offhand watch renders in first person and third person.
- First-person offhand watch for right-handed and left-handed play, including a normal forward look.
- Wide Steve arms and slim Alex arms, on both 26.4 and 26.4.1. The strap follows the 4-pixel and 3-pixel arm widths.
- Main-hand clock still renders as the vanilla clock item.
- Noon (tick 6000): both hands at 12. 7:00 PM (tick 13000): hour hand toward 7, minute hand at 12.
- Third-person back and front views show the smaller watch on the left wrist and no held offhand clock.
- The classic model loads from `dailywatch:watch/classic.json` during the client resource reload.
- Punchy 3.2d on Minecraft 26.4: Daily Watch registers its PunchyApi hooks, the watch stays on the offhand wrist in first person for right-handed and left-handed play, including idle and mid-swing, and the floating offhand clock is hidden.

## Not verified

- Punchy 3.2d on Minecraft 26.4.1. Punchy's jar lists 26.4 and 26.4.1; the Punchy screenshots were taken on 26.4.
- Nether or End spinning hands in a live world. The dimension check matches `clock.json`, but those dimensions were not entered in the screenshot run.
- Iris, Sodium, shader packs, and other first-person animation mods besides the Punchy API hook.
- Multiplayer with a second player. Third person was checked on the local player in F5, which uses the same `AvatarRenderer` path other players use.
- Armor, invisibility, and elytra beyond the inflate and skip rules in the renderer.
- Fabric client gametest with Punchy installed. That harness crashes in its own option restore before the world starts. The Punchy screenshots came from a normal development client instead.
- Complementary Unbound / Euphoria Patcher bloom around the emissive face pass. The glow uses vanilla `entityTranslucentEmissive`; shader packs were not run here.
- Glow in third person, with Punchy, and after a live thunderstorm sleep window. The same renderer and `BedRule` path are used, but those views were not screenshot in this pass.

## License

CC0-1.0. The vanilla clock item and Minecraft itself are not part of this mod.
