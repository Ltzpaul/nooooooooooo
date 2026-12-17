# HAVEN LEGENDARY 1.0.0-BETA

Legendary resource-pack weapons, mob-kill spawner drops and infinite (but heavily nerfed) spawner stacking for a
Paper 1.21.11 Economy / LifeSteal SMP. Package `com.haven.legendary`.

> **Build status - read this first.** The source was written and statically checked, but it has **not been compiled
> against the Paper API and has not been run on a server** (the authoring sandbox could not reach the Paper Maven
> repository). See `docs/TESTING_REPORT.md` for exactly what was and was not verified. Run `mvn clean package`
> on your machine and send me any compiler error - it should be a quick fix.

## Requirements
- Paper 1.21.11, Java 21+ (runs on your Java 25; bytecode is Java 21)
- **No ItemsAdder needed.** Weapon models use the vanilla `item_model` component (MC 1.21.4+) and the small resource pack in `HavenLegendary-ResourcePack.zip`, built from your `peacemc_contents` models/textures.
- Maven 3.8+ to build. No other dependency.

## Build
```bash
mvn clean package
# -> target/HavenLegendary.jar
```

## Install
1. Put `HavenLegendary.jar` in `plugins/`.
2. Start the server once. `plugins/HavenLegendary/` is created with `config.yml weapons.yml spawners.yml messages.yml gui.yml`
   and `secret.key` (signing key - **back it up, never delete it on a live server**).
3. **Resource pack (required for the models):** host `HavenLegendary-ResourcePack.zip` somewhere with a direct download
   link, then either put the link + SHA-1 into `config.yml -> resource-pack` (sent on join), or set it in
   `server.properties` (`resource-pack=`, `resource-pack-sha1=`). SHA-1 of the provided zip:
   `1902cdd3bbe364d0c2cd5aaa2f6e94972b7c2740`. If you already have your own server pack, copy the `assets/` folder of the
   zip into it instead. Without the pack the weapons work but look like a "missing model" cube.
4. Console shows `Weapon 'x' ready: NETHERITE_SWORD + item_model havenlegendary:x` for each weapon.
5. `/havenlegendary give <you> excalibur`.

## Weapons (models taken from your pack - see `docs/MODEL_INVENTORY.md`)
| Weapon | item_model -> pack model | Skill |
|---|---|---|
| Dragon Katana (LEGENDARY) | `havenlegendary:dragon_katana` -> `peacemc:newgenmc/legendary/dragon_katana/normal` | **Dragon Dash** - dash up to 8 blocks slicing and igniting enemies on the path, 9 s |
| Excalibur (LEGENDARY) | `havenlegendary:excalibur` -> `peacemc:newgenmc/legendary/excalibur_sword/normal` | **Holy Slash** - golden crescent wave, up to 5 enemies, 8 s |
| Lich Staff (EPIC) | `havenlegendary:lich_staff` -> `peacemc:newgenmc/legendary/lich_staff` | **Soul Bolt** - twisting double-helix bolt, 18 blocks, slows, 6 s |
| Wrathbone Hammer (EPIC) | `havenlegendary:wrathbone_hammer` -> `peacemc:deka_weapons_cursed_bones/.../wrathbone_hammer` | **Wrath Slam** - triple shock-wave slam + launch, 12 s. **Passive Wind Burst**: every melee hit launches the enemy (and nearby ones) upward; hitting while falling also bounces YOU up, like the Mace |

Right-click to cast. Damage goes through `LivingEntity#damage(amount, player)`, so WorldGuard/GriefPrevention/etc. that
cancel `EntityDamageByEntityEvent` veto the hit. PvP-off worlds, creative/spectator targets, NPCs, armor stands, own
pets and non-friendly-fire teams are skipped. Cooldowns are stored on the player (PDC), so they cannot be reset by
swapping items, dropping the weapon or relogging.

**Authenticity:** every weapon/spawner item carries `id + level + serial` in its PersistentDataContainer plus an HMAC
signature made with `secret.key`. Renamed vanilla items or hand-edited NBT fail verification and do nothing.

**Crafting:** shaped recipes from `weapons.yml` (vanilla material ingredients), removed and re-registered on every reload (no duplicates), auto-discovered in the
recipe book. **Upgrades:** `/hl upgrade` while holding a weapon (levels, cost and bonuses in `weapons.yml`).

## Spawners
- Kill a whitelisted mob -> small configurable chance for **that mob's** spawner (anti-farm: per-player cooldown,
  hourly cap, mob-cramming check, name-tagged and spawner/egg/breeding mobs excluded).
- Right-click a placed spawner with a matching Haven spawner item to merge it (`LONG` count in the block's PDC -
  persists with the chunk, so it survives restarts/unloads). Different mob types never merge. Sneak + right-click places
  a new block instead. Breaking returns the **whole stack as ONE compressed item**; placing it restores the count.
- Spawn eggs cannot change a spawner's type. Pistons cannot move spawners. Explosions leave spawners intact
  (`protection.explosions: PROTECT|DROP|VANILLA`).
- **Nerf:** delays, spawn count, max nearby, player range, spawn range, area cap. The stack count only influences speed
  through `nerf.stack-mode` (default `LOG`, capped at x2.5, never below 160 ticks) and **never multiplies the number of
  mobs per cycle**. `NONE | LOG | SQRT | LINEAR` let you experiment.
- `/hl spawner <player> <mob> [amount]` gives ONE compressed spawner worth `<amount>` spawners.

## Commands & permissions
| Command | Permission |
|---|---|
| `/havenlegendary` (`/hl`), `menu`, `weapons` | `havenlegendary.menu` (default: everyone) |
| `upgrade` | `havenlegendary.use` (default: everyone) |
| `give`, `spawner`, `reload`, `inspect`, `debug` | `havenlegendary.admin` (default: op) |

## Known limitations
- No weapon needs a database; SQLite is intentionally not used (all state lives in item/block/player PDC).
- Protection plugins are respected through events, not through plugin-specific APIs. The synthetic `BlockPlaceEvent`
  used for the stack-build check may appear in block loggers as a placement attempt.
- WorldEdit/commands/other plugins that remove or move spawner blocks directly bypass the protections.
- Custom animations are not claimed: the pack's animated textures are only displayed by the resource pack itself.
- Weapon abilities have no WorldGuard-flag integration (only event cancellation).

## Resource pack note
The textures in the original `peacemc_contents` pack are deliberately corrupted (bad CRC / zlib checksum + a custom `iaPR`
chunk, an ItemsAdder anti-leak measure), which makes the client show magenta/black. The PNGs in
`HavenLegendary-ResourcePack.zip` were repaired (pixel data untouched, valid checksums, proprietary chunk removed).

Atlas note: the models' textures live in `newgenmc/` and `deka_weapons_cursed_bones/` (not `item/`/`block/`), so the pack
ships `assets/minecraft/atlases/blocks.json` + `items.json` registering those folders. Without them the client shows the
models with magenta/black "missing texture" faces.

## Skill visuals
Effect specs in `weapons.yml` support coloured dust: `DUST:count:dx:dy:dz:speed:RRGGBB:size` and
`DUST_COLOR_TRANSITION:count:dx:dy:dz:speed:FROM:TO:size`. Each ability has `cast`, `trail`, `arc` (crescent / helix /
after-images / pillar) and `impact` sets. Lower `effects.particle-density` in `config.yml` if clients lag.
