# Minimal Host Integration

The `cardsystem` package contains no imports from the Mantis game packages. It uses a host adapter so the eventual integration can be kept to a few controlled calls.

## 1. Start and end a run

```java
CardSystem cards = new CardSystem();
cards.initialize();

Map<String, Double> baseStats = new LinkedHashMap<String, Double>();
baseStats.put("movementSpeed", 2.0);
baseStats.put("firingRate", 1.33);
baseStats.put("bulletDamage", 1.0);
cards.startRun(new CardAPI.ShipProfile("standard", "Standard", baseStats));

// On cash-out, defeat, or when starting a new run:
cards.endRun();
```

Use the host's actual base-stat values when constructing `ShipProfile`. Griffin Blessing adds +2 to every key in that map while equipped.

## 2. Level-completion reward

Call once after a level has been completed:

```java
CardAPI.RewardOffer offer = cards.onLevelCompleted(completedLevel);
if (offer != null) {
    // Render offer.getChoices() with CardUI.
    // On player selection:
    cards.getAPI().chooseReward(selectedIndex); // 0 or 1
}
```

The schedule is every three completed levels. The module prevents the same completed level from paying twice and preserves a pending offer if the host asks for it again.

## 3. UI and hitboxes

```java
CardUI cardUI = new CardUI();
cardUI.loadAssets(new File("src/cardsystem"));
List<Rectangle> cardBounds = cardUI.drawRewardScreen(
    graphics, cards.getAPI().getPendingReward(), 0, 0, 540, 720, hoveredIndex);
```

Use `findHoveredChoice(...)` to map mouse coordinates to choice index. Call `chooseReward(index)` on click. `CardUI` is a renderer only; the host owns the screen lifecycle and input loop.

## 4. Synchronize equipped effects

Implement `CardIntegration.Host` in one small adapter owned by the game integration layer. Call `CardIntegration.synchronize(api, host)` after a card is equipped/unequipped, after a ship changes, or at the start of a level. Do not recalculate modifiers every frame; `CardSystem` caches the snapshot until card state changes.

The host maps the snapshot to its own Ship, Bullet, Item, score and ability classes.

## 5. Enemy defeat events

Call once per enemy defeat:

```java
CardIntegration.onEnemyDefeated(api, host, enemyArchetypeId);
```

The host receives optional Lifesteal and Necromancy outcomes. Necromancy returns an archetype ID and duration; the host owns actual ally creation, collision and rendering.

## 6. Ricochet and laser hooks

- `api.createRicochetTracker()` rolls the equipped Ricochet chance. It returns `null` when no ricochet occurs; otherwise call `rememberInitialHit(firstHitEnemyId)` and use `recordBounce(targetId)` for each redirected target. This prevents bouncing back to an enemy already hit by the projectile.
- `api.createLaserCharge()` returns a disabled controller if Laser Conversion is not equipped. While firing is held, call `press(nowMillis)` once and check `isCharged(nowMillis)`; on release call `release(nowMillis)`.
- For the triple-shot card, read `api.getActiveEffects().getSpreadProjectiles()` when creating a shot.

The host still owns projectile movement, collision, actual beam rendering and targeting.

## 7. Doom

```java
CardAPI.DoomResult result = CardIntegration.activateDoom(
    api, host, currentLevel, configuredBossLevels);
```

Only an equipped Doom card can activate. The result selects the nearest boss level strictly greater than the current level. Successful activation consumes Doom and asks the host to transition. Past boss levels are ignored.

## 8. Independence guarantee

This folder does not require edits to `Core.java`, `GameScreen.java`, `Ship.java`, `ItemAPI.java`, `GearSystem.java`, or the shop to compile or run its tests. Those files are only touched later when the team chooses to integrate the `CardIntegration.Host` adapter and event calls.
