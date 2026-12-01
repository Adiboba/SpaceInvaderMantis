# Card Catalog and Initial Balance

Values are starting points for playtesting, not final balance.

## Standard cards

| Card | Rarity | Per-stack effect | Max stacks |
|---|---|---|---:|
| Rapid Fire Circuit | Common | +12% firing rate | 5 |
| Heavy Rounds | Common | +30% projectile size | 5 |
| Velocity Rounds | Rare | +7% projectile speed | 5 |
| Shield Capacitor | Rare | +10% Shield duration | 5 |
| Cryo Amplifier | Rare | +10% Freeze duration | 5 |
| Score Matrix | Rare | +5% score | 5 |
| Luck Blessings | Rare | +1 Luck while equipped | 5 |
| Ricochet Rounds | Epic | Guaranteed first bounce; +1 maximum bounce per equipped copy, capped at 4 | 5 |
| Laser Conversion | Epic | Enables hold-to-charge piercing beam; extra stacks shorten charge by 250 ms | 5 |
| Lifesteal | Epic | +5% chance to restore 1 missing health after an enemy defeat | 5 |
| Triple Space Shot | Legendary | 3-way shot; additional stacks add one projectile | 3 |
| Necromancy | Legendary | +3% chance to create the defeated enemy as an ally for 8 seconds | 5 |

## Secret cards

| Card | Requirement | Effect | Stackable |
|---|---:|---|---|
| Griffin Blessing | 2 equipped Luck | +2 to every supplied base stat of the active ship | No |
| Doom | 4 equipped Luck | Deliberately activate to jump to the nearest future boss level; consumed on success | No |

Secret chance is checked separately for each reward choice: Griffin 0.5%, Doom 0.1%. Equipped Luck is required; owned-but-unequipped Luck contributes zero.

## Reward schedule and rarity

- Rewards occur at completed levels 2, 4, 6, 8, ... while another level remains
- Each reward contains up to three different choices; select one.
- The eight-slot loadout uses one slot per equipped copy. Duplicate cards appear in separate slots, and only equipped copies count toward effects and Luck.
- Each choice rolls: Common 70%, Rare 23%, Epic 6%, Legendary 1%.
- Secret chances are checked separately before standard rarity selection.
- The standard rarity distribution is independent of the secret-card checks.
- Doom uses the configurable **Activate Doom** key binding (default F).

## Advanced mechanics

### Ricochet Rounds

- Every projectile fired while at least one copy is equipped receives a Ricochet tracker; there is no activation chance roll.
- The first eligible bounce is guaranteed when another valid target is within 220 pixels.
- Each additional equipped copy adds one maximum bounce. Maximum bounces are capped at 4, so 1/2/3/4/5 copies grant 1/2/3/4/4 bounces.
- The tracker remembers the first hit and every subsequent target. It selects the nearest alive hostile candidate within the supplied maximum distance; diagonal targets and bosses are included through Euclidean distance.
- Dead, friendly and already-hit targets are ignored.

### Triple Space Shot

- 1 stack = 3 projectiles; 2 = 4; 3 = 5.
- Directions are distributed symmetrically around the host-provided aim vector across a 40-degree total spread.
- The API returns normalized directions and the origin; the host creates the actual game bullets.

### Laser Conversion

- Base charge: 3,000 ms.
- Each stack after the first reduces charge by 250 ms, minimum 1,500 ms.
- Releasing before fully charged cancels the shot. A successful release creates one beam and resets the controller for another charge cycle.
- Default beam plan: 900 range, 18 width and 1.5 damage multiplier; the host can override these values when releasing.
- Beam collision queries return every living hostile intersected by the line segment, sorted from nearest to farthest, allowing piercing behaviour.

### Lifesteal

- Rolled once per enemy defeat, not per bullet hit.
- Chance is 5% per equipped stack, capped at 50%.
- A successful proc restores 1 health, capped at the player's missing health. No roll is wasted at full health.

### Necromancy

- Chance is 3% per equipped stack, capped at 30%.
- The host supplies an `EnemyBlueprint` containing archetype ID, position, max health, attack damage, movement speed, attack interval, attack range and aggro range.
- A successful proc creates a module-managed ally for 8,000 ms. It tracks health, lifetime, nearest-hostile targeting, chase movement, player-follow movement and attack cooldown/actions.
- Maximum 3 active allies per run (a provisional safety/balance cap). The host applies returned `AllyAction` values to its displayed entities and collision/health model.

### Griffin Blessing and Doom

- Griffin adds +2 to every key in the host-supplied BASE stat map while equipped. Do not pass already card/item-modified values.
- Doom requires equipped status, selects the smallest configured boss level greater than the current level, and consumes itself only after a valid forward destination is found.


## Temporary artwork

All 14 current card IDs have temporary pixel-art PNG icons packaged in `res/cardsystem/assets/icons/`. The images are placeholders and can be swapped through `assets/card-art.properties` without changing the Java definitions or effect logic.
