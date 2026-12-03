# Code metrics: week 9 vs now (Lab 11)

Lab 11 measured the week-9 game (`b7ffbb3`, the version our second half
started from). This repeats the same measurements on our own code, so we can
see what three sprints of changes did to it.

| | Week 9 (`b7ffbb3`, Oct 28) | Now (`main` `c059891`, Dec 3) |
|---|---|---|
| Source files | 80 | 113 |
| Classes (nested ones counted separately) | 133 | 211 |
| Methods | 1,092 | 1,893 |
| Lines of code (no blanks or comments) | 10,607 | 16,959 (+60%) |
| Average CC per method | 2.85 | 2.89 |
| Methods with CC over 10 | 38 (3.5%) | 76 (4.0%) |
| Methods with CC over 20 | 10 | 16 |
| Highest CC | 46 | 75 |
| Average WMC per class | 23.3 | 25.9 |
| Average CBO | 3.50 | 3.62 |
| Average RFC | 25.9 | 28.1 |
| Average LCOM | 48.3 | 62.5 |
| Classes with WMC over 50 | 18 | 31 |
| Highest DIT / NOC | 2 / 10 | 2 / 14 |

## What the numbers say

**The new code is in good shape.** The game grew by 60%, but the average
method is no more complex than before. The 78 classes we added are simpler and
less coupled than the ones we inherited: average WMC 23.4 against 27.3, and
CBO 2.97 against 4.00.

| Package | Classes | Methods | Avg CC | Highest CC | Methods over 10 | Avg CBO |
|---|---|---|---|---|---|---|
| `gear` (gacha and attachments) | 16 | 84 | 2.45 | 18 | 2 | 2.56 |
| `cardsystem` | 36 | 360 | 2.26 | 26 | 11 | 3.00 |

**`GameScreen` is where the complexity went.** Every one of our 9 members
changed it in the second half: 20 of our PRs and 24 of the 63 commits on main
touch it. It is now the most complex class in the game:

| Class | WMC | CBO | RFC | LCOM |
|---|---|---|---|---|
| `screen.GameScreen` | 206 → **445** | 45 → **76** | 287 → **510** | 287 → **1,339** |
| `engine.DrawManager` | 186 → 236 | 33 → 38 | 228 → 279 | 2,775 → 3,999 |
| `screen.ShopScreen` | 197 → 206 | 19 → 22 | 201 → 222 | 710 → 886 |
| `screen.ShipSelectScreen` | 193 → 205 | 12 → 12 | 178 → 181 | 314 → 343 |
| `engine.PurchaseManager` | 161 → 161 | 15 → 15 | 165 → 165 | 593 → 593 |
| `screen.GachaScreen` | new: 158 | 20 | 142 | 262 |
| `screen.GearScreen` | new: 136 | 18 | 139 | 297 |
| `item.ItemSystem` | 120 → 124 | 19 → 19 | 139 → 142 | 282 → 307 |
| `engine.AchievementManager` | 104 → 115 | 5 → 5 | 103 → 109 | 55 → 55 |
| `cardsystem.CardSystem` | new: 114 | 26 | 114 | 651 |

Each new feature (cards, gear set bonuses, new bosses and boss intros, blocks,
the freeze item, pause and countdown changes) hooked itself into `GameScreen`, mostly into `update()`.
That one method went from CC 46 to **75**, the highest in the code. This is the
code-level side of risk SCRUM-110 (large PRs on shared files): a class that
everyone has to edit is where merge conflicts and regressions come from.

The most complex methods now:

| CC | Method | Week 9 |
|---|---|---|
| 75 | `GameScreen.update` | 46 |
| 38 | `WarpIn.drawWarp` | 38 |
| 38 | `ItemDefinitions.validateDefinitions` | 38 |
| 35 | `Core.main` | 18 |
| 34 | `GachaScreen.handleKeys` | new |
| 33 | `GearScreen.handleKeys` | new |
| 30 | `GameScreen.draw` | 24 |
| 29 | `GameScreen.manageCollisions` | 23 |

The two new `handleKeys` methods (gacha and gear screens) are ours, and both
are one long chain of key checks across several screen modes.

## What we would do next

Not before the Dec 8 demo, because a late refactor is exactly what risk
SCRUM-112 warns about. As follow-up tickets:

1. Split `GameScreen.update()` into one call per feature (cards, gear, items,
   bosses), each in its own class, so a new feature adds a line instead of
   another branch inside `update()`.
2. Split `GachaScreen.handleKeys` and `GearScreen.handleKeys` into one method
   per screen mode.
3. Add a review rule to CONTRIBUTING: a PR that pushes a method above CC 15
   says why in the PR description.

## Files here

- `ck-week9.csv`, `ck-now.csv`: CK metrics for every class (WMC, DIT, NOC, CBO, RFC, LCOM).
- `cc-over-10-week9.csv`, `cc-over-10-now.csv`: every method with CC over 10.
- `ck_metrics.py`: the script that makes the CK tables. Its comment explains
  how each number is counted.

CC per method comes from [lizard](https://github.com/terryyin/lizard). The CK
script's WMC matches lizard's totals to within 3 points on every file. Both
versions were measured the same way, so the before/after comparison is fair.
The absolute numbers can differ a little from IntelliJ's, because each tool
counts slightly differently.

## How to measure again

From the repo root (on Windows, use `py` instead of `python`):

```
python -m pip install lizard javalang
python -m lizard -l java --csv -o cc-now-full.csv src
python docs/process/metrics/ck_metrics.py src docs/process/metrics/ck-now.csv
```

For week 9, run the same commands in a checkout of the class repo at `b7ffbb3`:

```
git clone https://github.com/oh-gnues/Invaders-SDP-23621.git week9
cd week9
git checkout b7ffbb3
```
