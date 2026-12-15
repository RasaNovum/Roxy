<h1 align="center">Roxy<br>
<a href="https://www.curseforge.com/minecraft/mc-mods/roxy"><img src="https://img.shields.io/badge/CurseForge-1.19.2, 1.20.1, 1.21.1-orange?style=for-the-badge"></a>
<a href="https://modrinth.com/mod/roxy"><img src="https://img.shields.io/badge/Modrinth-1.19.2, 1.20.1, 1.21.1-green?style=for-the-badge"></a>
<a href="https://twitter.com/Rasa_Novum"><img src="https://img.shields.io/badge/Xitter-black?style=for-the-badge"></a>
<a href="https://discord.gg/TxpknJHMBT"><img src="https://img.shields.io/badge/Discord-5865F2?style=for-the-badge"></a>
<a href=""><img src="https://img.shields.io/badge/Made_In_Canada-d52b1e?style=for-the-badge"></a>
</h1>

**Roxy** allows for the loading of **Voxy** on certain older Minecraft versions on Fabric, Forge and Neoforge.

Voxy is a Fabric LOD rendering mod that is only available on newer versions of Minecraft. Roxy provides a runtime translation and compatibility layer so an official Voxy JAR can run on Minecraft **1.21.1**, **1.20.1** and **1.19.2** across **Fabric**, **NeoForge**, and **Forge**.

You **require** an original [Voxy `0.2.16-beta+1.21.11` JAR](https://modrinth.com/mod/voxy/version/H3w2nVdU) for Roxy to function. Roxy **does not** bundle Voxy and does not work with Voxy 0.2.16-beta for Minecraft `26.1.2`.

## Requirements

### NeoForge 1.21.1

- Neoforge `>=21.1.224`
- Forgified Fabric API `0.116.14+2.3.0+1.21.1`
- Sodium `0.8.12+`
- Voxy `0.2.16-beta+1.21.11`

### Forge 1.20.1

- Forge `>=47.4.28`
- Embeddium `0.3.31`
- Oculus `1.8.0` (optional)
- Voxy `0.2.16-beta+1.21.11`

### Forge 1.19.2

- Forge `>=43.5.2`
- Embeddium `0.3.18.1`
- Oculus `1.6.9a` (optional)
- Voxy `0.2.16-beta+1.21.11`


### Fabric 1.21.1

- Fabric Loader `>=0.19.2`
- Fabric API (`0.115+` / `0.116+`)
- Sodium `0.8.12+`
- Voxy `0.2.16-beta+1.21.11` (placed in `mods/roxy/`, **not** `mods/`)

### Fabric 1.20.1

- Fabric Loader `>=0.19.2`
- Fabric API (`0.92+`)
- Sodium `0.5.8+` (`0.5.13` recommended) or Embeddium `0.3.31`
- Voxy `0.2.16-beta+1.21.11` (placed in `mods/roxy/`, **not** `mods/`)


## Fabric Installation

Because Fabric Loader validates every JAR in top-level `mods/` before any mod code can run, placing `voxy-0.2.16-beta+1.21.11.jar` directly inside `mods/` will trigger Fabric's incompatible-mod screen.

1. Place `roxy-<version>-fabric+mc<version>.jar` in your instance's `mods/` folder along with Fabric API and Sodium (or Embeddium on 1.20.1).
2. Place the untouched `voxy-0.2.16-beta+1.21.11.jar` inside **`mods/roxy/`** (or launch once and Roxy will automatically create `mods/roxy/` and open a guided setup screen).
3. **Modpacks (`.mrpack`):** Pack authors can install Voxy automatically by setting `"path": "mods/roxy/voxy-0.2.16-beta+1.21.11.jar"` in `modrinth.index.json`.
4. **Addons with a `"depends": {"voxy": ...}` on Fabric:** Roxy registers Voxy's runtime container dynamically when the Voxy JAR is present. If a third-party Fabric addon declares a hard `voxy` dependency that Fabric's `ModResolver` checks before launch, add a dependency override in `config/fabric_loader_dependencies.json`:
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

Roxy is compatible with many of the usual mod suspects, with some highlights being:

- Iris (with shaders that have existing voxy support)
- Fog & BetterFog
- Create (and many create addons, such as aeronautics!)
- Voxy Worldgen v2 (Voxygen)
- Voxy Seedgen
- Chunky & Chunksmith
- Nvidium/ Acedium Sodiumized
- C2ME + C2ME OCL
- Veil & Sable
- TerraFirmaCraft

Many major incompatibilities that are present with Voxy natively on Fabric will also remain when using Roxy. Please be aware of this when reporting issues.

AMD GPUs using Mesa on Linux may show terrain-shaped gaps in shader-rendered water because of Mesa's Hyper-Z depth compression. If you experience this, add `AMD_DEBUG=nohyperz` to the launcher's instance environment variables and restart the game.

Please report any major incompatibilities or bugs, along with logs, on the [GitHub Issues](https://github.com/RasaNovum/Roxy/issues) page.

## Mac support

Roxy supports macOS 15.4+ on Apple Silicon macs through [GLA](https://modrinth.com/mod/gla), which is a **required** dependency for mac users. In addition, you may find that [Slipstream](https://modrinth.com/mod/slipstream) improves your performance on mac and it is recommended to use both GLA and Slipstream alongside Roxy.

## License

MIT. This does not relicense Voxy; Voxy remains All Rights Reserved and is not redistributed.
