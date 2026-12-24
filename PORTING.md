# Porting status

Ported from Eternal: Heroes `c1e374c` (0.17.0, "Add Meridian, the fourteenth hero") against Marrow `main` at `4812777`
(2026-12-24). The rule for this pass: port what Marrow supports natively, no workarounds (no driving vanilla `/tp`,
`/damage` or `/effect` through `Admin.exec_cmd`).

## Done

| NeoForge | Marrow |
|---|---|
| `Hero`, `Ability`, `Strike`, `FlightProfile`, `LockProfile` records | `defs.blood`, `roster_gen.blood` (every number generated from the Java) |
| `HeroServer.abilityInput` / `tickAbility` / `stopAbility` / `startCooldown` | `engine.blood` |
| Fusion (`Ability.fuse`, `fusedFrom`), refunds, free casting cap | `engine.blood` |
| `HeroData` synced fields, `Net.Vitals`, `Net.SyncState` | `protocol.blood`, `server.blood` |
| Keybinds (`H`, `Z`, `X`, `C`, `R`, `G`) | `client.blood` |
| `HeroSelectScreen` (search, groups, favourites, ascend, renounce) | `client.blood`, `hud.blood` |
| `HeroHud` energy and cooldowns | `hud.blood` |
| Saved hero per player | `server.blood` (`Save` blobs) |
| Ability start sounds | `server.blood` (`WorldWrite.play_sound`) |
| Heat Vision, Unibeam, Repulsor, Zenith Ray, Inferno beams | `fx.blood` (`Gpu.beam_draw`, local player) |
| Lang, sounds, textures | `assets/ascendant/` |

## Waiting on Marrow

Reported upstream in a GitHub issue to MarrowMC/marrow. These are SDK v2 gaps, not port bugs.

| Missing in Marrow | What it blocks here |
|---|---|
| Setting a player's velocity, teleporting, or toggling flight (`World.player_set_move` exists in the runtime but the host never reads it; no `CMD_TELEPORT` handler) | Hover and sprint flight, Overdrive's run, Malevolent's leaps, Weaver's swinging, dodges, dashes (My Jarona, Shortcut, lock-on chase), Paragon's ploughing, every power that moves its caster |
| Live entity mirroring: entity ids, position, health, type, entity raycasts (`apply_damage` on mobs returns `WORLD_ENTITY_MIRROR_UNWIRED`) | Every hit: combo strikes, beams' damage, cones, blasts, domains, lock-on, grabs and throws, knockback and launches |
| Live entity spawning (`CMD_ENTITY_SPAWN` is not handled by the 26.4.1 adapter) | Summons and projectiles: Hounds, Owl, Gloamwing, Serpent, Flower Friends, Gaster Blasters, bones, swords, stars, missiles, Legion, vents, meteors, chaos bombs, horses, Devilsknife |
| Effects and attributes on mobs and players (max health, speed, scale, slowness) | Bonus health, Infinity's slow, Blue Soul, Solstice, Zero Second's freeze, domain freezes, Honey Kiss, Reverse Cursed Technique's heal |
| A player render hook (replace, hide or layer onto the player model; limb poses; first-person arms) | Suits and costumes, combo and power animations (`client/anim`), Paragon's eyes, transformations (Omega Flowery, Midnight, the Knight's bird) |

Also not ported yet, and possible today but large:

- Custom models for summons and effects as `Gpu.mesh_upload_v32` meshes (the NeoForge build draws them procedurally in
  Java renderers). Only useful once summons exist.
- Ability icons in the HUD (needs an atlas manifest for `Ui.sprite`). The HUD shows each power's initial.
- Shaders (domains, heat haze, shockwaves) from `assets/ascendant/shaders`.
- Cinematics (domain expansion cards, The Roaring, Strung Up camera work) via `Gpu.set_camera`.
- Datapack grants and locks (`data/ascendant/ascendant/hero/*.json`), commands, config.
- Mouse-claimed controls (Heat Vision's blast and focus, throws): the client sends the clicks; the server ignores them
  until the effects exist.

## Picking this up again

1. When Marrow adds the services above, put each power's world effect in a new `powers/` folder keyed by ability id,
   driven by the `PowerEvent`s `engine.blood` already emits (`Started`, `Ticked`, `Ended`, `Toggled`).
2. Port movement next (flight profiles are already in `HeroDef.flight`), then combat (`HeroDef.combo`, `HeroDef.lock`),
   then summons.
3. Keep `tools/gen_heroes.py` as the single source of hero numbers.
