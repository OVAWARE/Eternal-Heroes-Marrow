# Eternal Heroes for Marrow

A hybrid port of [Eternal Heroes](https://github.com/OVAWARE/Eternal-Heroes/tree/a40e13813cef3c7dfde1a9b44f3a7b801eec9ed1) for **Minecraft 26.4.1, Marrow 0.3.2, SDK 3 and JDK 25**. Keep the pack and companion together. Both are required.

## Install

1. Use a separate vanilla 26.4.1 Prism instance with JDK 25. Install Marrow 0.3.2 following the [Marrow guide](https://marrowmc.com/docs/quickstart/).
2. Put `eternal-heroes.jar` beside the installed `marrow-agent-core.jar`. Keep the original filename of the Marrow agent. Place `pack.clot` in the instance's Marrow pack location.
3. Put `-javaagent:/absolute/path/to/eternal-heroes.jar` **before** Marrow's existing agent argument. Set the existing `-Dmarrow.clot` to the absolute path to this pack. Keep Marrow's other JVM arguments. Example for Linux with all files in one directory, replacing /opt/heroes with your path

   ```text
   -Xss8m --enable-native-access=ALL-UNNAMED -javaagent:/opt/heroes/eternal-heroes.jar -javaagent:/opt/heroes/marrow-agent-core.jar -Dmarrow.mc=26.4.1 -Dmarrow.dll=/opt/heroes/libmarrow.so -Dmarrow.clot=/opt/heroes/pack.clot
   ```

4. Start a fresh test world. Powers can destroy terrain. Back up existing worlds before use. For multiplayer every participant and the server need the same versions, pack and companion. Dedicated servers are unverified.

The companion uses the JDK class-file API to connect Minecraft's entity registries, damage, player movement and renderer to Marrow's 26.4.1 adapter. It loads Mc264Hooks before Marrow installs its class transformer to avoid a duplicate-definition error in 0.3.2. The Blood module draws the HUD and roster from a local Marrow packet. Player input and server updates travel on MarrowPayload with an Eternal Heroes protocol header. The server runs the original ability classes and stores persistent hero choices in the world's ascendant folder.

## Controls

Press **H** to open or close the roster. Use the arrow keys to move, **Enter** to select, and **K** to toggle the highlighted costume. The first entry clears your powers. Press **V** to lock on. Attack with an empty hand. Use **Z**, **X**, **C**, **G**, **R**, and **Z + X** for the powers shown on the HUD. Hold and release charged powers. Double-tap jump to fly on flying heroes and sprint forward to boost. Movement varies by hero. See the [original controls and ability descriptions](https://github.com/OVAWARE/Eternal-Heroes/blob/a40e13813cef3c7dfde1a9b44f3a7b801eec9ed1/README.md).

## Build and test

Install Python 3.10+, JDK 25, Blood 0.0.22, Clang 16+ and Marrow 0.3.2 on PATH. Set MARROW_LIB to the runtime lib directory if it differs from ~/.local/share/marrow/runtimes/0.3.2/lib. Run `python3 build.py`. It downloads the official Minecraft client and dependencies into a local cache, runs Marrow SimHost tests, compiles and inspects the clot, builds the companion, and runs a combined JVM bootstrap test. Output is in `build/Eternal-Heroes-Marrow.zip`. Minecraft and Marrow binaries are excluded.

## Fidelity and testing

All 15 hero definitions, 86 unique abilities, 82 base combo entries and 56 power entity types are present. Server logic retains the original timings, costs, fusions and hero-specific rules. Minecraft damage types use the minecraft:ascendant/ path so Marrow can expose them to the vanilla registry. NeoForge-specific conditional datapack entries are skipped.

This is a work in progress. The keyboard roster and HUD differ from the original menu. Search, favourites, key rebinding, the full cinematics, shaders, player model extensions, custom voice loading, first-person poses, and detailed per-power renderers are incomplete. Power entities use particle markers. Third-person clips use vanilla rigid limbs. The bootstrap tests check registration and clip presence. They do not establish in-world gameplay, rendering, all movement interactions or network parity.
