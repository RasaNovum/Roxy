<h1 align="center">Roxy<br>
<a href="https://www.curseforge.com/minecraft/mc-mods/roxy"><img src="https://img.shields.io/badge/CurseForge-1.21.1-orange?style=for-the-badge"></a>
<a href="https://modrinth.com/mod/roxy"><img src="https://img.shields.io/badge/Modrinth-1.21.1-green?style=for-the-badge"></a>
<a href="https://twitter.com/Rasa_Novum"><img src="https://img.shields.io/badge/Xitter-black?style=for-the-badge"></a>
<a href="https://discord.gg/TxpknJHMBT"><img src="https://img.shields.io/badge/Discord-5865F2?style=for-the-badge"></a>
<a href=""><img src="https://img.shields.io/badge/Made_In_Canada-d52b1e?style=for-the-badge"></a>
</h1>

**Roxy** allows for the loading of **Voxy** on older Minecraft versions and additional mod loaders through runtime bytecode patching.

Voxy is an All-Rights-Reserved Fabric LOD rendering mod targeting Minecraft 1.21.11. Roxy provides a runtime translation and compatibility layer so an untouched official Voxy JAR can run on Minecraft **1.21.1** and **1.20.1** across **Fabric**, **NeoForge**, and **Forge** without bundling or redistributing Voxy.

You **require** an original [Voxy `0.2.16-beta+1.21.11` JAR](https://modrinth.com/mod/voxy/version/H3w2nVdU) for Roxy to function. Roxy **does not** bundle Voxy and does not work with Voxy builds for Minecraft `26.1.2`.

## Requirements

### Fabric 1.21.1
- Minecraft `1.21.1` (Java 21)
- Fabric Loader `>=0.16.0`
- Fabric API (`0.115+` / `0.116+`)
- Sodium `0.8.12+`
- Voxy `0.2.16-beta+1.21.11` (placed in `mods/roxy/`, **not** `mods/`)

### Fabric 1.20.1
- Minecraft `1.20.1` (Java 17)
- Fabric Loader `>=0.16.0`
- Fabric API (`0.92+`)
- Sodium `0.5.8+` (`0.5.13` recommended) or Embeddium `0.3.31`
- Voxy `0.2.16-beta+1.21.11` (placed in `mods/roxy/`, **not** `mods/`)

### NeoForge 1.21.1
- Minecraft `1.21.1` (NeoForge)
- Forgified Fabric API
- Sodium `0.8.12+`
- Voxy `0.2.16-beta+1.21.11`

## Fabric Installation

Because Fabric Loader validates every JAR in top-level `mods/` before any mod code can run, placing `voxy-0.2.16-beta+1.21.11.jar` directly inside `mods/` will trigger Fabric's incompatible-mod screen.

1. Place `roxy-<mcVersion>-Fabric-*.jar` in your instance's `mods/` folder along with Fabric API and Sodium (or Embeddium on 1.20.1).
2. Place the untouched `voxy-0.2.16-beta+1.21.11.jar` inside **`mods/roxy/`** (or launch once — Roxy automatically creates `mods/roxy/` and opens a guided setup screen where you can drag and drop the downloaded Voxy JAR directly onto the Minecraft window, then restart).
3. **Modpacks (`.mrpack`):** Pack authors can install Voxy automatically by setting `"path": "mods/roxy/voxy-0.2.16-beta+1.21.11.jar"` in `modrinth.index.json`.
4. **Addons with a hard `"depends": {"voxy": ...}` on Fabric:** Roxy registers Voxy's runtime container dynamically when the Voxy JAR is present (without declaring `"provides": ["voxy"]` in Roxy's `fabric.mod.json`). If a third-party Fabric addon declares a hard `voxy` dependency that Fabric's `ModResolver` checks before launch, add a dependency override in `config/fabric_loader_dependencies.json`:
   ```json
   {
     "version": 1,
     "overrides": {
       "<addon-mod-id>": {
         "-depends": {
           "voxy": "*"
         }
       }
     }
   }
   ```

## Compatibility

Roxy supports the following ecosystem mods (see [documentation/FABRIC_COMPATIBILITY.md](documentation/FABRIC_COMPATIBILITY.md) for exact Fabric version details):

- Sodium (`0.8.12` on 1.21.1; `0.5.13` & Embeddium `0.3.31` on 1.20.1) + Reese's Sodium Options & ModMenu
- Iris Shaders (`1.8.13+` on 1.21.1; `1.7.6` on 1.20.1)
- Indium (`1.20.1` alongside Sodium `0.5.13`)
- Fog (IMB11) & BetterFog
- Create (`0.5.1-f/j` & `6.0.x` static belt LOD support) + Colorwheel
- Voxy Worldgen v2 / Voxygen
- Chunky (native Voxy Fabric mixin) & Chunksmith
- Flashback (native Voxy Fabric mixin)
- Acedium / Nvidium
- C2ME (automatic `lwjgl-zstd` deduplication when C2ME OpenCL is present)
- Veil & Sable (`1.21.1`)

Many major incompatibilities that are present with Voxy natively on Fabric will also remain when using Roxy. Please be aware of this when reporting issues.

AMD GPUs using Mesa on Linux may show terrain-shaped gaps in shader-rendered water because of Mesa's Hyper-Z depth compression. Add `AMD_DEBUG=nohyperz` to the launcher's instance environment variables and restart the game.

Roxy 0.4.1+ adds experimental macOS support. A separate patch bundle is required, found [here](Roxy-macOS-compat), with instructions on how to set up the patch for Prism or Modrinth launchers found [here](Roxy-macOS-compat/setup-guide.md).

Please report any major incompatibilities or bugs, along with logs, on the [GitHub Issues](https://github.com/RasaNovum/Roxy/issues) page.

## License

MIT. This does not relicense Voxy; Voxy remains All Rights Reserved and is not redistributed.
