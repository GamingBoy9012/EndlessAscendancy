# Foundation validation

## Completed in this environment
- Java core compiled and ran independently using the installed Java 21 compiler module.
- 100,000 deterministic gear generation iterations (148,570 rolled modifiers), all 60 affix identities reachable, no same-stat duplicates within a generated gear piece, and magnitude bounds checked.
- All 180 skill pattern IDs were generated, parsed and round-tripped.
- 10,000 contract ranks verified for determinism and valid reward/target values.
- Level rollover, XP carry, multi-level award, and extreme award overflow checked.
- Java integration source syntax check did not report parse errors prior to missing NeoForge/Minecraft dependency diagnostics.
- Recipe and language/model JSON parsed.

## Still required
The Gradle wrapper could not download its distribution because the Java network connection was unavailable in the execution environment. No successful NeoForge compilation or Minecraft runtime test occurred.

After `gradlew.bat build` succeeds, run the development client and verify:
- Mod loads in the client and dedicated server; no example mod registration remains.
- Recipe and creative item appear, focus casts on server; no double casts or phantom costs.
- Commands are visible to an ordinary survival player; invalid input fails without changes.
- Basic hostile kills grant RPG XP, essence, and occasional affixed gear; passive/neutral mobs do not.
- Infusion requires exactly eight essence, preserves vanilla enchantments and other item components, and never changes item identity.
- Confirm all ten affix effects through actual combat/loot, all six conditions, and rarity tooltip.
- Check all five skill payloads, three target shapes, three tempos, and four runes.
- No cooldown bypass via re-equipping, switching skill, logging out, or death. Check mana after dimension crossing.
- Contract progress pauses/resumes, completes once, rewards once, and increments rank.
- Death/respawn and world save/reload preserve level, gear and contract progress.
- Config disables each subsystem as expected; disable fallback drops in modpacks with their own gear economy.
- Inspect vanilla and representative third-party items for metadata preservation; test with other combat mods to detect damage-event conflicts.
- Stress test crowded combat; use a profiler instead of claiming performance improvements from architecture alone.
