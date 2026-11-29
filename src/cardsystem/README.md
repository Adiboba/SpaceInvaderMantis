# Standalone Card System

A run-based, game-independent card subsystem for Mantis Space Invaders. This folder is designed to be copied into the game's `src/cardsystem/` directory later. It does not modify or import the project's `engine`, `entity`, `item`, `gear`, `screen`, or `shop` packages.

## Main design

- 8 loadout slots for the current ship.
- Newly collected cards auto-equip while an empty slot exists.
- A ninth unique card stays in the collection, unequipped and inactive.
- Duplicate stackable cards increase the existing stack and still use one slot.
- Griffin Blessing and Doom are non-stackable Secret Cards.
- Only equipped cards provide effects. Unequipped cards remain inactive.
- Reward milestones are every 3 completed levels: 3, 6, 9, 12, ...
- Every reward presents exactly 2 different card choices; the player selects 1.
- Standard rarity weights per choice: Common 70%, Rare 23%, Epic 6%, Legendary 1%.
- Secret cards are checked separately and only enter the draw when the required Luck Blessings stacks are equipped.
- All card ownership and effects are run-scoped and reset at `endRun()`.

## Small source footprint

The runtime implementation is intentionally consolidated into nine Java files:

| File | Responsibility |
|---|---|
| `CardSystem.java` | Lifecycle and main facade |
| `CardAPI.java` | Public API and immutable view objects |
| `CardCatalog.java` | Card definitions, effects, rarities and stack limits |
| `CardManager.java` | Run collection, auto-equip and ownership |
| `CardLoadout.java` | Eight-slot loadout operations |
| `CardRewardSystem.java` | Reward schedule, rarity rolls and secret eligibility |
| `CardEffectEngine.java` | Equipped-only effect calculations and proc state |
| `CardUI.java` | Pixel-style reward/collection/loadout drawing and tooltips |
| `CardIntegration.java` | Game-facing callbacks; no game imports |

Tests are kept in `tests/` and do not require JUnit or other dependencies.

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

// Called after each completed level. Returns an offer at 3, 6, 9, ...
CardAPI.RewardOffer offer = cards.onLevelCompleted(completedLevel);

// The UI shows offer.getChoices(); selecting one adds it to the run collection.
if (offer != null) {
    api.chooseReward(0); // choose first option; valid indices are 0 and 1
}

// Call when the run ends (cash out, defeat, or a new run begins).
cards.endRun();
```

`CardAPI.grantCard(id)` is an explicit host/test entry point for future reward events. Normal progression should use the scheduled `RewardOffer` and `chooseReward` flow.

## Status diagnostics

```java
CardAPI.SystemStatus status = cards.getAPI().getStatus();
boolean initialized = status.isInitialized();
boolean running = status.isRunning();
boolean ready = status.isReady();
```

States are `NOT_INITIALIZED`, `INITIALIZED_IDLE`, and `RUNNING`. `isReady()` means the catalogue/API has initialized; use `isRunning()` to check for an active run.

## Artwork is replaceable without Java edits

1. Put a PNG in `assets/icons/`.
2. Map the card ID to the relative path in `assets/card-art.properties`.
3. Keep the stable card ID unchanged.

Example:

```properties
rapid_fire_circuit=icons/my-new-fire-icon.png
```

`CardUI` caches loaded images and draws a generated pixel-style fallback if an image is missing. Replace an icon file or change the mapping; no gameplay code changes are required.

## Run tests

Windows PowerShell:

```powershell
.\run-tests.ps1
```

macOS/Linux:

```bash
./run-tests.sh
```

The scripts compile against Java 8 language/API compatibility and run five standalone test suites (currently 132 assertion checks).

## Important integration boundary

The module is independent, not automatically wired into the game. The host must implement `CardIntegration.Host` and forward calculated modifiers, temporary ally events, health restoration and Doom's level jump to its own gameplay classes. See `INTEGRATION.md`.
