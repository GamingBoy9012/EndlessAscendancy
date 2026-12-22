# Endless Ascendancy — Long-term development plan

## Identity and goals

A standalone, original, modular action-RPG overhaul inside Minecraft, inspired by the depth of loot-driven ARPGs and mods such as Mine and Slash, with original classes, abilities, content, artwork and interface. Mine and Slash's publicly visible code informs general architectural research only; no source, textures or content are reused. The priorities, in order, are meaningful long-term progression, performance and RAM efficiency, gameplay depth, and compatibility with other mods and modpacks.

The intended scale is vast, but content counts are earned by implemented and validated mechanics. The project must never claim theoretical combinations as balanced playable content. Growth should continue through new build options, mechanic discoveries and increasingly complex encounters, rather than relying solely on exponentially growing enemy health.

## Current position

- **Foundation:** RPG level/XP, essence, generated gear, rarities and affixes, contracts, persistent player profiles, skill pattern engine, configuration.
- **Classes:** four distinctive weapon-based class kits, twelve fixed initial abilities and skill tags.
- **RPG hub:** original graphical Character, Classes and Skills pages, server-confirmed player state and rebindable casting keys.
- **Next release:** permanent mastery board, a server-side point economy, and a shared stat pipeline that merges mastery and gear. Prior world progress earns corresponding points retroactively.

Minecraft client and dedicated-server acceptance remain important after each release. GitHub CI compiles the mod and runs its deterministic core checks, but gameplay, GUI usability, balancing and measured performance require real game sessions.

## Design rules

1. Stable string IDs for saved definitions and resource keys for external content. Define explicit migrations; never erase existing player progress just to change a schema.
2. Keep common logic independent from Minecraft where practical. The game layer handles events, data persistence, network authorization and entity interactions.
3. Server authority applies to all XP, loot, skill casts, talent allocations, economy and encounters. Client UI displays compact snapshots and sends checked requests.
4. Use opt-in adapters and data packs. Existing vanilla or third-party item identity, enchantments, recipes, attributes and world generation should remain usable.
5. Never instantiate all potential affixes, skills, gear variants, dungeons or challenges. Generate valid selections when needed, serialize compact concrete instances, and use bounded caches with explicit invalidation.
6. Each mechanic needs a clear player-facing description, meaningful decision and documented interaction rules. Avoid cosmetic permutations, identical renamed skills and meaningless rank inflation.
7. No forced daily activity or online service dependency. Core progression works in single-player and offline play.

## Development sequence

Every milestone has a playable result and an acceptance gate. A large milestone may require several incremental builds; do not skip prerequisite systems to chase content volume.

### Milestone 1 — Character mastery and composable stats (first next update)

- One passive point per RPG level after level one, including retroactive points for older characters.
- Four shared mastery paths: Might, Bastion, Arcanum, Fortune.
- Initial graph: rankable, prerequisite-gated nodes and capstones, meaningful contributions to the existing damage, critical, defense, recovery, mana, cooldown, experience and loot systems.
- A real Mastery page inside the RPG hub, showing points, current ranks, prerequisites, bonuses, and server-authoritative allocations; freely refundable for early development.
- Central bounded stat aggregation for gear and mastery, with a common character statistic view. Keep gear-specific tooltip and data generation separate from runtime totals.
- Persist ranks by stable IDs rather than enum ordinals; sanitize out-of-range values, validate prerequisites and budget. Extend network snapshot with fixed-size ranks.
- Acceptance: old save retains XP/class/items; allocation cannot overdraw or bypass prerequisites; rank caps respected; refund returns all points without changing XP; gear and masteries affect actual gameplay; GUI at common scales; multiplayer validation.

### Milestone 2 — Definition and mechanics infrastructure

- Reloadable data-pack registries for stats, effect operations, predicates, tags, weapon eligibility, skill primitives, item bases, rarity and affix pools.
- Validate references, IDs, types, constraints and formula domains; report exact offending definitions; atomic registry replacement and content migration.
- Stable modifier identities and condition/trigger descriptors; runtime stat accumulator with additive, multiplicative, conversion, cap and override policies. Define explicit resolution order and conflict rules.
- Distinguish base player, class, talent, gear, temporary buff, encounter and account progression sources.
- Typed compact item metadata and compatibility with older affix data; user-readable advanced stats / breakdown.
- Central event/cast context, shared chain identifiers, effect cooldown and proc budget.
- Acceptance: invalid data packs fail safely; no JSON parsing/reflection or unbounded allocations on combat hot paths; deterministic generation; existing saves and modded items continue to work.

### Milestone 3 — Deep equipment and crafting

- Slot and weapon specialization through tags, item level, base implicits, prefixes/suffixes, tiered rolls, rarity budgets, affix pools and mutually exclusive effect families.
- Build-defining unique gear with original names/effects, set bonuses, relic-like utility items, socketed gems, equipment transformations and crafting currencies.
- Affix effects: damage conversions, ailments, on-hit/on-kill triggers, conditional defenses, resource management, skill behavior changes, targeting interactions, tradeoffs, enemy-specific counters and synergy tags.
- Crafting routes: salvage, reroll, lock, augment, imprint, fuse, upgrade, refine, gamble and deterministic crafting goals. Respect economic sinks, do not destroy user items without clear confirmation.
- Loot filter, gear comparison, rarity/affix tooltip groups, material storage. Prevent inventory flooding with configurable rates and salvage.
- Acceptance: modifier identities have real mechanics; effects cannot create infinite recursive triggers; no identical same-stat rolls inside one affix group; gear and currency remain obtainable with normal survival play.

### Milestone 4 — Modular skill construction

- Expand delivery modes: melee arc, projectile, beam, ground zone, pulse, orbit, chain, bounce, summon, trap, channel, tether, burst, recall.
- Targeting policies, spatial shapes, payload families, elements, resource models, cooldown, cast speed, timing, trajectories, triggers, damage conversions, ailments, defensive and utility behaviors.
- Component compatibility grammar using tags and typed ports. Skill workbench combines a core ability with compatible support modules and transformations. Fixed class abilities are the starting templates, not permanent limits.
- Dedicated skill bar, binding and selection, preview cost/expected damage, cooldown overlays, availability, targeting feedback, particles/sounds with per-player graphics settings.
- Server validates each skill pattern and action; damage is resolved using server state and verified equipment. Casts use bounded spatial queries and a per-cast budget.
- Acceptance: no invalid combos, infinite proc loops, runaway summons, duplicate behavior masquerading as distinct skill, excessively expensive spells, fake client damage, or unbounded particles.

### Milestone 5 — Class evolution and large passive trees

- At least eight original class archetypes over multiple releases; preserve starting four and add differentiated movement, summons, marks, stances, resource mechanics and armor/weapon choices.
- Classes specialize through branching mastery, ascendancy paths, active/passive synergies, class-specific keystones and tradeoffs.
- Expand shared talent graph with hundreds of curated passive definitions and scalable account mastery. Node types: stat, conditional, trigger, skill transformation, resource exchange, keystone/tradeoff, utility, specialized routes.
- Advanced tree view with zoom/pan, filters by tag, inspection, path prerequisites, preview, refund and build presets. Stable IDs, save migration, validation.
- Multiple builds should be viable for each archetype; no mandatory single optimal choice.
- Acceptance: all points earned/spent/refunded correctly after progression, class swaps and death; meaningful build diversity; tree remains efficient even at high node counts.

### Milestone 6 — Enemies and action combat

- Original monster archetypes and elite modifiers, telegraphed abilities, positional mechanics, status effects, shields, phases, healing/disruption and group roles.
- Enemy stat templates and finite local encounter difficulty; configurable mob eligibility and spawn handling so third-party monsters can opt in.
- Target selection and effect budgets; optional player and enemy animation integrations, accessibility and low-particle modes.
- Distinct bosses with readable phases, attacks and weaknesses. Avoid all-world scans, indiscriminate scaling of passive mobs, and changing global difficulty without user-configurable rules.
- Acceptance: skill and equipment interactions with monsters work, attack cues readable, damage balanced, no unsupported entity changes, lag tests in crowded arenas.

### Milestone 7 — Exploration and discovery

- Structures/landmarks, regional mechanics, lore, secrets, relics, shrines, discoverable skill families and unique crafting resources.
- Original biome-aware encounter discovery with low-frequency and opt-in worldgen, respecting existing terrain and modpack structures.
- Adventure journal, discovery records and optional map hints. World content unlocks paths and rewards, not simply XP.
- Acceptance: old worlds remain playable, worldgen is deterministic, no forced chunks or excessive structure generation, modpack worldgen compatibility.

### Milestone 8 — Procedural dungeons and encounters

- Dungeon seeds define rooms, layout constraints, objective, enemy ecosystem, events, hazards, treasure, elites, choices and final encounters; generate chunk/room content only as needed.
- Reusable room templates, graph algorithms, path connectivity, navigation clues, checkpoints, bosses and optional challenge modifiers.
- Encounter director stores compact seed/progress state. Unloaded encounters are pruned or suspended instead of ticking. Spawn caps, active-region budgets and cleanup on completion/disconnect.
- Keys and dungeon routes, optional difficulty, crafting/reward choices; content unlocked through gameplay.
- Acceptance: reachable objectives/exits, no stuck generation, reproducible seeds, no persistent entity leaks, multiplayer safety, configurable limits.

### Milestone 9 — Challenges, endgame and infinite progression

- Challenge grammar: objective × environment × enemy family × encounter events × mutators × reward contract, with constraints for solvability and meaningful differences.
- Challenge ladder explores novel mechanics, combinations, encounter phases, resource pressure, curses, environmental interactions and boss sequences, alongside restrained stat scaling.
- Endgame progression: branching maps, escalating encounter ranks, unlocks, specializations, curated chase items, account mastery, repeating but variant-rich activities, alternative paths.
- Permanent progression layers with diminishing returns and numerical-safe math; optional prestige that retains important discoveries and unlocks further routes, designed only after testing core progression.
- Long-term reward relevance: modifiers unlock new ways to play, not merely higher number tiers.
- Acceptance: achievable, deterministic contracts; no runaway value overflow; meaningful endgame choices; playtesting demonstrates variety and build diversity.

### Milestone 10 — Economy, tools and modpack integration

- Config profiles for casual, standard, hardcore and modpack-builder scenarios; tune rates, progression, mob eligibility, worldgen, loot injection, effect caps and visual budget.
- Opt-in compatibility adapters for equipment, weapons, accessories, attributes, magic, dungeon mods and recipe viewers (when useful and measured).
- Datapack documentation, public integration API, schema examples, migration tools and admin diagnostics.
- Performance regression tracking for representative modpacks, dedicated server support, multiplayer synchronization and concurrency, world load/save/clone/death/dimension tests.
- Acceptance: no hard dependency unless justified, modpack-specific configuration, versioned APIs, measured baseline differences, signed/pinned dependencies as appropriate.

### Milestone 11 — Continuous content and release support

- Add more curated mechanics, original skills, classes, talent families, equipment powers, uniques, encounter templates and bosses every subsequent release.
- Expand only within validated grammar and effect budgets. Community feedback shapes balance; preserve existing save definitions or migrate with explicit handling.
- Changes documented with migration notes and build/release links. Maintain development versus stable release channels after substantial playtesting.

## Content scale and mathematical strategy

| System | Long-term ambition | How we reach it |
| --- | --- | --- |
| Affixes | Many thousands of hand-authored effect families and millions of potential valid identities | Compose effects, conditions, triggers, filters, tradeoffs and magnitudes under compatibility constraints; weighted pools by slot/tier/build. |
| Skills | Hundreds of distinct base abilities and millions to billions of behavior-bearing combinations | Typed grammar: delivery × targeting × payload × tempo × trajectory × trigger × supports × resources. Store selected recipe only. |
| Gear | Enormous rolled instance variation and many curated unique/set items | Bases + rarity + affixes + implicits + sockets + transformations; unique effects are authored and tested. |
| Encounters | Tens of thousands of valid challenge combinations | Seeded generation with constraint checks and mechanic budgets. |
| Exploration | Large discoverable ecosystem | Regional mechanics, encounter templates, structures, secrets and reward families. |

For illustration, 24 deliveries × 20 payloads × 12 targeting policies × 16 triggers × 8 tempo profiles × 8 resource models × C(64,4) support sets yields over 3.7 trillion raw combinations. The actual feasible count will be lower after incompatible, duplicated or invalid recipes are removed. Do not pre-generate or load this space. Track tested valid builds independently from raw mathematical capacity.

## Performance and compatibility engineering

- No every-tick broad scans of loaded entities/chunks. Spatial queries only on an explicit cast/encounter action; bound radius, target count, chain depth, summon count and wall-clock workload.
- Keep inactive encounters as seed/state. Avoid JSON parsing in combat, per-entity persistent arrays, and memory proportional to content combinations.
- Aggregate compact contributions by equipment slot, active buffs and unlocked nodes. Cache only after profiling proves useful, with explicit invalidation for equip, state change, reload and talent allocation.
- Batch UI snapshots while open; never transmit whole registries every tick. Use compact stable definition IDs and validate payload lengths, indexes and resources on server.
- Profile vanilla baseline vs mod alone vs representative modpack: allocated heap, peak heap, GC pauses, tick percentiles, attack/cast latency, active entities, network traffic and save growth.
- Each milestone records build status, pure-core checks, manual game checklist and limitations; actual measured improvements are reported, theoretical budgets are targets.
- Provide individual feature switches, loot and encounter injection controls, optional integrations, namespaced data, and migration of prior saves.

## Release checklist

The build must compile against the selected NeoForge template, run core checks, stage exactly one installable JAR, publish it via GitHub Actions, and record changes. New gameplay/UI is labeled development-preview until verified in Minecraft. Each milestone should pass its manual acceptance checklist before major content expansion.
