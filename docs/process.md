# How Team Mantis runs the second half

What our process is, what happened in each sprint, what we changed after the
professor's feedback, and what we would do differently. Numbers come from
Jira (project SCRUM) and from `main`, as of **Dec 3, 2026**. Parts marked
**Draft** were written from Jira and git history, and the team confirms or
changes them at the Dec 4 sprint review.

## 1. How we work

| Part | What we do | Where it is written down |
|---|---|---|
| Process | Scrum with 1-week sprints. Planning at the start of each sprint, review and retrospective at the end. | This file (SCRUM-125) |
| Planning and tracking | Jira space SCRUM, board 1. Epics → stories, tasks and bugs → subtasks. Statuses: To Do → In Progress → In Review → QA Testing → Done. | [Jira](https://mantis-spaceinvaders.atlassian.net) |
| Schedule tracking | Each late ticket gets the label `delayed` and a comment saying why. Early ones get `slack`, and work someone helped with gets `assisted`. **Handover rule:** each ticket has the owner's due date; harder tickets also get a second, later due date. If the owner hasn't finished by then, the ticket can be handed to a member who has slack time, and it gets the `assisted` label and a comment saying who took over. This is part of why the workload table is uneven: members who finished early picked up more. Baselines and dependencies are kept in WBS Gantt-Chart (SCRUM-114). | SCRUM-114 team guide |
| Risks | Risk register: epic SCRUM-106, risks SCRUM-107 to 113. Each risk has an owner, likelihood, impact, warning sign, response and contingency. | Jira |
| Git | One branch per ticket (`mantis/SCRUM-<n>-name`), a PR for every change, no direct pushes to `main`. | [CONTRIBUTING.md](../CONTRIBUTING.md) |
| Review | PR template, P1–P5 comment tags, owners review changes to shared files. | `.github/pull_request_template.md` |
| CI | Every PR is compiled, the game is started on a virtual display, and the test suites listed in `scripts/test.sh` run in the `test` job (JUnit 5 and the older test programs, since SCRUM-124 on Dec 4). | `.github/workflows/ci.yml` |
| Quality | Code metrics (CC and CK) compared with the week-9 version. | [process/metrics](process/metrics/README.md) |

## 2. Sprint log

Points count only estimated work, so they undercount every sprint (see section 5).

| Sprint | Dates | Goal | Estimated points done in the sprint |
|---|---|---|---|
| 1 | Nov 13–20, closed Nov 27 | Optimization and Visuals plus some fix and sound complete | 17 of 36 (47%) |
| 2 | Nov 20–27 | Fix bugs, Sound and Gameplay | 13 of 40 (33%) |
| 3 | Nov 27 – Dec 4, closed Dec 6 | None set during the sprint. Recorded at close (Dec 6): *make the game demo-ready: finish the gacha and gear system, redesign the bosses, and get every test running in CI* | 48 of 60 (80%) by Dec 3 |

**Sprint 1.**
- The font → window size → shop chain (SCRUM-15 → 16 → 17) ran 6–8 days late: each one blocked the next, and all three were owned by one person.
- Optimization stories SCRUM-18 and 19 also finished late.
- The sprint was closed a week after its end date.

**Sprint 2.**
- The bug batch (SCRUM-21 to 25) was fixed, with two bugs picked up by other members to spread the work.
- Sound tickets SCRUM-38 to 40, 48 and 49 were moved to Done while their code was still on unmerged branches. This became risk SCRUM-107.

**Sprint 3.**
- The gacha epic (SCRUM-79), the card system (SCRUM-96), the 20-level campaign and new bosses were delivered.
- 40 of the 63 commits on `main` in the second half landed on Sunday and Monday, Nov 29–30 (28 on the Sunday alone). It was a two-day burst, not steady daily work.
- No sprint goal was set while the sprint ran; the goal in the table was written at close to describe what the team focused on.
- The sprint was closed on Dec 6, two days after its end date.

**Deleted tickets.** SCRUM-16 (window size, 8 points, Done), its subtasks SCRUM-30 to 36 and SCRUM-77 were deleted from Jira on Dec 3. The table above still counts SCRUM-16, from the Dec 3 afternoon snapshot. Jira can't restore deleted tickets, so from now on we close unwanted tickets instead of deleting them. SCRUM-127 (AGENTS.md, a short copy of CONTRIBUTING for AI coding tools) was also deleted on Dec 6 after the team dropped the idea; it should have been closed with a comment instead (see section 7).

### Retrospectives (Draft)

We didn't write retro notes during the sprints. These were put together on Dec 3 from Jira and the commit history, for the team to confirm at the Dec 4 review.

| Sprint | Went well | To change | What we did about it |
|---|---|---|---|
| 1 | Font, window size and shop restructure shipped. Optimization stories SCRUM-18 and 19 were finished. | One person owned three tickets that each blocked the next, so one delay held up all three. The sprint was closed a week late. | In Sprint 2, two bugs went to other members so the work was spread out. |
| 2 | The bug batch SCRUM-21 to 25 was fixed. | Sound tickets were moved to Done while their code was still on unmerged branches, so the board said work was finished that wasn't on `main`. Only 33% of points were done. | Logged as risk SCRUM-107. Proposed rule: Done means merged into `main` (section 6). |
| 3 | Our biggest sprint: gacha, card system, 20-level campaign and new bosses, 80% of points. After the professor's feedback we added the risk register, the schedule labels and the WBS Gantt baseline. | No sprint goal. 40 of the sprint's 49 commits landed in two days. Tests still weren't run in CI. Tickets were deleted instead of closed. | SCRUM-124 put the tests in CI (merged Dec 4). SCRUM-125 (this file) records the process and metrics. From now on we close tickets instead of deleting them. |

## 3. What we changed after the professor's feedback

The professor's feedback in early December had three points: our Jira had no baseline, he asked whether GitHub was connected to Slack, and project management needed improvement because many members didn't have much work.

| Feedback | What we did | Status |
|---|---|---|
| No baseline | Wrote the team guide for WBS Gantt-Chart baselines, dependencies and ticket templates (SCRUM-114). Gave the tickets plan dates and saved a baseline in WBS Gantt-Chart on Dec 1. Sprint 1 and 2 tickets were baselined with their original sprint dates, so their baseline is the plan as we rebuilt it on Dec 1, not a snapshot taken at the time. The gap between the plan and baseline bars shows each slip. For example, the font change (SCRUM-15) has a baseline ending Nov 20 and a plan ending Nov 26. | Done for 84 of 96 tickets: 75 on Dec 1, and the 9 created on Dec 3 (SCRUM-117 to 125) the same day. Not baselined: the risk items and SCRUM-114 (no schedule), and 3 backlog stories (SCRUM-64 to 66). |
| GitHub and Slack | Set up a team Slack workspace and added the GitHub app. Hessa, who owns the repo, approved the app on her account (risk SCRUM-113), and our channel is subscribed to the sprint repo. PRs, issues, pushes to `main`, reviews and comments are now posted there. GitHub for Jira was connected on Dec 4, so PRs now show on their Jira tickets. | Slack and GitHub for Jira connected on Dec 4. |
| Workload | Added the risk register (SCRUM-109 covers workload), the schedule labels and the workload table below. The CI risk (SCRUM-108) is now owned by Syafiq, who added the tests to CI in SCRUM-124 (merged Dec 4). | Ongoing |

## 4. Workload, Nov 3 – Dec 3

| Member | Jira items done | Estimated points done | PRs merged (as main author) | Commits on `main` |
|---|---|---|---|---|
| Adib | 10 | 25 | 12 | 21 |
| Irfan | 7 | 5 | 8, plus 1 shared | 13 |
| Syafiq | 9 | 2 | 3, plus 1 shared | 9 |
| Aizat | 6 | 12 | 3, plus 1 shared | 7 |
| Hessa | 5 | 13 | 2 | 6 |
| Marko | 11 | 13 | 2 | 3 |
| Parth | 8 | 0 (none estimated) | 1 | 1 |
| Dina | 3 | 5 | 2 | 2 |
| Farhana | 1 | 3 | 1 shared (with Aizat) | 1 |

These counts miss work that isn't code:
- Marko's music and sound files.
- QA and play-testing.
- Jira and planning work (Irfan set up Jira and created most of the original tickets).
- Reviews.

A ticket's assignee is also not always the person who wrote its code. Use the table to start a conversation, not as a grade.

**What it shows:** four members wrote about 80% of the commits. Points are missing for half the tickets, so nobody could see the imbalance during planning. That is why SCRUM-109's response is "estimate every item before the sprint starts, about 5–8 points per person, everyone owns at least one story".

## 5. Testing and quality

- **Tests:** 32 test suites in `tests/` on Dec 4, all run by CI and all passing on `main`. 10 card and gear suites were converted to JUnit 5 (Lab 12) in SCRUM-124; the rest are older test programs with a `main()` method. The new boss and background tests (WardenTest, EclipseTest, HiveWardenTest, EclipsePrimeTest, StageBackgroundTest) were added to the CI list in the same PRs as the features (#38, #42–#44).
- **CI:** Since Dec 4 (SCRUM-124, PR #41), the `test` job runs all 32 suites on every PR. Before that, CI only compiled and started the game. That is how EffectIntegrationTest, written by team A1 for the week-9 screens, stayed broken for weeks without anyone noticing (risk SCRUM-108). SCRUM-124 fixed it.
- **Code metrics** ([process/metrics](process/metrics/README.md)), measured on `main` at `c059891` (Dec 3):
  - The game grew by 60% since week 9, but the average method complexity stayed the same (CC 2.85 → 2.89).
  - Our new packages are simpler and less coupled than the code we inherited.
  - The problem is `GameScreen`: all 9 of us changed it in 20 PRs, and its WMC went from 206 to 445.

## 6. What we would do differently

**Draft, to agree at the Dec 4 review.** Proposed from the evidence above:

1. **Estimate every ticket at planning,** so velocity and workload are visible from Sprint 1.
2. **Set a sprint goal every sprint.**
3. **Done means merged into `main`** with tests passing, not "code written".
4. **Run the tests in CI from the first week.** We had the tests; nothing ran them.
5. **Avoid chains of tickets owned by one person.** Split shared hotspots like `GameScreen` early, so 9 people aren't all editing one class.
6. **Steady small PRs instead of a two-day burst.**
7. **Connect GitHub to Jira on day one,** so tickets show their commits and PRs.
8. **Close tickets instead of deleting them,** so the history stays.

## 7. Working agreement (from Dec 6)

Written down on Dec 6, after comparing our process with what we actually did. These rules apply from now on; they are not backdated.

- **Definition of Done.** The PR's `build`, `test` and `smoke` checks are green, the owner added or updated a test in `tests/` for changed behaviour (and listed it in `scripts/test.sh`), one teammate who isn't the author approved it, and it is merged into `main`. Only then does the Jira ticket move to Done.
- **Reviewers.** The author requests 1–2 reviewers who know the area (CODEOWNERS requests them automatically). Reviews use the Review button (Approve / Request changes), not plain comments.
- **QA is shared.** The reviewer runs the branch and plays the changed part. QA is not only the Scrum Master's job.
- **Close, don't delete.** A dropped or duplicate ticket is moved to Done with a comment saying why ("dropped by team decision", "duplicate of SCRUM-<n>"), so the history stays.
- **Sprints keep their dates.** A sprint is closed on its end date. Unfinished tickets go back to the backlog and are re-planned, not carried over automatically.
- **Every sprint has a goal,** set at planning.

## 8. Sprint meetings

How we met during the sprints (as planned in our presentation): a start-of-sprint meeting on **Friday** to plan the sprint and pick features, a **Tuesday** mid-sprint update from each subteam, and async updates in the group chat (what I did, what's next, what blocks me).

Meetings with a written record:

| Date | Meeting | Who | Decisions |
|---|---|---|---|
| Dec 6 | Sprint 3 close | Adib | Sprint 3 closed; SCRUM-64, 65 and 66 dropped from scope; code freeze for the Dec 8 demo |

