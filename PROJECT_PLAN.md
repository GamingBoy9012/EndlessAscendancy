# Endless Ascendancy — engineering direction

## Vision
An original ARPG expansion inside Minecraft, with a large content-driven ecosystem and recurring new systemic discoveries. Extreme scale should come from reusable mechanics, complementary content, and an expanding challenge ladder — never just renaming identical effects or increasing health forever.

## Design pillars
1. **Endless meaningful progression:** different build paths, long account mastery, equipment depth, alternate challenges, and growing stakes.
2. **Loot with decisions:** each worthwhile modifier creates a build direction, counterplay, a synergy, or a tradeoff.
3. **Skill construction:** combine modular behavior primitives, not merely cosmetic effects.
4. **Exploration matters:** discovery unlocks new mechanic families, factions, crafting bases, and challenge varieties.
5. **Modpack-first:** preserve vanilla and third-party registries; optional adapters, data-driven definitions, config controls.
6. **Performance first:** bounded work, compact storage, server authority, no giant lists of hypothetical variants.

## Modular architecture

| Layer | Responsibility |
| --- | --- |
| core | Pure Java math, RNG, deterministic generation, skill grammar, constraints, progression |
| definitions (next) | Compact reloadable data definitions, stable IDs, validation, tag indexes and schema migration |
| game | NeoForge event adapters, player combat, inventory, state persistence, server rules |
| skill runtime (next) | Delivery, targeting, payload, triggers, scheduling, cancellation, effect budget |
| loot runtime (next) | Base eligibility, affix pools, rare powers, item serialization, crafting, economy |
| encounter runtime (next) | Local encounter state, encounter director, dynamic mechanics, bounded active entities |
| world content (later) | Discoveries, dungeon instances, landmarks, content unlocks |
| client (later) | Compact synchronized profile, skill workbench, loot filter, challenge UI, visuals |
| compatibility (later) | Public API + optional adapters for popular equipment, attributes and content mods |

Core modules must remain independently testable without Minecraft. Integration tests should cover server lifecycle, disconnect, death/clone, teleport/dimension crossing, recipe and gear persistence. Do not introduce a hard dependency until its value and overhead are measured.

## Affix scaling strategy
A large affix system requires authored effects that are individually meaningful. Define an effect algebra: effect family, trigger, condition, target filters, delivery scope, magnitude model, tradeoff and exclusivity. Use tags and compatibility predicates rather than a Cartesian explosion of JSON assets.

Example: an attack applies a delayed rupture only after critical hits against marked enemies; a second effect consumes marks for an area explosion; a third trades max mana for rupture duration. Each should create a real different behavior and build decision.

Do not create millions of entries in memory. Enumerate only valid pools for an item context; use weighted generation with a reproducible seed. Store generated concrete rolls (stable IDs, values, schema). Distinguish:
- Hand-authored primitive effects
- Validated modifier identities (mechanical composition)
- Rolled instances (not distinct mechanics)
- Unique named items (curated signature effects)

A million meaningful modifier identities is a long-term design target conditional on constraint-checked combinatorics and balancing. No phase should claim identities whose behavior was never implemented.

## Skill synthesis system
Future pattern grammar:

```
delivery × targeting × element/payload × tempo × trigger × trajectory × modifiers × resource model
```

The present system uses four dimensions. Future dimensions include delivery behaviors such as line, orbit, bounce, pulse, summon, trap, channel, tether, and recall; distinct payload conversions; conditions for triggers and targeting; modifier slots that transform the runtime; resource and risk decisions.

A hypothetical grammar with 24 delivery types, 20 payloads, 12 targeting modes, 16 triggers, 8 tempo profiles, 8 resource models, and four unordered modifiers chosen from 64 has over 3.7 trillion raw combinations before constraints. This is mathematical design capacity, **not** a count of balanced, playable, or implemented skills. Type mismatches, duplicate behaviors, conflicting effects, and expensive combinations must be rejected. A valid canonical pattern stores stable IDs and a compact hash; do not store or prebuild every possible skill.

Runtime must bound chained triggers (max depth, per-cast target limits, summon caps, collision budget, cooldown gates). Prevent infinite proc loops; tag effects with origin and chain ID. UI eventually provides a workbench with compatibility feedback, measured expected cost, and preview. Many distinct constructions must have viable uses, not just differ on paper.

## Progression and challenge evolution
Foundation: RPG XP, essence, equipment, contracts, skill synthesis. Next:
- Spec points and permanent mastery paths with meaningful branches.
- Content gates and paths unlocked across regions. No arbitrary cap increase demanded by a full reset system until tested.
- Endgame route choices, dungeon or encounter keys, escalating threats, reward tradeoffs.
- Challenges built from objective, terrain, enemy archetype, mechanics, environmental rule, mutators, boss phase, time/resource pressure and success/reward constraints.
- Mechanic difficulty (telegraphed hazards, enemy coordination, shields, phases, priority targets) grows along with carefully bounded numeric scaling.
- Use layered mastery, diminishing returns per system, prestige with protected discoveries, new mechanics across tiers, and content that is relevant again as character power evolves.

Avoid globally multiplying all vanilla and modded mobs by huge values; provide controlled encounter scope and opt-in world difficulty policies later. Preserve gear and progression through schema migrations.

## Implementation milestones

### 0 — Foundation (this archive; in-game verification pending)
Pure core, XP profile, gear generation and affixes, skills and mana, basic contracts, configurable event integrations, basic player commands.

### 1 — Compatibility & correctness gate
Successfully compile, run in both client and dedicated server, verify save/reload/clone and item metadata. Test real combat for every effect and skill. Profile busy local fights and check for unbounded allocations. Add structured config and admin diagnostics. No new giant content expansion until this passes.

### 2 — Registries and stat pipeline
Data definition loader, resource/tag-based eligibility, validation errors, stable definition IDs, versioned migrations, typed compact gear component, attribute and combat integration strategy, stack policies, event test harness. Build a benchmark suite before adding content.

### 3 — Equipment and crafting
Large curated effect families, rare affix pools, crafting resources, socket-style transformations, unique bases, build synergy, loot filter and salvage UI, item inspection. Optional compatibility adapters.

### 4 — Skill construction
Modular effect runtime, skill library, compatible component registry, custom skill workbench, hotbar bindings, cooldown and cost previews, visuals, networking with server validation, proc suppression, simulation tests.

### 5 — Character mastery
Mastery routes, passive trees, unlocks, flexible build slots, meaningful specialization tradeoffs. Ensure multi-build viability.

### 6 — Exploration and encounter director
Original exploration discoveries, dungeon seeds, new mobs, bosses with mechanics, encounter lifecycle, objectives and mutator grammar. Store only seed plus changed state where appropriate. Worldgen compatibility must be opt-in configurable.

### 7 — Endgame ladder
Content rotation, branching progression, rarity depth, pursuit rewards, escalating encounter mechanics and numerical safety. Validate actual play retention and reward utility, not just theoretical count.

### 8 — Modpack integration and scale
Public API, optional adapter modules, data-pack documentation, cross-mod loot and attribute policies, server tuning, compatibility matrix, performance acceptance in a representative modpack. Expand content continually based on tests and play.

## Performance acceptance targets (future measurements, not current claims)
- No all-loaded-entity or all-chunk scanning for regular gameplay.
- No allocation proportional to total hypothetical skill or affix combinations.
- Affix resolution bounded by equipped slots and rolled effects.
- Reload definitions atomically and build tag indexes once; avoid reflection and JSON parsing on combat hot paths.
- Target selection spatially bounded and capped, with no forced chunk loading.
- Encounter work budget per active region; inactive encounters retain compact state rather than AI ticks.
- Track server tick percentile, allocation rate, GC pauses, heap before/after generation, loaded entity count, and network bytes.
- Test vanilla baseline, mod only, then representative modpack. Tune from measured regressions.
