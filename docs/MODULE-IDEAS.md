# Module idea catalogue & composition recipes

> Version-locked to this checkout (Minecraft `26.3`, Fabric `0.161.0+26.3`, Java `25`). This is a **design reference**, not a roadmap and not a claim that runtime code was changed. Companion to [`ARCHITECTURE.md`](ARCHITECTURE.md) (framework/lifecycle) and [`MODULES.md`](MODULES.md) (all 85 registered modules).

Every idea below is filtered through one rule: **this client is single-player only**. Multiplayer desync ideas are kept only where they are useful as local test/demo harnesses; packet-lag and server-validation machinery is deliberately not a primary building block.

---

## 0. How to use this file

1. Find an idea in the index (§4) or a mechanism in the recipe list (§3).
2. Pick an archetype from §2 — almost every module here is one of ten shapes.
3. Copy the closest existing module named in the idea's **Build from** line.
4. Apply the guardrails in §1 (registration, priorities, cleanup, ownership).
5. Add a mixin only if the idea needs to intercept vanilla code before/after a specific call. If it does, add the class to `saturnclient.client.mixins.json` and remember `defaultRequire: 1` pins it to 26.3.

Difficulty key: **S** = no mixin, mostly settings + existing APIs. **M** = state machine or one careful mixin. **L** = several mixins/renderer changes or fragile vanilla internals.

---

## 1. Guardrails for this codebase

### 1.1 Best single-player building blocks

Use freely:

- `SaturnClient.EVENTS`, `PreTickEvent`, `InputEvent`, `AttackEvent`, `PostAttackEvent`, `InteractionEvent`, `TargetRefreshEvent`, `TickBoundaryEvent`, `OverlayRenderEvent`, `ModuleToggleEvent`.
- `SaturnClient.ROTATIONS` + `RotationSettings` + `RotationRaycast` + `RotationUtils`.
- `SlotSelection`, `InventoryUtils`, `AttributeSwap`, `BlockInteractionController`, `BlockPlacement`, `PlacedFluidTracker`.
- `FallPrediction`, `ProjectileTrajectory`, `BlockCollisions`, `HeldThrow`, `WeaponShot`, `WebCatchPrediction`.
- `MeleeDamageEstimate`, `AnchorDamage`, `CriticalHitTiming`, `FakePlayerModule` / `FakePlayerEntity`.
- `Renderer2D`, `SdfPipeline`, `TexturePipeline`, `TextRenderer`, `BlurRenderer`, `HudPlacement`, `HudOrder`, `ThemeColors`, animation helpers.
- GUI shell: `FcScreen`, `FcCatalog`, `FcModule`, `FcSetting`, `FcMenuState`, `FcAssets`, `FcInk`, `FcType`, `FcPipelines` — use the live registry adapters, never an inert demo catalog.
- `ConfigManager` (automatic), `GameTime.nanos()`, `SecondsSetting` / `MillisecondsSetting` / `HeartsSetting`, `Setting.reset()` for restore-default actions.

Avoid as foundations:

- `BacktrackModule`, `FakeLagModule`, `KnockbackDelayModule`, `VelocityModule`, `AntiBotModule`, `AntiResourcePackModule`, `OptimizerModule` socket tuning, `GrimItemUse`, hurt-sync logic. They solve server-desync problems that do not exist in SP. They are fine to study as state-machine examples, not to extend.

### 1.2 Registration and config contract

- Create `src/main/java/dev/saturnclient/systems/modules/<category>/XModule.java`, extend `Module`, call `super("X", "description", Category.X)`.
- Omitting `Category` silently gives `Category.RENDER` (`Module`'s two-arg constructor) — pass it explicitly.
- Names are unique case-insensitively; `ModuleManager.register()` silently ignores duplicates.
- Register in `ModuleManager.init()` at the position that gives the desired GUI/tick order. Pre-construct into a local variable if another module needs `SaturnClient.MODULES.get(XModule.class)`.
- Settings, enabled flag, bind, bind mode and HUD placement are persisted automatically as `<name>.json`; `ActionSetting` is not persisted. Renaming a class needs a legacy remap in `ConfigManager.load()`.
- **All modules start disabled.** Never assume autosave has enabled you during `onEnable()`.
- Give every module a real `description()` one-liner: the client menu displays it verbatim in the detail panel. Keep Saturn Client branding and bind the GUI to live modules/settings; do not import FC27's `catalog.json` or replace the opener with a second mod/screen.

### 1.3 Event priority bands already in use

Lower runs first. Pick a free band instead of colliding with an existing owner.

| Band | Owner / purpose |
| --- | --- |
| `-100` | `AutoExpModule` throw rotation |
| `-3 … -1` | `GrimSpeed`, `Omnisprint`, `Spinbot` movement rotations |
| `1 … 3` | `Aimbot`, `Killaura`, `AutoMace`, `BowBot` aim |
| `4 … 7` | placement auras, trap, safe-block layers |
| `9 … 10` | `Clutch`, pearl/wind-throw sequences |
| `10 … 60` | input injection and attack reactions (`SprintReset` input 10 / attack 60) |
| `1000`, `Integer.MAX_VALUE` | `Freecam`, `AutoTotem` input suppression |
| `140` | `SlotSelection.resetForInventory` |
| `230` | bind handling |

Rule of thumb: aim requests use low numbers; input rewrites use 10–80; bind/config/GUI handlers use high numbers.

### 1.4 Rotation priority bands

Highest wins; equal priority is first-wins. `RotationSettings.request(client, target, priority)` is the normal entry point, `holdLocalRotation(client)` is used during interactions, and `SaturnClient.ROTATIONS.apply(client)` is only called directly in input-time cases like `OmnisprintModule`.

| Priority | Owner |
| --- | --- |
| `-100` | `AutoExp` |
| `-3` | `GrimSpeed` |
| `-2` | `Omnisprint` |
| `-1` | `Spinbot` |
| `1` | `Aimbot` / `Killaura` |
| `2` | `AutoMace` |
| `3` | `BowBot`, default `BlockInteractionController` |
| `4` | `AnchorAura` / `CrystalAura` |
| `5–7` | trap / safety / cart layers |
| `6` | `DiveMace`, `ElytraBoost` glide |
| `9` | `Clutch` |
| `10` | pearl family |
| `1000` | `Freecam` |

New aim modules should pick a band next to their natural family and document it. A new generic aim assist would use `1`; a new throw helper would use `10`; a new defensive placer would use `5–7`.

### 1.5 Ownership and cleanup contract

This is the part most likely to break when composing existing modules.

- If you swap an item: `SlotSelection.begin(this, inventory)` → `select` → `syncCarriedItem(client)` → always `SlotSelection.complete(this, restoreSlot)` in `onDisable()` and on every abort path. Check `SlotSelection.isOwned()` / `owns(this, inventory)` before touching the selected slot.
- If you request rotation: clear it. `BlockInteractionController.disable()` calls `SaturnClient.ROTATIONS.clear()`; standalone modules should call `clear()` in `onDisable()` if they own a rotation with no other owner.
- If you hold input: restore the original `Input` on every branch. `InputEvent.input(...)` is mutable.
- If you are `alwaysListening()`, every handler must start with `if (!isEnabled()) return;`.
- If you store `Minecraft`, `LocalPlayer`, `ClientLevel`, `BlockPos`, entity ids or tick windows: validate world/player identity on every tick and clear on `onDisable()`, disconnect, world change and death. `KeyThrowModule.valid()` and `DiveMaceModule` recovery are the reference patterns.
- Use `Gameplay.canAct(client)` / `focused(client)` before attacks, uses, rotations or input injection.
- Use `GameTime.nanos()` for scaled delays; raw `tickCount` is fine for vanilla-synchronous windows but is not affected by `TimerModule`.
- `BlockInteractionController.active()` already requires: player/level/gameMode present, alive, not spectator, not using an item, hands free, window focused, and the player inventory open. Reuse it rather than re-deriving guards.

### 1.6 Mixin style

Prefer this order:

1. Can an event do it? (`InputEvent`, `AttackEvent`, `TickBoundaryEvent`, `OverlayRenderEvent`).
2. Can an existing accessor/invoker do it? (`MinecraftAttackInvoker`, `MinecraftRightClickAccess`, `MultiPlayerGameModeInvoker`, `EntityRemovalInvoker`, etc.).
3. Only then add a mixin, and gate through `SaturnClient.MODULES.get(XModule.class).method(...)` where the module self-checks `isEnabled()`.

Known fragile targets in 26.3: `MinecraftCombatInputMixin` ordinal 0, `FirstPersonHandViewMixin` pose ordinal 0, `DeltaTracker.Timer`, `ClientClockManager$ClientClockInstance`, `PacketProcessor$ListenerAndPacket`, `intValue=4` in `startUseItem`, `1.5`/`0.1` firework constants, `@Final` packet fields, and any unused accessor that no compiler consumer will catch. Recheck mappings if one of these must change.

---

## 2. Module archetypes (copy one of these)

### A. Simple tick module — **S**

Use when a decision can be made once per client tick with no event interception.

```java
public final class XModule extends Module {
    private final RaycastSetting raycast = addSetting(new RaycastSetting());

    public XModule() { super("X", "does X", Category.PLAYER); }

    @Override
    public void tick(Minecraft client) {
        if (!Gameplay.canAct(client)) return;
        // find state → decide → call a shared utility
    }
}
```

Examples: `SpinbotModule`, `AutoExpModule`, `AutoMlgModule`, `TimerModule`-driven helpers. Pitfall: `tick()` runs after vanilla tick, so it cannot alter this tick's input — use `InputEvent` for that.

### B. Event-driven module — **S/M**

Use for reactions to attacks, packets, input, renders or tick boundaries.

```java
@Override protected boolean alwaysListening() { return true; }

@EventHandler(priority = 60)
private void onAttack(AttackEvent event) {
    if (!isEnabled()) return; // mandatory when alwaysListening()
    ...
}
```

Examples: `SprintResetModule`, `CriticalsModule`, `ShieldbreakerModule`, `AutoTotemModule`, all HUD modules. If you do **not** use `alwaysListening()`, `Module.setEnabled()` subscribes/unsubscribes automatically.

### C. Rotation consumer — **S/M**

```java
private final RotationSettings rotations = new RotationSettings(this::addSetting);
private final RaycastSetting raycast = addSetting(new RaycastSetting());

private void aim(Minecraft client, Vec3 point) {
    Rotation target = RotationUtils.lookAt(client.player.getEyePosition(), point);
    rotations.request(client, target, 4);          // priority from §1.4
}

@EventHandler(priority = 20)
private void onInteraction(InteractionEvent event) {
    if (rotations.silent()) rotations.holdLocalRotation(event.client());
}
```

Validate with `RotationRaycast.trace(client, blockRange, entityRange, fluidMode, predicate)` or `EnemyRaycast.trace(client, entity, SaturnClient.ROTATIONS.packetRotation())` before acting. `RotationRaycast.interactionRotation` already treats `Spinbot`, `Omnisprint` and `SpeedModule` as local aiming owners; do not duplicate that logic.

Examples: `AimbotModule`, `BowBotModule`, `AutoMaceModule`.

### D. Placement module (`BlockInteractionController<T>`) — **M**

Use for "find a block spot → rotate → switch → use item → restore slot". Implement four abstract methods and optionally override hooks:

```java
private final Controller controller = new Controller(this, this::isEnabled, this::addSetting, false);

private static final class Controller extends BlockInteractionController<Target> {
    Controller(Object owner, BooleanSupplier enabled, Consumer<Setting<?>> register, boolean refreshMoving) {
        super(owner, enabled, register, refreshMoving);
        setDefaultDelays(0, 0);
    }
    @Override protected int rotationPriority() { return 5; }
    @Override protected Target findTarget(Minecraft c) { ... }
    @Override protected boolean validTarget(Minecraft c, Target t) { ... }
    @Override protected boolean matches(Target t, BlockHitResult hit) { return BlockPlacement.matches(t, hit); }
    @Override protected BlockHitResult traceTarget(Minecraft c, Target t, Rotation r) {
        return RotationRaycast.block(from, to, t.position());
    }
    @Override protected boolean keepAimingBetweenInteractions() { return true; }
}
```

Drive it from: `tick()` → `controller.tick(client)`, `tickInput()` → `controller.tickInput(client)`, `PreTickEvent` → `controller.tickSwap(client)`, `TickBoundaryEvent` → `controller.afterTickBoundary()`, `onDisable()` → `controller.disable()`.

Useful hooks: `holdSelection()`, `holdLastAim()`, `keepAimingBetweenInteractions()`, `useCamera()`, `restoreAfterUse()`, `interact(...)` override for non-block uses, `predictionWaitTicks()` for moving targets. `refreshMovingTarget=true` recomputes every frame (used by anchor/crystal auras); `false` caches until invalid.

Examples: `AutoAnchorModule`, `AnchorAuraModule`, `CrystalAuraModule`, `AutoDrainModule`, `ClutchModule`, `AutoTrapModule`, `SafeAnchorModule`.

### E. One-shot item macro — **S**

Copy `KeyThrowModule`; change the `Item`, name and any required rotation gate. It already handles hotbar search, cooldown, `SlotSelection`, item use, swing prediction and restore-on-disable. Add a `Rotation` requirement by requesting a silent rotation before `readyTick` and checking `SaturnClient.ROTATIONS.packetPitch()` like `AutoExpModule`/`PearlCatchModule` do.

Examples: `KeyPearlModule`, `KeyWindModule`. Easy children: `KeyGap`, `KeyFirework`, `KeyChorus`, `KeyBoat`, `KeyBucket`.

### F. HUD element — **S/M**

```java
public final class XModule extends Module implements PlacedHudElement {
    private final HudPlacement placement = new HudPlacement(0.0f, -1.0f, false);

    @Override public HudPlacement placement() { return placement; }

    @EventHandler(priority = 30)
    private void onRender(OverlayRenderEvent event) {
        if (isEnabled()) render(event.client(), event.graphics());
    }
}
```

Use `Renderer2D`, `SdfPipeline`, `TexturePipeline`, `TextRenderer`, `ThemeColors`, `BlurRenderer.hudGlass`, `HudPopAnimation`/`SpringAnimation`. Call `HudOrder.raise(this)` when the element should come forward. `PlacedHudElement` supplies dragging/scaling defaults.

Examples: the ten modules in the HUD table of `MODULES.md`.

### G. Command-proxy / action module — **S**

`HudEditorModule` is the template: in `onEnable()`, immediately `setEnabled(false)` and perform one action; override `announcesToggle()` to `false`. Useful for bindable commands that should not appear as "enabled" state.

Children: `ReloadConfigsModule`, `ClearNotificationsModule`, `CycleThemeModule`, `OpenHudEditorModule`, `ResetFakePlayerModule`.

### H. Strategy container — **M**

`SpeedModule`, `VelocityModule` and `DiveMaceModule` show the pattern: one `ModeSetting`, per-mode settings made visible with `visibleWhen(() -> mode.get().equals(...))`, a strategy interface, and one public facade method used by mixins. Use when several mutually exclusive algorithms share the same trigger.

Pitfall: flattened settings from nested strategies still need unique names; the config key is `type:name:occurrence`, so duplicate setting names get occurrence suffixes.

### I. Mixin-gated module — **M/L**

```java
@Mixin(TargetClass.class)
abstract class TargetClassXMixin {
    @ModifyExpressionValue(method = "...", at = @At(value = "INVOKE", target = "..."))
    private Type saturn$hook(Type original) {
        return SaturnClient.MODULES.get(XModule.class).transform(original);
    }
}
```

`XModule.transform` must check `isEnabled()` and all world/player guards. Register the mixin simple name in `saturnclient.client.mixins.json`.

### J. World overlay module — **S/M**

HUD overlays go through `OverlayRenderEvent`; world-space geometry is submitted from `LevelRendererOverlaysMixin` after `submitEntities`. Screen-projected entity chips can skip world submission entirely: `HealthIndicatorsModule` projects a living entity's name-tag attachment with the camera view-projection matrix and draws through `Renderer2D`. Reuse `TrajectoryRenderer`, `CombatLagRenderer.drawBox`, `TargetEspRenderer`, `EspProjection`, `ScreenSpaceLine`, `DistanceScale`, `PixelSnap`. Adding a new renderer call means editing that mixin — treat it as an **M** change.

---

## 3. Composition recipes

### R1 — Aim → validate → attack/use

1. Select a target with `TargetFinder.nearest(client, throughWalls, filter, TargetFinder::hitboxDistanceSqr)` or `Targets.attackable`.
2. Compute `Vec3 point = AttackUtils.aimPoint(target, eyes, head, inset)`.
3. `Rotation aim = RotationUtils.lookAt(eyes, point)`; `rotations.request(client, aim, priority)`.
4. Read back `SaturnClient.ROTATIONS.packetRotation()`; validate with `EnemyRaycast.trace(client, target, packetRotation)` and `AttackUtils.isInRange(player, hit)`.
5. Act with `AttackUtils.attack(client, target)` or `AttributeSwap.attackWithSlot(...)`.
6. `SaturnClient.TARGETS.report(target)` so HUDs and cross-module logic see the same target.

Used by: `Aimbot`, `Killaura`, `AutoMace`, `BowBot`. New SP uses: dummy-combat trainer, reach visualizer.

### R2 — Find spot → rotate → switch → place → restore

1. Define a `BlockInteractionController.BlockTarget` record with `position()`, `BlockHitResult hit()`, `Vec3 aim()`, `Item item()`, optional explicit `slot()`.
2. Find candidates with `BlockPlacement.find(client, pos, item, eyes, raycast.target())`; filter with `level.getBlockState(...)`/`canPlace`.
3. Score candidates with a domain estimator (`AnchorDamage`, `FallPrediction`, light level, distance).
4. Return the best target from `findTarget`; `validTarget` re-checks that the block is still empty; `matches` uses `BlockPlacement.matches`; `traceTarget` restricts the clip with `RotationRaycast.block(from, to, pos)`.
5. Let the controller handle rotation, slot ownership, delays, predicted swing and restore.
6. If the action is not a block use, override `interact(...)` and call `useHeldItem(client, hand, rotation)` (temporarily sets player yaw/pitch and restores it in `finally`).

Used by: all placement modules. New SP uses: auto-torch, bridge, bonemeal aura, boat launcher.

### R3 — Predict fall → choose save → clean up

1. Gate with `FallPrediction.airborne(player)`.
2. `FallPrediction.Result r = FallPrediction.predict(client.level, player, maxTicks)`.
3. `r.kind()` tells you `GROUND`, `LIQUID`, `VOID` or `UNKNOWN`; `r.fall()` and `FallPrediction.damage(client, r.fall())` give the danger. `FallPrediction.exceeds(client, fall, maxDamage)` handles lethal damage.
4. Choose an item with `BlockPlacement.placeableItem(inventory)` or `InventoryUtils.findHotbar(inventory, Items.WATER_BUCKET)`.
5. Aim at `r.position()`/`FallPrediction.positionAfter(player, leadTicks)` through a `BlockInteractionController`.
6. For two-phase saves (place water then pick it up), record the placed position via `BucketAutoDrainMixin`/`PlacedFluidTracker` and run a separate restore state after landing.

Used by: `Clutch`, `AutoMlg`, `AutoDrain`, `AutoWeb`. New SP uses: powder-snow save, safe-edge stop, landing pad marker.

### R4 — Predict projectile → place/aim/defend

1. Choose environment: `new BlockCollisions(level, entity)` for real shots, or a custom `ProjectileTrajectory.Environment` for a clean-room solver.
2. `ProjectileTrajectory.trace(origin, velocity, arrow, maxTicks, env)` returns `Path(points, impact, ticks)`.
3. Convert `Impact.normal()` to a placement position (as `AutoCartModule` does), add `predictionWaitTicks()` lead for slot switches.
4. Feed the position into R2, or use the path for a `TrajectoryRenderer`-style overlay.
5. For thrown items, use `HeldThrow.find(player)`/`velocity(player, rotation)`; for bows/crossbows, `WeaponShot.ready/preview/motion/inherited`.

Used by: `BowBot`, `AutoCart`, `CartAura`, `TrajectoryModule`, `PearlGrappler`. New SP uses: landing marker, boat/water bucket placement, dummy range finder.

### R5 — Score a candidate by damage improvement

1. Enumerate candidate positions around the predicted victim/player footprint (3×3, 6 support faces, inflated AABB — copy `AnchorAura`, `SafeAnchor`, `CrystalAura`).
2. Compute "before" damage: `AnchorDamage.blastDamage`, `crystalDamage`, `cartHealthDamage`, or `MeleeDamageEstimate.healthDamage`.
3. Compute "after" damage with the candidate shield/block inserted.
4. Accept only if improvement clears a threshold (`SafeAnchor` uses `≥0.5` health) and self-damage is below `Max self damage`.
5. Publish an allow/veto API (`allowsDetonation`, `busy`) so other modules yield instead of fighting over the same tick.

Used by: `SafeAnchor`, `SafeCart`, `CrystalAura`. New SP uses: explosion-safety advisor, defensive block trainer.

### R6 — Shared target and cross-module handoff

- `SaturnClient.TARGETS.report(player)` is a 100 ms shared memory (`CombatTargets.FRESH_NANOS`); `current()` feeds `TargetHud`, `TargetEsp`, `TargetStrafe`.
- `StickyTargetModule.attacked(client, entityId)` + `allows(client, entity)` locks automation to the last hit player.
- `SaturnClient.FRIENDS` filters targeting globally. In SP this is mostly useful for excluding a dummy.
- Expose public predicates from your module (`busy(client)`, `incoming(client)`, `wantsJump`, `potential`) rather than reading another module's private state.

### R7 — Tick-window state machine

1. Trigger on an event (`AttackEvent`, `PreTickEvent`, `InputEvent`).
2. Store `start = player.tickCount + delay`, `end = start + duration` in fields; `active()` checks the inclusive/exclusive range.
3. Apply the effect in `InputEvent` or a self-gated mixin while `active()`.
4. Reset on enable, disable, world change and death. `SprintResetModule` is the smallest example; `DiveMaceModule` is the full state-machine example.

### R8 — Inventory GUI transaction

Use `HoverTotemModule`/`AutoTotemModule` as the reference: require an `AbstractContainerScreen`, empty carried stack, no mouse buttons down, choose slot, dwell by `(screen, slot, destination)`, call `handleContainerInput(..., ContainerInput.SWAP, player)`, then close after a delay. Input suppression comes from `AutoTotemModule.holdsInput()` / `locksMouse()` / `silentBusy()` and their mixins. Treat this as **L** complexity because several mixins coordinate.

### R9 — Damage-test lab with the fake player

1. Enable/use `FakePlayerModule`; it clones the local inventory into `FakePlayerEntity` with id `-1337420`.
2. `FakePlayerModule.hit(client)` applies vanilla damage, crits, knockback, sweep, invulnerability and totem revive; `isFake(entityId)` identifies it.
3. Subscribe to `AttackEvent`/`PostAttackEvent` and feed numbers into a `PlacedHudElement` (damage, crit, knockback, cooldown ticks).
4. Add an `ActionSetting` "Reset dummy" that calls `onEnable()` logic again. Do not attack the dummy through server packets — existing mixins cancel those paths.

### R10 — Rotation/HUD debugger

Read `SaturnClient.ROTATIONS` directly: `packetRotation()`, `serverRotation()`, `movementYaw()`, `movementCorrection()`, `isSilent()` and `RotationUtils.yawDifference`. Render in an `OverlayRenderEvent` HUD with `SdfPipeline` arcs and `TextRenderer`. Add counters for `InputEvent`, `AttackEvent`, `TickBoundaryEvent` to build a tick-phase monitor. No mixin needed.

### R11 — Post-process / world glow

- World glow: emit mask geometry (double-sided quads via `RenderTypes.lightning()`) and let `HandShaderRenderer.renderWorld` apply the configured `GlowSettings`. `BlockHighlightModule` is the reference.
- Hand glow/trail: capture held-item state and use `hand_shaders` / `hand_trail` post chain (`HandShadersModule`).
- Screen fog: `FogPass` + `PostProcessingModule.active()` gate; respect liquids/powder snow/panorama guards.
- All of these require a renderer hook and are **L** if adding a new target/pass.

### R12 — Menu / screen backdrop

The existing WIP (`ClickGuiModule.MenuBackground` → `MenuBackdrop.active()`) shows the title/loading pattern: mixin at `extractPanorama` / `extractBackground`, draw the shared backdrop, hide vanilla logo/splash, reset the spring on screen close. To promote it into a real module: move `MenuBackground` out of `ClickGuiModule`, theme the colours through `ThemeColors`, add `HudEditorScreen.extractBackground()` support, and add a config for title/loading/pause screens separately.

This is distinct from the client menu background: `FcScreen` already calls `BlurRenderer.backdrop(...)` over the previous screen with a flat fallback when post-processing is inactive. Do not route the menu through `MenuBackdrop`.

### R13 — Live GUI shell over the FC27 visual language

1. Keep `ClickGuiModule` as the only opener; it constructs the single `FcScreen` and owns theme/backdrop/HUD-editor state.
2. Build `FcCatalog` from `ModuleManager.modules()`, `FcModule` from `Module`, and `FcSetting` from visible `Setting<?>` values. Never substitute a static/demo catalog.
3. Keep selection identity-based in `FcMenuState` so filtering or searching cannot silently retarget edits.
4. Map drawing primitives through `FcInk` → `Renderer2D`/`SdfPipeline`/`TexturePipeline`; use `FcType` for atlas glyph metrics and `FcPipelines` for the MC 26.3 `POSITION_TEX_COLOR` shader layout.
5. Scale one fixed 2000×1125 reference canvas to the window, invert that transform for hit tests, push clipping per list/panel, and scroll content targets with exponential approach.
6. Persist nothing new: module enabled state, settings and binds already flow through the normal config system. Restore Defaults uses `Setting.reset()` and skips `BindSetting`.
7. Preserve Saturn Client branding and real `description()` text in the detail panel.

Used by: the shipped client menu. New SP uses: theme/variant skins, alternative list layouts, saved favorites, accessibility font-size presets.

---

## 4. Idea index

| ID | Idea | Category | Difficulty | Mixin work? | Core building blocks |
| --- | --- | --- | --- | --- | --- |
| SP-01 | AutoTorch / Light-Up | PLAYER | M | No | R2, `BlockPlacement`, light scan |
| SP-02 | QuickBridge / PathPainter | PLAYER | M | No | R2, `FallPrediction.positionAfter`, `InputEvent` |
| SP-03 | AutoLadder / PillarUp | PLAYER | M | No | R2, `InputEvent` jump |
| SP-04 | BoneMealAura | PLAYER | S | No | R2, `interact` override |
| SP-05 | AutoCook / SmeltQueue | PLAYER | L | Yes | container screen transaction (R8) |
| SP-06 | AutoEatPlus | PLAYER | S | No | `MultiActionsModule`, `SlotSelection`, `gameMode.useItem` |
| SP-07 | RocketRefuel | MOVEMENT | S | No | `KeyThrowModule`, `ElytraBoostModule.hasRocket` |
| SP-08 | SafeEdgeStop | MOVEMENT | S | No | `FallPrediction`, `InputEvent` |
| SP-09 | WaterLandingMarker | RENDER | M | Yes | R3, R4, `TrajectoryRenderer` |
| SP-10 | BoatLauncher | PLAYER | M | No | R4 + R2 with `Items.BOAT` |
| SP-11 | BuildGridOverlay | RENDER | M | Yes | `LevelRendererOverlaysMixin`, `ScreenSpaceLine` |
| SP-12 | ChunkBorderOverlay | RENDER | M | Yes | world-space line submission |
| SP-13 | BlockReplacer | PLAYER | L | Yes | break mixin + R2 |
| SP-14 | DummyCombatLab | RENDER/PLAYER | M | No | `FakePlayerModule`, R9 |
| SP-15 | ComboTrainer | HUD | S | No | `AttackEvent`, `CriticalHitTiming`, archetype F HUD |
| SP-16 | ReachVisualizer | RENDER | M | Yes | `ATTACK_RANGE`, `RotationRaycast`, world lines |
| SP-17 | ProjectileRangeFinder | RENDER | S | No | R4, `TrajectoryModule`, fake player |
| SP-18 | ExplosionSafetyAdvisor | HUD | S | No | R5, `AnchorDamage`, HUD warnings |
| SP-19 | KnockbackCalculator | HUD | M | No | R9, `FakePlayerModule.hit` |
| SP-20 | CritTimingAssistant | HUD | S | No | `CriticalHitTiming`, `InputEvent` |
| SP-21 | RotationDivergenceOverlay | HUD | S | No | R10 |
| SP-22 | TickPhaseDebugger | HUD | S | No | R10, event counters |
| SP-23 | SlotOwnershipDebugger | HUD | S | No | `SlotSelection.isOwned/owns` |
| SP-24 | WorldInfoHUD | HUD | S | No | coordinate/biome/light/time, `PlacedHudElement` |
| SP-25 | GearDurabilityHUD | HUD | S | No | `AutoExpModule` scan logic, HUD rows |
| SP-26 | WaypointBeacons | RENDER | M | Yes | `ActionSetting`, world labels, `NametagsModule.drawAt` |
| SP-27 | DamageLogPanel | HUD | S | No | R9 + animated number rows |
| SP-28 | ActionBinds family | CLIENT | S | No | archetype G |
| SP-29 | ThemeCycler | CLIENT | S | No | `ClickGuiModule.Theme`, archetype G |
| SP-30 | NotificationLog | CLIENT/HUD | S | No | `ModuleToggleEvent`, `DynamicIslandModule` API |
| SP-31 | BindConflictHud | HUD | S | No | `ModuleManager.modules()`, `BindSetting.isDown` |
| SP-32 | MenuSkinModule | CLIENT | M | Yes | WIP `MenuBackdrop`, R12 |
| SP-33 | HudProfileSwitcher | CLIENT | S | No | `ConfigManager`, archetype G |
| SP-34 | AutoCage | COMBAT/PLAYER | S | No | `AutoTrapModule` footprint plan |
| SP-35 | BedAura / RespawnAura | COMBAT | M | No | `AnchorAuraModule` + dimension guard |
| SP-36 | SafeCrystal / SafeSkull | COMBAT | M | No | `SafeAnchorModule` veto API |
| SP-37 | AutoFirework / AutoChorus | PLAYER | S | No | archetype E |
| SP-38 | AutoOffhandTool | PLAYER | L | Yes | `AutoTotemModule` GUI backend |
| SP-39 | OrbitFollowCam | RENDER | M | No | `TargetStrafeModule`, `FreelookModule` |
| SP-40 | CameraDirector | RENDER | M | Yes | `Freecam`, `SmoothCamera`, `AspectRatio` |
| SP-41 | SkyTransitionController | RENDER | M | Yes | `TimeModule` sweep/restore |
| SP-42 | CapePreviewStudio | RENDER | M | Yes | `CapeModule`, `CapeCloth`, GUI preview |
| SP-43 | MenuLayoutPreset | CLIENT | M | No | R13, `FcMenuState`, live catalog |
| SP-44 | HealthIndicatorProfiles | RENDER | S | No | `HealthIndicatorsModule`, archetype J |

---

## 5. Detailed ideas (SP-first)

### SP-01 — AutoTorch / Light-Up
- **Purpose:** place torches/lanterns into spots that would allow hostile spawns.
- **Settings:** `Range` 6; `Min sky light` / `Min block light`; `Only at night`; `Items` Torch/Lantern; `Ignore self`; `Raycast`; `BIC`.
- **Build from:** `AutoDrainModule` + `ClutchModule`. Use recipe R2 with a `BlockTarget` whose `item()` is the light source.
- **Mechanism:** scan nearby air blocks with support faces, compute light with `client.level.getMaxLocalRawBrightness(pos)` / `getBrightness`, rank darkest first, exclude `PlacedFluidTracker` and already-lit spots, then let `BlockInteractionController` place.
- **Note:** in SP the only enemies are local; this is genuinely useful, not a server exploit.

### SP-02 — QuickBridge / PathPainter
- **Purpose:** lay a one-wide path ahead of the player while walking.
- **Settings:** `Length`, `Width`, `Look ahead` ticks, `Only when airborne`, `Jump assist`, `Raycast`, `BIC` forced low delays.
- **Build from:** `ClutchModule` + `AutoTrapModule`.
- **Mechanism:** `FallPrediction.positionAfter(player, lookAhead)` gives the base position; scan forward along `movementYaw()`/`packetYaw()`; feed spots to R2. `InputEvent` can inject jump for gaps like `AutoTrapModule.wantsJump`.
- **Caveat:** use `movementYaw()` so silent aim from another module does not drag the bridge sideways.

### SP-03 — AutoLadder / PillarUp
- **Purpose:** place ladders while ascending or fill the block under you when jumping.
- **Settings:** `Mode` Ladder/Pillar, `Max height`, `Jump assist`, `Raycast`, `BIC`.
- **Build from:** `AutoTrapModule` (`wantsJump`) + `ClutchModule`.
- **Mechanism:** detect `jump` rising edge and `InputEvent`; for ladder mode target the wall face at eye height; for pillar mode target the block below `positionAfter(player, 1)`.

### SP-04 — BoneMealAura
- **Purpose:** right-click crops/saplings with bone meal in a radius.
- **Settings:** `Range`, `Only grown`, `Reapply delay`, `Raycast`, `BIC`.
- **Build from:** `BlockInteractionController` with `interact(...)` overridden.
- **Mechanism:** targets are `BlockTarget`s holding a crop `BlockPos`; `validTarget` checks the block is still a crop and not fully grown; `interact` calls `super.interact(...)` with bone meal. This shows the BIC is not placement-only.

### SP-05 — AutoCook / SmeltQueue
- **Purpose:** load/unload a furnace from inventory without hovering manually.
- **Settings:** `Input slot`, `Fuel slot`, `Output slot`, `Min fuel`, `Close delay`.
- **Build from:** `AutoTotemModule` + `HoverTotemModule` (R8).
- **Mechanism:** adopt an `AbstractContainerScreen`, use `AbstractContainerScreenInvoker` + `ContainerInput.SWAP` to move items into known container slots, poll output, repeat. This is deliberately **L** because input suppression and screen identity must be perfect.

### SP-06 — AutoEatPlus
- **Purpose:** eat at a hunger threshold while still being able to attack/move.
- **Settings:** `Hunger threshold`, `Priority food`, `Allow attack`, `Allow sprint`, `Min duration`.
- **Build from:** `MultiActionsModule` + `SlotSelection` + `KeyThrowModule`.
- **Mechanism:** scan hotbar for food via `InventoryUtils.findHotbar`, begin `SlotSelection`, `useItem` with `InteractionHand.MAIN_HAND`, suppress re-use until `useItem` duration elapses, and route attacks through `MultiActionsModule.attackWhileUsing`.
- **Caveat:** `MultiPlayerGameMode` right-click delay is shared; check `MinecraftRightClickAccess` before acting.

### SP-07 — RocketRefuel
- **Purpose:** swap to fireworks mid-flight when rockets run low.
- **Settings:** `Min rockets`, `Switch delay`, `Throw delay`, `Swap back delay`, `Require elytra`.
- **Build from:** `KeyThrowModule` subclass (`Items.FIREWORK_ROCKET`) + `ElytraBoostModule.hasRocket`.
- **Mechanism:** on `tick()` detect fall-flying and low rocket count, then run the one-shot macro. `ElytraBoost` can provide desired pitch via its glide controller if you also want the rocket to point along travel.

### SP-08 — SafeEdgeStop
- **Purpose:** stop walking off a lethal drop.
- **Settings:** `Max damage`, `Look ahead`, `Only when sprinting`, `Allow jump`.
- **Build from:** `FallPrediction` + `InputEvent`.
- **Mechanism:** in `InputEvent` 10, predict from `positionAfter(player, lookAhead)`; if `FallPrediction.exceeds(...)` is true, clear forward/back/strafe bits (and sprint) unless jump is held. No mixin; `InputEvent` is enough.

### SP-09 — WaterLandingMarker
- **Purpose:** draw the predicted landing point of held water buckets/pearls/arrows.
- **Settings:** `Show time`, `Colour`, `Only dangerous`, `Raycast`.
- **Build from:** `TrajectoryModule` + `AutoMlgModule`.
- **Mechanism:** use `HeldThrow.find` / `ProjectileTrajectory.trace`, take `Path.impact()`, and submit a flat ring through `LevelRendererOverlaysMixin` (or reuse `TargetEspRenderer` ring geometry). Reuse `FallPrediction.damage` to colour safe vs deadly landings.

### SP-10 — BoatLauncher
- **Purpose:** throw/place a boat at the predicted water landing spot.
- **Settings:** `Range`, `Lead ticks`, `Only over void`, `Raycast`, `BIC`.
- **Build from:** `PearlGrapplerModule` (solver) + R2.
- **Mechanism:** predict your own trajectory with `FallPrediction`, choose a water block, then use a `BlockInteractionController` with `item()=Items.BOAT`. Boats use item-on-block interaction, so `BlockPlacement.find` may need a custom `BlockTarget` for the water face.

### SP-11 — BuildGridOverlay
- **Purpose:** show a ghost grid/alignment guide while building.
- **Settings:** `Spacing`, `Range`, `Axis colours`, `Follow look`.
- **Build from:** `BlockHighlightModule` + `ScreenSpaceLine`.
- **Mechanism:** in `LevelRendererOverlaysMixin` submit line quads at block boundaries around the targeted block. No gameplay mutation; good first world-render module.

### SP-12 — ChunkBorderOverlay
- **Purpose:** visualize chunk/section boundaries for building and world inspection.
- **Settings:** `Chunk size` 16, `Show Y`, `Range`, `Fade`.
- **Build from:** SP-11.
- **Mechanism:** same line submission, anchored to `SectionPos`/chunk coordinates. Pure render — safe way to learn the world overlay path.

### SP-13 — BlockReplacer
- **Purpose:** break the targeted block and place the held block in its place.
- **Settings:** `Delay`, `Only replaceable`, `Restore slot`, `Raycast`.
- **Build from:** `FastPlaceModule` (cooldown access) + R2 + a break hook.
- **Mechanism:** intercept `MultiPlayerGameMode.destroyBlock`/`startDestroyBlock` with an accessor or mixin to learn the break tick, then feed the freed position into a `BlockInteractionController`. **L** because both break and place timing must agree.

### SP-14 — DummyCombatLab
- **Purpose:** measure real damage numbers against a local dummy.
- **Settings:** `Dummy distance`, `Reset on toggle`, `Show DPS`, `Show knockback`, `Show crits`.
- **Build from:** `FakePlayerModule` + R9.
- **Mechanism:** clone equipment into the dummy, call `hit(client)` for each attack, record `AttackEvent`, render rows with `Renderer2D`. Add an `ActionSetting` to reset the dummy health/position. This is the highest-value SP module family in the catalogue.

### SP-15 — ComboTrainer
- **Purpose:** show a timing window for consecutive hits/crit chains.
- **Settings:** `Window (ms)`, `Require crit`, `Reset on miss`, `Hold time`.
- **Build from:** SP-14 + `CriticalHitTiming`.
- **Mechanism:** `AttackEvent` timestamps via `GameTime.nanos()`, maintain a combo counter, flash `DynamicIslandModule` or a HUD row when the window is met or missed.

### SP-16 — ReachVisualizer
- **Purpose:** draw actual attack reach and sweep envelope.
- **Settings:** `Show attack range`, `Show block reach`, `Use silent rotation`, `Colour`.
- **Build from:** `RotationRaycast.traceHeldItem` + `DataComponents.ATTACK_RANGE` + world lines.
- **Mechanism:** read min/max effective range from `ATTACK_RANGE`, draw arcs/boxes from `packetRotation()`, and highlight when `EnemyRaycast.trace` succeeds. Use `RotationSettings.current(client)` so silent aim is reflected.

### SP-17 — ProjectileRangeFinder
- **Purpose:** fire into a dummy/space and see where a bow/pearl/potion would land.
- **Settings:** `Item`, `Show arc`, `Show ticks`, `Predict moving target`.
- **Build from:** `BowBotModule` solver + `TrajectoryModule` renderer + `FakePlayerModule`.
- **Mechanism:** reuse `WeaponShot.ready/preview` or `HeldThrow.find`; trace with `BlockCollisions`; render path and impact marker. No new mixin if you only draw an overlay.

### SP-18 — ExplosionSafetyAdvisor
- **Purpose:** warn before placing an anchor/crystal/TNT cart too close to yourself.
- **Settings:** `Max self damage`, `Show candidate`, `Warn colour`, `Yield other modules`.
- **Build from:** `SafeAnchorModule` + `AnchorDamage`.
- **Mechanism:** R5 with a HUD instead of a placement action. Expose `busy(client)` so a real placement module can refuse while the warning is active.

### SP-19 — KnockbackCalculator
- **Purpose:** display predicted melee/explosion knockback on the dummy.
- **Settings:** `Mode` Melee/Explosion, `Show velocity`, `Samples`.
- **Build from:** R9 + `AnchorDamage` + `FakePlayerModule.hit`.
- **Mechanism:** snapshot dummy `getDeltaMovement()` before/after `hit()`, graph the vector with `SdfPipeline.dockedPolyline`. Note that the fake player's physics is simplified; label the output as an estimate.

### SP-20 — CritTimingAssistant
- **Purpose:** teach/verify free-fall crit timing without changing attacks.
- **Settings:** `Strict`, `Show window`, `Only on ground`, `Hold time`.
- **Build from:** `CriticalHitTiming` + `InputEvent`.
- **Mechanism:** call `canAttack(client, strict, ignoreSprint)` and `wouldCritical(player, strict)`, render a small timing bar in `OverlayRenderEvent`. Optionally gate attacks like `KillauraModule.Crit mode` for a training variant.

### SP-21 — RotationDivergenceOverlay
- **Purpose:** visualize camera vs packet vs server rotation.
- **Settings:** `Show yaw`, `Show pitch`, `Graph`, `Hold seconds`.
- **Build from:** R10.
- **Mechanism:** three HUD arcs/numbers fed by `SaturnClient.ROTATIONS`; subscribe to `TickBoundaryEvent` to sample at packet boundaries. Excellent for debugging any new silent-aim module.

### SP-22 — TickPhaseDebugger
- **Purpose:** show event order/counts for one tick.
- **Settings:** `Events`, `Show priorities`, `History`.
- **Build from:** R10 + every event listed in §1.1.
- **Mechanism:** increment counters on `PreTickEvent`, `InputEvent`, `AttackEvent`, `PostAttackEvent`, `TickBoundaryEvent`, `OverlayRenderEvent`; render a timeline. No mixin.

### SP-23 — SlotOwnershipDebugger
- **Purpose:** reveal which module currently owns the selected hotbar slot.
- **Settings:** `Show owner`, `Show restore slot`, `Alert on conflict`.
- **Build from:** `SlotSelection.isOwned()/owns()` + HUD.
- **Mechanism:** poll on `PreTickEvent` 230 (after reset, before binds) and render the owner class. Use this before adding any new module that swaps items.

### SP-24 — WorldInfoHUD
- **Purpose:** coordinates, biome, light level, time, dimension and facing.
- **Settings:** `Show coords`, `Show biome`, `Show light`, `Show facing`, `Precision`.
- **Build from:** archetype F + `TextRenderer` + `ThemeColors`.
- **Mechanism:** read `client.player.blockPosition()`, `client.level.getBiome`, `getMaxLocalRawBrightness`, `client.level.dimension()`, `client.level.dayTime()`. Use `HudPlacement` so it is draggable.

### SP-25 — GearDurabilityHUD
- **Purpose:** show damaged/mending gear and warn at thresholds.
- **Settings:** `Threshold %`, `Show slots`, `Mending only`.
- **Build from:** `AutoExpModule` scanner + HUD rows.
- **Mechanism:** iterate HEAD/CHEST/LEGS/FEET + main/offhand; use `ItemStack.getDamageValue/getMaxDamage`, `EnchantmentHelper` and `SdfPipeline` bars. Reuse `AutoExp` hysteresis to avoid flicker.

### SP-26 — WaypointBeacons
- **Purpose:** place named markers visible through the world.
- **Settings:** `Name`, `Colour`, `Show distance`, `Max markers`.
- **Build from:** `ActionSetting` to capture `player.blockPosition()`, `NametagsModule.drawAt`, world-line submission.
- **Mechanism:** store markers in module state (not config unless you add a custom serializer — `ConfigManager` does not persist arbitrary lists), project with `EspProjection`, submit labels in `OverlayRenderEvent`.

### SP-27 — DamageLogPanel
- **Purpose:** scrollable history of hits on the dummy/entities.
- **Settings:** `Rows`, `Hold seconds`, `Group by item`, `Colour by crit`.
- **Build from:** SP-14 + `HudPopAnimation` + `DigitAnimation`.
- **Mechanism:** `AttackEvent` records damage from `MeleeDamageEstimate.dealtDamage`; render fading rows. This turns the existing fake player into a real training tool.

### SP-28 — ActionBinds family
- **Purpose:** bindable one-shot commands.
- **Settings:** only `Bind`, `Bind mode` (auto).
- **Build from:** archetype G.
- **Members:** `ReloadConfigs`, `ClearNotifications`, `ResetRotations`, `TogglePostProcessing`, `OpenClickGui`, `OpenHudEditor`.
- **Mechanism:** `onEnable()` performs the action and immediately disables; `announcesToggle()` false; no persisted "enabled" state.

### SP-29 — ThemeCycler
- **Purpose:** cycle `ClickGuiModule.Theme` with a bind.
- **Settings:** `Themes` list, `Notify`, `Also HUD`.
- **Build from:** archetype G + `DynamicIslandModule` notification API.
- **Mechanism:** mutate `ClickGuiModule`'s `ModeSetting` via `selectChoice(...)`; HUD colours already read `ThemeColors.theme()`, so no extra plumbing.

### SP-30 — NotificationLog
- **Purpose:** keep a short history of toggles, config loads, friend changes and module delays.
- **Settings:** `Rows`, `Hold seconds`, `Show delay`.
- **Build from:** `ModuleToggleEvent` + `DynamicIslandModule.configLoaded/friend` + HUD.
- **Mechanism:** subscribe with `alwaysListening()` (self-gated), append to a bounded queue, render with `Renderer2D` at low opacity. Useful while testing many modules at once.

### SP-31 — BindConflictHud
- **Purpose:** list modules with binds and highlight duplicates.
- **Settings:** `Only enabled`, `Show hold/toggle`, `Sort`.
- **Build from:** `ModuleManager.modules()` + `BindSetting`.
- **Mechanism:** compare `bind().get()` values on `ModuleToggleEvent` and `PreTickEvent`; render conflicts in accent colour. No mixin.

### SP-32 — MenuSkinModule
- **Purpose:** promote the WIP menu backdrop into a proper configurable module.
- **Settings:** `Title screen`, `Loading screen`, `Pause screen`, `Theme colours`, `Speed`, `Blur`.
- **Build from:** R12 + WIP `MenuBackdrop`.
- **Mechanism:** move the `MenuBackground` setting out of `ClickGuiModule`, use `ThemeColors` instead of hard-coded black/white, add `PauseMenuScreenMixin`, and reset the spring on every `removed()`/`onClose()` path. Keep the existing title/loading mixins registered.

### SP-33 — HudProfileSwitcher
- **Purpose:** save and restore HUD layout presets with a bind/button.
- **Settings:** `Profile name`, `Apply on toggle`, `Notify`.
- **Build from:** `ConfigManager.list/save/load` + archetype G.
- **Mechanism:** read `HudPlacement` values from target modules, write a dedicated config file, restore via `HudPlacement.restore(h,v,size,centered)`. `ActionSetting` buttons cannot be persisted, so use a `ModeSetting` for the profile name.

### SP-34 — AutoCage
- **Purpose:** enclose yourself with protective blocks on a fall/teleport trigger.
- **Settings:** `Blocks` Obsidian/Cobblestone, `Include roof`, `Trigger` Fall/Damage/Bind, `Raycast`, `BIC`.
- **Build from:** `AutoTrapModule` footprint plan with the player as the "victim".
- **Mechanism:** same spot enumeration (feet → walls → roof), but spots are around `positionAfter(player, 2)` and the trigger is `FallPrediction.exceeds(...)` or an `AttackEvent`. Reuse `wantsJump` logic for high spots.

### SP-35 — BedAura / RespawnAura
- **Purpose:** auto-place/use beds in the Nether or respawn anchors in the Overworld as a training/aura variant.
- **Settings:** `Explode delay`, `Max self damage`, `Dimension guard`, `Raycast`, `BIC`.
- **Build from:** `AnchorAuraModule` + `SafeAnchorModule`.
- **Mechanism:** replace anchor item and detonation item, add a dimension check via `level.dimension()`/`RESPAWN_ANCHOR_WORKS`, keep the `allowsDetonation`/`busy` veto. In SP most useful against the dummy or for testing blast math.

### SP-36 — SafeCrystal / SafeSkull
- **Purpose:** generalize `SafeAnchorModule`'s veto to crystals, skulls and TNT carts.
- **Settings:** `Min improvement`, `Max self damage`, `Protected radius`, `Raycast`, `BIC`.
- **Build from:** `SafeAnchorModule` + `SafeCartModule` + `AnchorDamage.crystalDamage`.
- **Mechanism:** R5 with a candidate block that shields a predicted blast; expose `allowsDetonation(client, pos)` and `busy(client)` for a matching aura.

### SP-37 — AutoFirework / AutoChorus
- **Purpose:** bind-activated firework or chorus-fruit macro.
- **Settings:** `Throw delay`, `Swap back delay`, `Require airborne`, `Target pitch`.
- **Build from:** archetype E.
- **Mechanism:** subclass `KeyThrowModule` with `Items.FIREWORK_ROCKET` / `Items.CHORUS_FRUIT`; for firework require `player.isFallFlying()`; for chorus aim at the desired landing point with `RotationSettings` and require pitch convergence like `PearlCatchModule`.

### SP-38 — AutoOffhandTool
- **Purpose:** keep a totem, shield, map or tool in the offhand.
- **Settings:** `Item`, `Prefer hotbar`, `Silent`, `Delay (ms)`, `Close delay`.
- **Build from:** `AutoTotemModule` + `HoverTotemModule`.
- **Mechanism:** replace the `Items.TOTEM_OF_UNDYING` predicate with a configurable item/predicate; keep the inventory-screen adoption, mouse movement and `ContainerInput.SWAP`. **L** because it inherits all silent-inventory mixins.

### SP-39 — OrbitFollowCam
- **Purpose:** orbit a target (including the dummy) for cinematic viewing.
- **Settings:** `Distance`, `Speed`, `Height`, `Invisible`, `Ring`.
- **Build from:** `TargetStrafeModule` + `FreelookModule` + `TargetStrafeRingRenderer`.
- **Mechanism:** reuse the orbit planner but detach the camera like `FreecamModule`; `Freelook` owns mouse priority. Render the ring as feedback.

### SP-40 — CameraDirector
- **Purpose:** scripted camera moves (orbit → pan → zoom) for recordings.
- **Settings:** `Sequence`, `Duration`, `Ease`, `FOV`, `Aspect`.
- **Build from:** `FreecamModule`, `SmoothCameraModule`, `AspectRatioModule`, `SpringAnimation`.
- **Mechanism:** a state machine writes desired camera pose/FOV each frame; `SmoothCamera` already has reset guards for teleports and perspective changes. Requires careful mixin coordination — **M/L**.

### SP-41 — SkyTransitionController
- **Purpose:** smoothly move time of day to a target and back.
- **Settings:** `From`, `To`, `Duration`, `Hold`, `Bind`.
- **Build from:** `TimeModule` sweep + archetype G.
- **Mechanism:** reuse `ClientClockInstanceMixin` cancellation and exponential sweep; remember `dayTime()` mutates smoothing state on both getters, so read it once per frame and cache.

### SP-42 — CapePreviewStudio
- **Purpose:** show cape skins/physics presets on the local player in a GUI.
- **Settings:** `Cape`, `Physics`, `Quality`, `Spin`, `Zoom`.
- **Build from:** `CapeModule` + `AvatarRendererCapeMixin` + `GuiEntityRendererCapeMixin`.
- **Mechanism:** rebuild `PlayerSkin` with a chosen texture and drive the existing 11×25 Verlet cloth; add a dedicated preview screen that uses the GUI entity renderer. Good way to learn avatar/texture pipelines without touching gameplay.

### SP-43 — MenuLayoutPreset
- **Purpose:** add saved view presets to the existing client menu without changing its data source.
- **Settings:** tab order, compact rows, favourite-only default, detail panel on/off.
- **Build from:** R13 + `FcMenuState` + `ConfigManager` (a small dedicated preset file).
- **Mechanism:** persist only view state (category index, filter, query, favorites, expanded settings); rebuild `FcCatalog` from `ModuleManager.modules()` on open so modules and settings are always live. Keep Saturn Client branding and real descriptions.
- **Caveat:** never persist a copied module catalog — it will drift from registered modules and silently edit the wrong setting.

### SP-44 — HealthIndicatorProfiles
- **Purpose:** ship ready-made presets for the implemented health indicator module.
- **Settings:** preset name, entity filters, display mode, thresholds, colour style.
- **Build from:** `HealthIndicatorsModule` + archetype J.
- **Mechanism:** add an `ActionSetting` or `ModeSetting` that calls `Setting.reset()` for the default profile and then writes a named profile into a dedicated config file; render through the existing `OverlayRenderEvent` path.
- **Caveat:** keep it standalone. It must not become an AutoTrap dependency or reuse trap target state; the shipped module is independently inspired by Health Indicators by AdyTech99.

---

## 6. Fast combinations worth remembering

- **Aim + swing + slot swap:** `RotationSettings` → `RotationRaycast` → `SlotSelection` → `AttributeSwap.attackWithSlot`.
- **Predict + place + cleanup:** `FallPrediction`/`ProjectileTrajectory` → `BlockInteractionController` → `PlacedFluidTracker` → second-phase pickup.
- **Score + yield:** damage estimator → public `busy/allows*` API → other module skips that tick.
- **Event + input window:** `AttackEvent`/`PreTickEvent` → tick window fields → `InputEvent` rewrite → reset.
- **Data + HUD:** event counters/estimates → `PlacedHudElement` → `Renderer2D`/`SdfPipeline` → `HudPlacement` persistence.
- **One-shot item:** `KeyThrowModule` subclass → item predicate → optional rotation gate → auto-disable and restore.
- **Command bind:** archetype G → no state, notification off, action in `onEnable()`.

---

## 7. New-module acceptance checklist

Before calling a new module done:

1. `Module` constructor has an explicit `Category` and a unique name; registered in `ModuleManager.init()` at the right order.
2. Every setting is persisted correctly; duplicate names/occurrence suffixes are understood; no `ActionSetting` expected to persist.
3. `onDisable()` clears rotations, input overrides, packet queues, dummy state, HUD animations and `SlotSelection` ownership.
4. `alwaysListening()` handlers self-gate; all mixins call a self-gating module method and are listed in `saturnclient.client.mixins.json`.
5. World/player identity, alive/spectator/container guards and `Gameplay.canAct` are present.
6. Rotation priority and event priority are documented in the module and do not collide unexpectedly with §1.3/§1.4.
7. Config files load/unload without enabling the module unexpectedly; HUD placement is clamped by `HudPlacement`.
8. Tested in single player with: another aim module enabled, another slot-swapping module enabled, inventory open, world change, death/respawn, and `TimerModule` boosted.
9. If a class was renamed, add a `ConfigManager.load()` legacy remap instead of losing user settings.
10. Update `docs/MODULES.md` with settings, mechanism, wiring, quirks and a reinterpretation line; add any new reusable recipe to this file.
11. Give the module a real one-liner description; the client menu reads it directly. If the GUI changes, follow R13 so it stays bound to live modules/settings and Saturn Client branding.
