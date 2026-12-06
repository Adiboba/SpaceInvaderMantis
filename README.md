# Mantis Space Invaders

> Team **Mantis** · CSE2024 Software Development Practices · 2026-2 · Section 23621
> Second half of the course (Nov–Dec 2026), run as Scrum sprints in Jira.

This is team Mantis's repository for the second half of the course. It starts from
the class repository ([oh-gnues/Invaders-SDP-23621](https://github.com/oh-gnues/Invaders-SDP-23621))
as it was at the end of the first half, and adds our own features on top.

## Team

| Member | GitHub | Role |
|---|---|---|
| Adib | [@Adiboba](https://github.com/Adiboba) | Scrum Master |
| Hessa | [@srhessaroslan-ux](https://github.com/srhessaroslan-ux) | Repository owner |
| Irfan | [@Irfnaimann02](https://github.com/Irfnaimann02) | Jira admin |
| Aizat | [@AizatIqbal](https://github.com/AizatIqbal) | Developer |
| Syafiq | [@syafiqnorfandhi](https://github.com/syafiqnorfandhi) | Developer |
| Marko | [@markovorkapic](https://github.com/markovorkapic) | Developer |
| Parth | [@himmm69](https://github.com/himmm69) | Developer |
| Dina | [@dinaadaniii](https://github.com/dinaadaniii) | Developer |
| Farhana | [@hana-hanif](https://github.com/hana-hanif) | Developer |

## What we added

- **Gacha and gears:** two banners with pity, 48 gears for the Wing, Engine and Thrusters slots, set bonuses, selling and auto-sell, gear stats by gear name.
- **Card system:** cards with effects, loadouts and rewards (`src/cardsystem/`).
- **Bosses and levels:** a longer campaign with boss intro cards and bosses at levels 5, 10, 15, 20 and 25.
- **Visuals:** stage backgrounds, block plates, clover achievements for the gear sets.
- **Sound:** boss themes, boss hit and death sounds, gacha pull and reveal sounds.
- **Optimization:** key bindings and a controls page, continue a quit run, pause on focus loss, faster menu scrolling.

## How we work

- **Jira:** [mantis-spaceinvaders.atlassian.net](https://mantis-spaceinvaders.atlassian.net), project `SCRUM`. Epics → stories and tasks → subtasks, one sprint a week. GitHub is connected, so a branch, commit or PR shows on its ticket when the `SCRUM-<n>` key is in it.
- **Git:** one branch per ticket (`mantis/SCRUM-<n>-short-name`), PR title `type(epic): SCRUM-<n> subject`, 1 approval and a passing `test` check before merging into `main`. Full rules in [CONTRIBUTING.md](CONTRIBUTING.md).
- **CI:** every PR runs build, tests (`bash scripts/test.sh`) and a smoke run.
- **Process record:** sprints, risks, workload and retros are in [docs/process.md](docs/process.md).

## Run it

```bash
javac -d bin $(find src -name "*.java") && java -cp bin:res engine.Core          # macOS / Linux
```
```powershell
javac -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName; java -cp "bin;res" engine.Core   # Windows
```

## Files from the class repository

The class README is kept below for history. The `teams/` folder, `A1-Git-Workflow.md` and
`workflow-git-ECE.md` are other teams' documents from the class repository; they are not ours.

---


## Class repository README

> Course: Software Development Practices (CSE2024) · 2026-2 · Section 23621

This IC-PBL course project extends and improves the Java [Space Invaders](https://en.wikipedia.org/wiki/Space_Invaders) clone from [RobertoIA/Invaders](https://github.com/RobertoIA/Invaders). Students apply software engineering practices through requirements engineering, team development, code review, and pull-request-based integration into a shared codebase.

## Team Registration and Project Requirements

Register your team by adding one row to the table below and submitting the change through a pull request.

- In the **Name** column, link to your team's fork of this repository.
- In the **Members** column, link each team member to their GitHub profile.
- In the **Requirements** column, link to your team's document in the `teams/` directory, such as `teams/Instructors.md`.
- Name the team document `teams/<team_name>.md`. Include the team introduction and member roles, the overall requirements assigned to the team, at least five detailed requirements, and up to three dependencies on other teams.

| No. | Name                                   | Members                                                                                                                                                                                                                               | Requirements                                             |
|----:|----------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------|
|   0 | [Instructors](teams/Instructors.md)    | [Scott Uk-Jin Lee](https://github.com/scottukjinlee/scottukjinlee), [Seungho Kim](https://github.com/oh-gnues/oh-gnues), [Elkarmy Salma](https://github.com/salma5-cpu), [Eric Zhang](https://github.com/Eric-Zhang37)                | [Course guidance](teams/Instructors.md#responsibilities) |
|   1 | [Hanyang Space](teams/HanyangSpace.md) | [Muhammed Ali Garanli](https://github.com/AyeJay21), [Axel Jeremy Raphael Agat Tutkovics](https://github.com/Axel-ece), [Elio Ellini](https://github.com/elioeln), [Massyl Ait Ali Belkacem](https://github.com/Ma55yl), [Valentin HEBRAS LECLERC](https://github.com/Valzzzzzzzzzz), [Jung Seungwoo](https://github.com/swjung2313), [Erwan GUILLEM](https://github.com/R2D2-4997), [Solal Coupin Dagnet](https://github.com/solal67) | [Sound Effects](teams/HanyangSpace.md#responsibilities)  |
|   2 | [A1](https://github.com/calzsvg/A1) | [Shin Hui Lee](https://github.com/illtr), [Hoyoung Yoon](https://github.com/calzsvg), [Minju Kang](https://github.com/kitxk1102), [Naman](https://github.com/ExotizZn), [Siyoung Park](https://github.com/athic06), [Seunghyun Moon](https://github.com/hysh144), [Yeonwoo Choi](https://github.com/Happy623623), [Christian Villarreal](https://github.com/chrisune07), [Nacim](https://github.com/Nacim20) | [Player & Enemy Ship Variety](teams/A1.md#team-requirements) |
|   3 | [GOG](https://github.com/wamos0922/Invaders-SDP-23621-CurrencySystem) | [Haikal Fiqri](https://github.com/haikalfiqri), [Ikhwan Zarif](https://github.com/wamos0922), [Nik Ammar](https://github.com/nikmar9705), [Zarith Imran](https://github.com/zeth-ux), [Wafi](https://github.com/wafisapuan), [Muizzuddin](https://github.com/mfuizz), [Aqil Amani](https://github.com/Soy05), [Asyrafuddin](https://github.com/asyrafuddin), [Akip](https://github.com/abangBoy13) | [Currency System](teams/GoG.md#responsibilities) |
|   4 | [ECE](https://github.com/Rochdgrvrn/ECE-)| [Maxence](https://github.com/maxinator196)  , [Thomas Duval](https://github.com/TraderX-2) , [Thomas Favre](https://github.com/fvpok) , [Hugo Fedoroff](https://github.com/Hugofedoroff) , [Roch Le Pere De Graveron](https://github.com/Rochdgrvrn), [Robin Sénéchal](https://github.com/Robinsene) , [Eliott Siquier](https://github.com/eliottlemaxibg) , [Ghali Benharbit](https://github.com/GhaliBenh)  | [Gameplay HUD](teams/teamsECE.md)  |
|   5 | [KFC](https://github.com/1322528197ldy-tech/KFC-Invaders-SDP-23621) | [Li DongYuan](https://github.com/1322528197ldy-tech), [Ryu DongHee](https://github.com/d0nghee09), [Jeremie GABOVICH](https://github.com/jereme26), [Park SungHyun](https://github.com/psh0709), [Jang YoonSoo](https://github.com/yoonsoo1007), [Chen ZiYing](https://github.com/Cedric0716), [Xie HaoZhe](https://github.com/hxie2137), [Jin dongzheng](https://github.com/Jdz1128) | [Level Design System](https://github.com/1322528197ldy-tech/KFC-Invaders-SDP-23621/blob/main/teams/KFC.md#3-detailed-requirements) |
|   6 | [Effection](https://github.com/KaiSuf/Invaders-SDP-23621)     | [Khairul Suffie](https://github.com/KaiSuf), [Ariq Iqbal](https://github.com/ariqiqbal), [Alya Fatihah](https://github.com/alyafths), [Najihah](github.com/najihahs), [Dian Melissa](https://github.com/dianpines), [Maisarah](https://github.com/maisarah-mg), [NurSofia](https://github.com/sofiajourke), [Elisya Natasha](https://github.com/deluluclover) | [Visual Effects](teams/Effection.md#responsibilities)    |
|   7 | [Mantis](https://github.com/Adiboba/SpaceInvaderMantis) | [Parth](https://github.com/himmm69), [Marko](https://github.com/markovorkapic), [Adib](https://github.com/Adiboba), [Aizat](https://github.com/AizatIqbal), [Farhana](https://github.com/hana-hanif), [Hessa](https://github.com/srhessaroslan-ux), [Aiman](https://github.com/Irfnaimann02), [Dina](https://github.com/dinaadaniii), [Syafiq](https://github.com/syafiqnorfandhi) | [Records & Achievements System](teams/Mantis.md)|
|   8 | [Team CS](https://github.com/doha1208/Invaders-SDP-23621) | [SonDongYeol](https://github.com/playlistSDY), [HanJaeHyuk](https://github.com/doha1208), [Choseonggil](https://github.com/ancho040220), [Choi Jian](https://github.com/choichoi10), [Kim JiHo](https://github.com/GTMBB), [KimHyunChan](https://github.com/whitson1117), [ChoiJiMin](https://github.com/zPHf25N), [KimHanGyeol](https://github.com/han31415920512) | [Item System](teams/team-cs.md) |
|   9 | [Hello World](https://github.com/eoieiie/Invaders-SDP-23621) | [Byeongjoo Hwang](https://github.com/eoieiie), [Junwoo Kang](https://github.com/oofrog), [Yongtae Kim](https://github.com/kyle891204), [Jaeone Park](https://github.com/kyobak), [Taehyun Bak](https://github.com/nuyh-99), [Myeongho Song](https://github.com/SongMyeongHo), [Changyong Woo](https://github.com/samryong), [Hyeokjun Lee](https://github.com/Aninnom), [Junhyeok Han](https://github.com/junh000) | [Main Menu](teams/HelloWorld.md) |

## Screenshots

| Title Screen | Game Screen | Score Screen |
| :---: | :---: | :---: |
| ![Space Invaders title screen](https://user-images.githubusercontent.com/69495129/136980139-7ad6adab-3f11-4711-b0a6-341080aa3361.png) | ![Space Invaders game screen](https://user-images.githubusercontent.com/69495129/136980236-c5d9ef85-f09a-47a7-b9d9-948f7b624002.png) | ![Space Invaders score screen](https://user-images.githubusercontent.com/69495129/136980681-93dcadaf-08cb-48d8-90c9-68c651a115c9.png) |

## Development

- Recommended IDE: IntelliJ IDEA
- Runtime requirement inherited from the upstream project: Java 7 or later
- Before implementing a feature, build and run the baseline game and analyze the relevant source code.

## Build and Tests

The test suite uses JUnit 5 (JUnit Platform Console Standalone 1.10.2) for the
Card and Gear batches. The first run downloads the official JUnit JAR into
`lib/` when it is missing:

```bash
bash scripts/ensure-junit.sh
bash scripts/test.sh
```

The runner compiles all sources under `src/` and `tests/`, runs six Card tests
and four Gear tests with JUnit 5, then runs the remaining 17 legacy test classes
through their existing `main()` methods. Each suite runs in its own working
folder so saved game state cannot leak between tests. A failed JUnit test or
legacy test returns a non-zero exit code and fails the CI job.

GitHub Actions installs `xvfb` before running the script. The script uses a
fresh virtual display when `xvfb-run` is available. Linux classpaths use `:`;
Windows classpaths use `;`.

The JUnit dependency is stored at
`lib/junit-platform-console-standalone-1.10.2.jar`. Run the bootstrap script to
download the official binary, then add it to Git so local builds can use the
same pinned dependency.

## Attribution and Licensing

This course project is based on [RobertoIA/Invaders](https://github.com/RobertoIA/Invaders). The upstream repository does not currently declare an open-source license. This repository therefore does not assert a new open-source license over the upstream code or third-party assets. Any permission or licensing terms confirmed by the relevant rights holders should be documented here before redistribution beyond the permissions provided through GitHub.

The upstream README references the Space Invaders Regular font by kylemaoin. Verify the font and other asset licenses separately before bundling or redistributing them.
