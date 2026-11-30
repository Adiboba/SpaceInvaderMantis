# Advanced Host Integration

The module contains no imports from Mantis game packages. The host passes primitive snapshots and applies returned results to the actual game objects.

## Start/end lifecycle

Create and initialize one `CardSystem` per game application. Call `startRun(ShipProfile)` at the beginning of a run and `endRun()` after cash-out, defeat or a new run. Run state, pending rewards and temporary allies are cleared by `endRun()`.

## Synchronize modifiers

Call `CardIntegration.synchronize(api, host)` after card/loadout changes, ship changes and at level start. Pass unmodified ship base stats into `ShipProfile`; Griffin Blessing adds +2 to all keys while equipped.

## Reward

Call `cards.onLevelCompleted(completedLevel)` after level completion. At levels 2, 4, 6, 8, ... it returns two choices. Render with `CardUI`, then call `api.chooseReward(choiceIndex)` once.

## Ricochet Rounds

1. Create a tracker per player projectile with `api.createRicochetTracker()`; `null` means the chance roll failed or the card is not equipped.
2. On the projectile's original enemy collision, call `tracker.rememberInitialHit(enemyId)`.
3. On every bounce, provide current projectile position and candidate `CombatTarget` snapshots to `CardIntegration.selectRicochetTarget(...)` (or `tracker.selectNextTarget(...)`).
4. The module filters dead/friendly/already-hit targets, selects the nearest valid target within `maxDistance`, records the bounce and returns the chosen target. The host changes the projectile's velocity toward that target.

## Triple Space Shot

On each firing event, call `CardIntegration.createProjectilePattern(...)`. The returned `ProjectilePattern` contains an origin and normalized direction vectors. Spawn one existing game projectile for each direction. The pattern has 3/4/5 directions based on equipped stacks.

## Laser Conversion

Create one `LaserCharge` controller for the current equipped state. Its current five-stack maximum charge reduction produces a 2-second charge (the controller has a 1.5-second hard floor if the stack cap is raised). Call `press(nowMillis)` when fire is pressed; use `getChargeProgress()` for UI feedback; call `CardIntegration.releaseLaser(...)` when fire is released. A successful release returns a `LaserBeam` line segment. Use `beam.findHitTargets(candidates)` for near-to-far piercing collision queries, then apply the beam damage and render it in the host.

The controller is reusable: a successful release resets it for another full charge. Recreate it if the card is unequipped or the run/ship changes.

## Lifesteal and Necromancy

On each enemy defeat, create an `EnemyBlueprint` from the defeated enemy's archetype and combat data. Call the full overload:

```java
CardIntegration.onEnemyDefeated(api, host, enemyBlueprint,
    nowMillis, playerHealth, playerMaxHealth);
```

The module performs the Lifesteal roll and health clamp, then attempts Necromancy. On a successful Necromancy proc, it creates a run-managed `TemporaryAlly` and passes it to `Host.spawnManagedAlly`.

Call `CardIntegration.updateAllies(...)` each frame/fixed update with current player coordinates and living hostile target snapshots. It returns `AllyAction` records (`MOVE_TO_TARGET`, `FOLLOW_PLAYER`, `ATTACK`, `IDLE`, `EXPIRED`) for the host to apply. The host must render the ally, resolve returned attack damage against its target, and remove the visible entity when it receives `EXPIRED`. The controller itself tracks ally health, duration, attack cooldown, target selection and movement intent. `TemporaryAlly.takeDamage(...)` can be used to update its module-side health when the displayed ally is hit.

The older `onEnemyDefeated(api, host, enemyTypeId)` overload remains for legacy adapters but only returns a simple archetype/duration event; use the full overload for managed ally behaviour.

## Griffin Blessing and Doom

Griffin's +2 base-stat results are available through `api.getEffectiveBaseStats()`. Doom is deliberately activated through `CardIntegration.activateDoom(...)`; the module only returns a forward boss destination and consumes the equipped single-use card after a valid destination exists.

## Boundary

The Card System handles mechanics and returns data/actions. The host still applies projectile spawning/velocity, beam rendering and damage, player health changes, actual enemy-ally sprite creation/removal, collision, and level transitions. No host game class is imported by this package.


## Central buffs and attributes

`CardManager` owns equipped-card buff aggregation and caches the derived snapshot. The host should read the public API rather than reaching into the manager:

- `api.getActiveEffects()` for typed multipliers and advanced-effect configuration.
- `api.getEffectiveBaseStats()` for ship base stats after Griffin Blessing.
- `api.getEffectiveAttributes()` for one combined map containing host base attributes plus namespaced `card.*` modifiers.

Call these after card/loadout/ship changes or read them normally; the manager invalidates its cache when state changes. The host must apply the returned values to game objects.


## Current host integration (Phase 2)

The host application now owns one `CardSystem` instance in `engine.Core`. It is initialized once, started for a new run, retained when the in-memory SavedRun is continued, and ended when the run finishes, is cashed out, or is lost.

After a successfully cleared level, Core calls `CardAPI.onLevelCompleted(completedLevel)`. Rewards occur on completed levels 2, 4, 6, ... . The final campaign level does not open a reward because no later stage remains in the current 20-level campaign. Each offer contains two choices; the selected card is auto-equipped if a loadout slot is available.

`screen.CardSystemScreen` renders the reward choice and the collection/loadout manager. The between-level `CashOutScreen` shows an eight-slot loadout preview and opens card management with the C key or the CARDS button. The screen returns to the same cash-out decision afterward.

Host files touched in this phase: `engine/Core.java`, `engine/DrawManager.java`, `screen/CashOutScreen.java`, plus the new `screen/CardSystemScreen.java`. No gameplay stat, projectile, item-duration, ally, or laser effects are applied to live gameplay in this phase; those remain a later integration milestone.
