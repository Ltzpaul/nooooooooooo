# HAVEN LEGENDARY 1.0.0-BETA - Testing Report

Honest status: **the plugin has NOT been compiled against Paper and has NOT been run on a server.**
The authoring sandbox had no route to `repo.papermc.io` / Maven Central (only apt, npm, PyPI, GitHub were reachable),
so `mvn clean package` could not resolve `paper-api`. **No JAR is delivered**, because delivering one would imply
a successful build that did not happen.

## What was actually executed

| # | Check | Tool | Result |
|---|---|---|---|
| E1 | All 6 YAML files (`plugin.yml config.yml weapons.yml spawners.yml messages.yml gui.yml`) parse | PyYAML | PASS |
| E2 | 50 Java files parse (no syntax errors); the 891 remaining javac errors are exclusively "package/symbol org.bukkit / net.kyori not found", i.e. caused by the missing Paper API | `javac -Xmaxerrs 100000` without classpath | PASS (syntax only) |
| E3 | Every message key used in code exists in `messages.yml` (47 keys) | script | PASS |
| E4 | Resource pack consistency: every `item-model` in `weapons.yml` has an item definition, its model JSON exists and every referenced texture exists inside `resourcepack/` | script | PASS |
| E5 | Pure logic: stack-speed formulas, delay floor, long-overflow rejection, max-stack, HMAC signature verify/tamper/other-key (33 assertions) | `SelfTest.java` (`java -cp ... SelfTest`) | **33 passed, 0 failed** |
| E6 | Worst-case spawn rate with default config and a stack of `Long.MAX_VALUE` is bounded (min delay >= 160 ticks, spawn-count not multiplied) | `SelfTest.java` | PASS |

`javac` without the Paper jar cannot type-check calls into Bukkit/Adventure. API usage was reviewed by hand against the
1.21 API, but **API-signature mistakes are the main remaining compile risk.**

## Checklist from the task (items 1-16)

| # | Required validation | Status | Notes |
|---|---|---|---|
| 1 | Project compiles | **NOT EXECUTED** | Needs `mvn clean package` with network access to the Paper repo |
| 2 | Plugin loads on Paper 1.21.11 | NOT EXECUTED | no server available |
| 3 | Custom model integration works | NOT EXECUTED | ItemsAdder was removed; `ItemMeta#setItemModel` + the pack are untested at runtime (pack files verified, E4) |
| 4 | Custom models render correctly | NOT EXECUTED | needs a client; model/texture files verified to exist (E4) |
| 5 | Weapon recipes work | NOT EXECUTED | recipe definitions validated at load by code, not run |
| 6 | Weapon abilities work | NOT EXECUTED | |
| 7 | Cooldowns work | NOT EXECUTED | design: PDC expiry on the player |
| 8 | Mob kills drop the correct spawner | NOT EXECUTED | |
| 9 | Different mob types cannot stack | NOT EXECUTED | enforced in `SpawnerListener#onInteract` by comparing `EntityType` |
| 10 | Infinite stack count persisted | PARTIAL | long math verified (E5); PDC persistence is by design, not run |
| 11 | Spawner count survives restart | NOT EXECUTED | |
| 12 | Break & replace preserves count | NOT EXECUTED | break delivers the item one tick later only if the block is gone |
| 13 | No duplication exploits | NOT EXECUTED | mitigations by design (see below) |
| 14 | No excessive spawning from huge stacks | PARTIAL | formula bound proven (E6); actual server behaviour untested |
| 15 | GUIs cannot be exploited | NOT EXECUTED | all clicks/drags cancelled, icons unsigned and purged |
| 16 | Config reload works | NOT EXECUTED | reload keeps previous config if a file fails to parse |

Explosion and piston interactions were **not tested** (handled in `SpawnerListener`).

## Manual test plan (run these on a Paper 1.21.11 test server)

1. Install the resource pack, start; expect `3/3 weapon(s) available` and `Registered 3 weapon recipe(s)`. Then `/hl reload` -> same lines, recipes not duplicated.
2. `/hl give <you> excalibur|lich_staff|wrathbone_hammer`; models show; right-click casts; actionbar shows cooldown; relog does not reset it.
3. Rename a plain `NETHERITE_SWORD` to "Excalibur": right-click does nothing. `/hl inspect` on a forged item says INVALID.
4. Craft each weapon at a crafting table (recipes appear in the recipe book).
5. Set `spawner-drop.mobs.ZOMBIE.chance-percent: 100`, kill a zombie -> Zombie Spawner; zombie from a spawner/egg -> none; kill 2 in <20 s -> second has no drop.
6. Place the spawner; right-click with a second one -> stack 2; with a Creeper spawner -> mismatch message; spawn egg on it -> blocked.
7. `/hl spawner <you> zombie 1000`, merge into a placed zombie spawner (stack 1001); restart the server; `/hl inspect` while looking at it -> 1001.
8. Break it -> ONE item (lore says 1,001); place it -> count restored; check the spawn rate is not 1001x faster.
9. TNT / creeper next to a stacked spawner -> it stays (PROTECT). Piston push -> blocked.
10. Try to cancel the place in a WorldGuard region -> merge refused ("You cannot build here").
11. Open `/hl`; shift-click, number-key, drag and drop inside every menu -> nothing moves; no menu icon ever lands in your inventory.
12. Edit `weapons.yml` (damage) and `spawners.yml` (nerf), `/hl reload` -> new values apply; introduce a YAML typo -> reload reports failure and old values stay.

## Anti-duplication design (to verify in the tests above)
- Stack merge writes the block first and removes the item in the same tick; the hand is re-read (never the event's reference); creative stacking disabled by default.
- Break drops are delivered one tick later **only if the block no longer is a spawner** (defuses synthetic `BlockBreakEvent`s from other plugins); creative breaks drop nothing by default.
- Explosions: spawners removed from the block list (PROTECT) or turned into exactly one compressed item (DROP).
- Items are HMAC-signed with the stack count inside the signed payload: editing the count invalidates the item.

## Extra risk after the ItemsAdder removal
- `pack.mcmeta` uses `pack_format 75` (my understanding for 1.21.11) with a `supported_formats` range 46-75; if the client complains about the pack version, adjust that number. Not testable here.
- The animated textures use the pack's `.mcmeta` files; they are copied but not viewed.

## Update: texture fix + hammer wind burst
- Cause of the magenta/black models (from a user screenshot): corrupted PNGs in the source pack. Repaired and re-decoded successfully with Pillow (12/12 files, previews checked: real gold/silver Excalibur atlas). **Not yet re-verified in a game client.**
- `melee-burst` (hammer): code + config added, syntax-checked only; behaviour (launch height, bounce, fall-damage reset) needs in-game tuning via `weapons.yml`.

## Update: pack.mcmeta
- The client marked the pack red (incompatible). Cause: 1.21.9+ expects `min_format`/`max_format`; the pack used the old `pack_format`/`supported_formats`. Now `min_format 69`, `max_format 75` (1.21.11 = 75, confirmed from misode/mcmeta version data). Not re-checked in a client.

## Update: atlas fix
- Magenta/black persisted after the PNG repair. Cause: texture folders outside `block/`/`item/` must be registered in `atlases/blocks.json` / `items.json` (ItemsAdder's generated pack does this; our hand-built pack did not). Added both. All 12 PNGs also verified with Java ImageIO (strict decoder). Not re-checked in a client.

## Update: 4th weapon + visuals
- Added Dragon Katana (DASH ability, velocity dash, no teleport), coloured DUST particles, crescent wave (Excalibur), double helix (Lich Staff), expanding triple rings + pillar (Hammer), after-images (Katana).
- Checked: YAML valid, 4 item definitions resolve to model + textures, 17 PNGs decode with Java ImageIO, javac shows no non-Paper errors. **Not tested in game**: particle density/performance, dash distance (tune `dash-speed`), visuals.
