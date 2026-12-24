# Eternal: Heroes for Marrow

A port of [Eternal: Heroes](https://github.com/OVAWARE/Eternal-Heroes) (NeoForge 1.21.1, 0.17.0) to
[Marrow](https://marrowmc.com), the native Blood mod loader for unmodified vanilla Minecraft.

**Status: in development.** The hero framework, all 14 heroes' data, the power engine, networking, keys, HUD, roster
menu, sounds and beam effects are ported and tested. What powers do to the world (moving players, hurting and throwing
mobs, summons, suits and custom models) waits on Marrow SDK services that don't exist yet: see [PORTING.md](PORTING.md).

The mod id is `ascendant`, as in the NeoForge build. It targets Minecraft **26.4.1**, the version Marrow's `main` supports.

## What works today

- **H** opens the roster: type to search names, descriptions and powers, **Tab** cycles All / Capes / Sorcery / Dark World
  / Favourites, arrows move, **Enter** ascends, **Delete** renounces, **Esc** closes. Where the cursor is free, clicks work
  too: click to view, double-click or **ASCEND** to become, right-click to favourite.
- **Z X C R G** cast powers with each hero's exact cost, cooldown, duration, minimum hold, drain and fusion rules
  (**Z + X** fuses, refunding the half that was running). Infinity is a toggle.
- Energy regenerates at each hero's rate, at a quarter while a power runs. Running dry ends draining powers.
- The server is authoritative: clients only report keys. State syncs every 2 ticks.
- Your hero is saved with the world and comes back when you rejoin.
- Each power plays its NeoForge sound when it starts.
- Heat Vision, Unibeam, Repulsors, Zenith Ray and Inferno draw their beams from your view to the first block they hit.
- HUD: hero name, energy bar, one tile per power with its key, cooldown sweep and active/toggle highlight.

## Build

You need the Blood toolchain and the `marrow` CLI ([quickstart](https://marrowmc.com/docs/quickstart/)).

```bash
marrow test eternal_heroes
marrow fuse --compile eternal_heroes -o pack.clot --mc 26.4.1
marrow inspect pack.clot
```

Put `pack.clot` where your Marrow launcher loads packs. It is needed on both client and server.

## Layout

| File | What it holds |
|---|---|
| `eternal_heroes/marrow.blood` | Mod manifest: id, side, Minecraft version, capabilities, hooks |
| `eternal_heroes/defs.blood` | Hero, ability, strike, flight and lock-on types |
| `eternal_heroes/roster_gen.blood` | All 14 heroes, generated from the Java sources by `tools/gen_heroes.py` |
| `eternal_heroes/engine.blood` | The power engine (`HeroServer.abilityInput`, `tickAbility`, `stopAbility`) |
| `eternal_heroes/protocol.blood` | Input and state packets |
| `eternal_heroes/server.blood` | Per-player state, input, ticking, sounds, saving |
| `eternal_heroes/client.blood` | Keys, the roster menu's state, state packets |
| `eternal_heroes/hud.blood` | HUD and roster menu drawing |
| `eternal_heroes/fx.blood` | Beam effects |
| `eternal_heroes/lib.blood` | Marrow hooks and the shared state box |
| `eternal_heroes/*_tests.blood` | Engine, protocol, menu and SimHost tests |
| `eternal_heroes/assets/ascendant/` | Lang, sounds and textures from the NeoForge build |

To pick up balance changes from the NeoForge repo, run `python3 tools/gen_heroes.py /path/to/Eternal-Heroes`.

## Credits

Eternal: Heroes by OVAWARE. Sounds, textures and translations are the original mod's.
