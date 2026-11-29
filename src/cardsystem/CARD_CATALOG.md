# Card Catalog and Initial Balance

All values in this document are starting values for playtesting, not final balance.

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
| Ricochet Rounds | Epic | +10% ricochet chance and +1 bounce | 5 |
| Laser Conversion | Epic | Enables a 3-second laser charge; extra stacks shorten charge by 250 ms | 5 |
| Lifesteal | Epic | +5% chance to restore 1 health after an enemy defeat | 5 |
| Triple Space Shot | Legendary | 3-way shot; additional stacks add one projectile | 3 |
| Necromancy | Legendary | +3% chance to summon the defeated enemy as an ally for 8 seconds | 5 |

## Secret cards

| Card | Requirement | Effect | Stackable |
|---|---:|---|---|
| Griffin Blessing | 2 equipped Luck | +2 to every base stat supplied for the active ship | No |
| Doom | 4 equipped Luck | Manually activate to jump to the nearest future boss level; consumed on success | No |

Secret appearance chance is checked separately for each reward choice:

- Griffin Blessing: 0.5% when at least 2 Luck Blessings stacks are equipped.
- Doom: 0.1% when at least 4 Luck Blessings stacks are equipped.

If the required Luck card is collected but not equipped, it contributes zero Luck. An owned non-stackable Secret Card is not offered again. Doom is consumed after a successful forward jump and may become eligible again if the player still meets its Luck requirement and another reward is reached.

## Reward schedule and rarity weights

- A reward is generated after every third completed level: 3, 6, 9, 12, ...
- Exactly two distinct cards are offered; select one.
- Each choice has its own standard rarity roll: Common 70, Rare 23, Epic 6, Legendary 1 (out of 100).
- The Secret Card checks happen before the standard rarity roll. If no Secret Card procs, the normal four-tier roll is used.
- The two choices in one offer cannot be the same card ID.

## Stacking and loadout rules

- The loadout has exactly 8 slots.
- One card ID occupies one slot regardless of its stack count.
- First acquisition auto-equips if a slot is available.
- A stackable duplicate increments its existing count up to the card's maximum.
- A non-stackable duplicate is rejected.
- If all 8 slots are occupied, a new card is still collected but remains unequipped and inactive.
- Unequipped cards do not contribute combat effects or Luck.
- Players can move, equip and unequip owned cards through `CardAPI`.

## Specific behaviour notes

- Ricochet: every equipped stack contributes 10% chance; successful ricochet chains are capped at 3 bounces. A projectile tracker prevents hitting the same target twice.
- Laser: base charge is 3,000 ms. Each stack after the first reduces charge by 250 ms, to a minimum of 1,500 ms.
- Lifesteal: the roll is made once when an enemy is defeated, not per bullet hit; a success returns 1 health to the host.
- Triple Space Shot: 3 projectiles at one stack, 4 at two, 5 at three.
- Necromancy: the host receives an ally-summon request with the defeated enemy's archetype ID and an 8,000 ms duration.
- Griffin Blessing: applied to the active ship's base-stat map only while equipped. The host supplies the stat map; all supplied stat entries receive +2.
- Doom: requires the card to be equipped. It picks the smallest configured boss level strictly greater than the current level. If none exists, it does not activate or consume the card.
