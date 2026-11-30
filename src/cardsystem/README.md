# Standalone Card System

A run-based, game-independent card subsystem for Mantis Space Invaders. This folder is designed to be copied into the game's `src/cardsystem/` directory later. It does not import the project's `engine`, `entity`, `item`, `gear`, `screen`, or `shop` packages.

## Main design

- 8 loadout slots for the current ship.
- Newly collected cards auto-equip while an empty slot exists.
- A ninth unique card stays in the collection, unequipped and inactive.
- Every duplicate stackable card copy occupies its own loadout slot when auto-equipped; each equipped copy adds one stack of its effect.
- If the eight-slot loadout is full, additional copies remain owned but stored until the player equips them manually.
- Only equipped cards provide effects; unequipped cards remain inactive.
- Reward milestones are every 2 completed levels: 2, 4, 6, 8, ... while another level remains
- Every reward presents exactly 2 different card choices; the player selects 1.
- Standard rarity weights per choice: Common 70%, Rare 23%, Epic 6%, Legendary 1%.
- Secret cards are checked separately and only enter the draw when required Luck Blessings stacks are equipped.
- Griffin Blessing and Doom must be equipped to work; Doom is deliberately activated and consumed only after a valid forward boss jump.
- All collection, effects and temporary allies are run-scoped and cleared by `endRun()`.

## Compact runtime structure

The runtime implementation stays at nine Java files:

| File | Responsibility |
|---|---|
| `CardSystem.java` | Lifecycle, active-run state and main facade |
| `CardAPI.java` | Public API, event models, projectile/laser geometry and temporary-ally controller |
| `CardCatalog.java` | Card definitions, effects, rarities and stack limits |
| `CardManager.java` | Run collection, auto-equip, equipped-card buff aggregation and effective attribute snapshots |
| `CardLoadout.java` | Eight-slot loadout operations |
| `CardRewardSystem.java` | Reward schedule, rarity rolls and secret eligibility |
| `CardEffectEngine.java` | Advanced proc rolls and projectile/laser/ally mechanics; base buff aggregation is owned by CardManager |
| `CardUI.java` | Pixel-style reward/collection/loadout drawing and tooltips |
| `CardIntegration.java` | Optional game-facing callback helpers; no game imports |

Advanced mechanics are represented as complete, deterministic module-level outcomes. The host still has to apply those outcomes to the real game world (spawn bullets, draw beam sprites, update entity sprites, subtract target health, restore player HP and change level) when the main integration is written.

## Advanced mechanics

- **Ricochet Rounds:** every projectile receives a tracker while the card is equipped; the first eligible bounce is guaranteed (no RNG roll). Each additional equipped copy adds one bounce, up to a four-bounce cap. The tracker remembers every target already hit and selects the nearest valid living hostile (including diagonal/boss targets) within range.
- **Triple Space Shot:** generates a normalized spread pattern with 3, 4 or 5 projectile directions based on equipped stacks.
- **Laser Conversion:** reusable hold-to-charge controller; charge duration is 3 seconds and is reduced by 250 ms for each additional stack (2 seconds at the current five-stack cap; hard floor 1.5 seconds). A successful release returns a piercing beam segment with range, width and damage multiplier. The beam can report all intersected living hostiles in near-to-far order.
- **Lifesteal:** rolls once per enemy defeat, reports whether it triggered and clamps the restored amount to the player's missing health. In the Mantis host, one restored health unit maps to one life, capped at three.
- **Necromancy:** a successful proc creates a run-managed temporary ally from a primitive enemy blueprint. The controller tracks its 8-second lifetime, health, attack cooldown, target acquisition, chase/follow movement and attack actions. A maximum of 3 active allies prevents unbounded entity accumulation.
- **Griffin Blessing:** adds +2 to every supplied ship base-stat entry only while equipped; the host must supply unmodified base stats.
- **Doom:** selects the nearest configured boss level strictly greater than the current level, never moves backward, and consumes the card only after a valid destination is found. Its activation key is configurable in Controls (default F).

## Quick start

```java
import cardsystem.CardAPI;
import cardsystem.CardSystem;
import java.util.LinkedHashMap;
import java.util.Map;

CardSystem cards = new CardSystem();
cards.initialize();

Map<String, Double> baseStats = new LinkedHashMap<String, Double>();
baseStats.put("movementSpeed", 2.0);
baseStats.put("firingRate", 1.33);
baseStats.put("bulletDamage", 1.0);

cards.startRun(new CardAPI.ShipProfile("standard", "Standard", baseStats));
CardAPI api = cards.getAPI();

CardAPI.RewardOffer offer = cards.onLevelCompleted(completedLevel);
if (offer != null) api.chooseReward(0);

cards.endRun();
```

## Runtime status

```java
CardAPI.SystemStatus status = cards.getAPI().getStatus();
boolean initialized = status.isInitialized();
boolean running = status.isRunning();
int activeAllies = status.getActiveAllies();
```

## Replaceable artwork

Card artwork is packaged under `res/cardsystem/assets/` so it is available from the runtime classpath even when the game's working directory is outside the repository.

1. Replace a PNG in `res/cardsystem/assets/icons/` while keeping its filename, or add a new PNG.
2. If the filename changes, update `res/cardsystem/assets/card-art.properties`.
3. Call `CardUI.loadAssets()` once at screen/subsystem setup; the UI loads the mapping from the classpath and caches decoded images.
4. Missing or unreadable artwork falls back to the built-in pixel icon.

The same mapped artwork is used by reward, collection, loadout and tooltip rendering.

## Central buff and attribute management

`CardManager` now owns the equipped-card modifier snapshot and effective attribute view. It recalculates only when collection, loadout or ship profile changes, then caches the result for subsequent reads.

- `CardAPI.getActiveEffects()` returns typed card modifiers (fire rate, projectile size/speed, durations, score, Luck, Ricochet, Laser, Lifesteal, Triple Shot, Necromancy and Griffin state). Ricochet's legacy `getRicochetChance()` returns 1.0 when equipped and 0.0 otherwise; activation is guaranteed.
- `CardAPI.getEffectiveBaseStats()` returns the host's supplied base stats after equipped Griffin Blessing adds +2 to every supplied stat.
- `CardAPI.getEffectiveAttributes()` combines those effective base stats with namespaced `card.*` values, such as `card.fireRateMultiplier` and `card.ricochetChance`.

Example:

```java
Map<String, Double> attributes = api.getEffectiveAttributes();
double cardFireRate = attributes.get("card.fireRateMultiplier");
Map<String, Double> baseStats = api.getEffectiveBaseStats();
```

This gives the host one consistent manager-derived view without overwriting the game's original Ship attributes. The manager owns the calculations; the host decides how to apply the returned values to its gameplay objects.

## Run tests

Windows PowerShell: `.\run-tests.ps1`

macOS/Linux: `./run-tests.sh`

The scripts compile with Java 8 source/target compatibility and run six independent suites. They cover lifecycle, loadout, rewards, baseline effects, advanced mechanics and runtime diagnostics.

## Integration boundary

The module compiles and tests without the main game. `CardIntegration.Host` provides optional callback helpers for applying modifiers, restoring health, handling allied actions, firing a beam, redirecting projectiles, spawning a spread-shot pattern and changing levels. The host remains responsible for translating those returned values/actions into the game's actual entities and rendering. See `INTEGRATION.md`.


## Persistence and Continue

Card collection, equipped copies and active card effects are run-only in-memory state. They carry across levels while the same game process remains open, but are not serialized into the Continue save. Closing the application and loading Continue starts the resumed run without its previous card collection or loadout. Permanent currencies, gear and other separately persisted progression are unaffected. This is intentional for the current Card System integration.
