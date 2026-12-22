# Endless Ascendancy — Foundation

Original NeoForge action-RPG overhaul for Minecraft 1.21.1. The long-term design is inspired by loot-driven ARPGs, but does not reproduce their content, assets, classes, levels, or interfaces.

**Development milestone:** 0.4.0 Mastery and Character Stats (development preview). The independent rule engine has passed its tests, and the first GitHub CI run compiled the NeoForge source and created the mod JAR. Use a successful workflow release for installation; in-game verification is still required.

## Mastery — new progression

Press K and open Mastery. Each RPG level earned after level one grants a point, including levels from existing worlds. Four shared paths each provide four rankable nodes, with earlier path ranks unlocking branches and capstones. Select a node and click Allocate +1 to spend a point. Refund all points restores the allocation budget without losing levels, XP, items or essence. Mastery and gear bonuses feed into the same actual character calculations and shared caps. A server config can disable the system.

## RPG hub and combat controls

Press **K** to open the in-game RPG hub. The Character tab shows XP, mana, contract progress and active equipment bonuses. The Mastery tab provides passive progression; the Classes tab selects from the four original class kits; the Skills tab displays each fixed ability, its weapon requirement, and its behavior tags. Press **Z**, **X**, or **C** to cast the corresponding class skill. All four keys can be rebound in Minecraft's Controls settings under Endless Ascendancy.

The client requests a small character snapshot only while the hub is open. Selection, damage, cooldown and resource validation remain server-side. Normal vanilla bow, crossbow and tool usage is preserved; use skill keybindings or /ea cast rather than right-clicking a sword, axe, or bow.

The project takes general ARPG inspiration from [Mine and Slash by Robert Skalko](https://github.com/RobertSkalko/Mine-And-Slash-Rework), including the ideas of a central character hub, equipment modifiers, and weapon-gated skills. No Mine and Slash source code, assets, or content have been copied.

## Download development builds

GitHub Actions compiles the mod on pushes to `main` and manual workflow runs. Successful builds upload `EndlessAscendancy-jar` to the workflow artifacts and attach `EndlessAscendancy.jar` to a development prerelease.

- [Development releases](https://github.com/GamingBoy9012/EndlessAscendancy/releases)
- [Build status and artifacts](https://github.com/GamingBoy9012/EndlessAscendancy/actions)

These builds are development previews; a successful compile is not proof of in-game compatibility.

## Build locally (Windows CMD)

Install a 64-bit Java 21 JDK and use an internet connection able to access Gradle, Maven, and Minecraft dependency repositories. Extract this ZIP to a local folder outside OneDrive if possible; do not reuse a previous project's .gradle folder.

Open Command Prompt inside the extracted `EndlessAscendancy` folder:

```cmd
java -version
scripts\test-core.cmd
gradlew.bat build
```

The completed build puts the mod JAR in `build\libs\`. Only install the generated mod JAR after the build succeeds. To launch an isolated development client:

```cmd
gradlew.bat runClient
```

For a dedicated test server:

```cmd
gradlew.bat runServer
```

The first Gradle import downloads dependencies and prepares Minecraft; allow it to finish. Import the root Gradle project into IntelliJ IDEA if developing it. If using a proper NeoForge profile, put the generated JAR in the profile's mods folder on both client and server. This source archive itself is not a mod JAR.

## First playable loop

1. Open a survival world in the development client.
2. Run `/ea` to see commands, and `/ea profile` to see RPG level, experience, essence, contract rank and mana.
3. Kill hostile mobs. Gain RPG experience and essence without modifying vanilla XP. Eligible kills have a configurable chance of producing one affixed gear item.
4. Equip the gear and view its affix tooltip. Use `/ea stats` to see currently active bonuses.
5. Hold a single damageable item and run `/ea infuse` to generate or reforge affixes for 8 essence. Existing enchantments and other custom item data are preserved.
6. Craft an Invocation Focus: amethyst shard, redstone, and stick in a vertical line (in that order). The item also appears on the mod's creative tab.
7. Press K, select your class and hold its required weapon in your main hand. Aim at hostile mobs and press Z, X, or C to cast. The Arcanist may also right-click its Invocation Focus.
8. Select a fixed ability from the Skills tab or use `/ea skill select 2`.
9. Start a generated contract with `/ea challenge start`. Check progress with `/ea challenge`. Completion grants XP, essence, and the next rank.

### Initial mechanics

- 10 affix effects × 6 conditions = 60 distinct modifier identities. Four rarity tiers, one through four affixes per piece, contextual magnitude scaling, capped aggregate bonuses.
- Four classes with three fixed skills each. Each class skill declares a required item tag: `#endless_ascendancy:weapons/sword`, `axe`, `bow`, or `focus`. Skill choice is stored per player and survives relogging.
- Separate RPG XP and level track; profile persisted, copied on player clone. Mana regeneration is lazy (computed only on demand), not tick-driven.
- Four contract objective templates (any hostile, underground, night, direct skill kills), selected deterministically per rank. Rewards and kill targets vary by rank, but this is not yet a fully escalating procedural dungeon system.
- Practical numerical safety caps; this release does not claim limitless meaningful power yet.

### Controls

| Command | Function |
| --- | --- |
| /ea | Help |
| /ea profile | RPG profile and resources |
| /ea stats | Active affix totals |
| /ea infuse | Spend essence to roll current damageable item |
| /ea skill | Current skill and component options |
| /ea class | Open clickable class selection menu |
| /ea class choose ranger | Select a fixed class kit |
| /ea skill | View and choose the class skills |
| /ea skill select 2 | Select a skill from the current class kit |
| /ea skill next | Cycle through the fixed skills |
| /ea cast | Cast equipped pattern while holding focus |
| /ea challenge | Contract details |
| /ea challenge start | Resume or start current contract |
| /ea challenge pause | Pause without losing progress |

## Compatibility and performance

- No mandatory additional mods, mixins, coremods, global entity scans, or custom worldgen in this milestone.
- Server-owned state, namespaced item custom data. Existing item components are preserved. Affixes can be infused into damageable equipment from other mods, subject to that item's behavior.
- Prefer enhancing an existing eligible drop before injecting fallback gear. Config option disables fallback gear injection and can disable affixes, skills or contracts.
- Only hostile mobs implementing Minecraft's Enemy interface are eligible in this version. Modded mobs that don't use that marker may need an adapter.
- No per-entity persistent state, per-entity tick or pre-generated combinatorial catalog. Skill target queries are local to a cast. No dependency on client timing or client-sent damage.
- Forge/NeoForge event handlers can interact with other mods; real compatibility, profiling, death handling, multiplayer and balance must be verified on an actual installation before calling this production-ready.

See PROJECT_PLAN.md for long-term implementation strategy and SMOKE_TEST.md for the first game validation checklist. Template origin: official NeoForge Mod Developer Kit using ModDevGradle. Template licensing is retained in TEMPLATE_LICENSE.txt.
