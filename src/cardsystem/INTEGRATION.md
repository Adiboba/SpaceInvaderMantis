# Advanced Host Integration

The module contains no imports from Mantis game packages. The host passes primitive snapshots and applies returned results to the actual game objects.

## Start/end lifecycle

Create and initialize one `CardSystem` per game application. Call `startRun(ShipProfile)` at the beginning of a run and `endRun()` after cash-out, defeat or a new run. Run state, pending rewards and temporary allies are cleared by `endRun()`.

## Synchronize modifiers

Call `CardIntegration.synchronize(api, host)` after card/loadout changes, ship changes and at level start. Pass unmodified ship base stats into `ShipProfile`; Griffin Blessing adds +2 to all keys while equipped.

## Reward

Call `cards.onLevelCompleted(completedLevel)` after level completion. At levels 2, 4, 6, 8, ... it returns two choices when the player continues to another level. The final campaign level does not show a reward screen. Render with `CardUI`, then call `api.chooseReward(choiceIndex)` once.

## Ricochet Rounds

1. Create a tracker per player projectile with `api.createRicochetTracker()`; `null` means Ricochet Rounds is not equipped. There is no random activation roll.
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


## Mantis host implementation

The current Mantis game adapter connects the advanced cards to live gameplay:

- Luck Blessings contributes equipped copies to the existing secret-reward eligibility and chance checks.
- Ricochet Rounds gives every player projectile a tracker while equipped. The first eligible bounce is guaranteed; each extra equipped copy adds one bounce, up to four. Projectiles seek the nearest unhit hostile within 220 pixels after a collision, including a nonlethal hit on a multi-hit enemy and boss targets.
- Triple Space Shot calls the module's normalized 3/4/5-direction pattern and spawns actual projectiles along those directions.
- Laser Conversion replaces normal fire while equipped: hold the configured Shoot key to charge, release to fire a piercing beam. The charge is 3 seconds at one copy and falls by 250 ms per additional copy.
- Lifesteal rolls once per normal or bonus-enemy defeat and restores one missing run life, capped at the standard three-life limit.
- Necromancy creates up to three temporary allies from defeated enemies. They follow or pursue targets, attack hostiles, render as friendly ships and expire after 8 seconds.
- Griffin Blessing applies +2 to every base-stat key supplied by Core: movement speed, firing rate and bullets per shot.
- Doom is activated with the configurable **Activate Doom** control (default F) during gameplay. It consumes the equipped card and advances to the nearest future boss level (5, 10, 15 or 20).

Duplicate stackable copies each occupy their own one of eight loadout slots. A copy picked while the loadout is full remains stored; opening Cards while paused allows one stored copy at a time to be equipped with Enter. Backspace removes one equipped copy at a time.


## Persistence contract

Card state is intentionally run-only and remains in memory across level transitions. It is not written to the Continue save; restarting the application and resuming a run therefore starts without the previous card collection, loadout or effects.
