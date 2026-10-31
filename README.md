<h1 align="center">Roxy<br>
<a href="https://www.curseforge.com/minecraft/mc-mods/roxy"><img src="https://img.shields.io/badge/CurseForge-Forge-orange?style=for-the-badge"></a>
<a href="https://modrinth.com/mod/roxy"><img src="https://img.shields.io/badge/Modrinth-Forge-green?style=for-the-badge"></a>
<a href="https://discord.gg/TxpknJHMBT"><img src="https://img.shields.io/badge/Discord-5865F2?style=for-the-badge"></a>
</h1>

**Roxy** loads the original Fabric Voxy mod on Forge through a Minecraft, loader, and renderer translation layer.

Install the original **Voxy 0.2.16-beta for Minecraft 1.21.11** alongside Roxy. Download it from [Voxy on Modrinth](https://modrinth.com/mod/voxy/version/H3w2nVdU). Roxy adapts a temporary copy at startup; Voxy is not bundled or redistributed.

## Requirements

Both targets use Java 17. Install the versions matching your Minecraft version:

| Minecraft | Forge | Embeddium | Oculus for shaders |
| --- | --- | --- | --- |
| 1.20.1 | 47.4.28 | 0.3.31 | 1.8.0 |
| 1.19.2 | 43.5.2 | 0.3.18.1 | 1.6.9a |

Oculus is optional when using vanilla rendering. Voxy's GPU requirements still apply. Forgified Fabric API is not required.

Open **Options → Video Settings → Roxy**, or **Mods → Roxy/Voxy → Config**, to change Voxy's settings in Embeddium's native menu. The page includes render distance, worker threads, LOD detail, recording, and ambient occlusion. The 1.20.1 build also exposes distant fog controls for supported Fog builds and **Enable seasonal LoD updates** when TerraFirmaCraft is installed. TFC seasonal updates are opt-in. Shader packs control LOD fog while shaders are active.

## Building

The two Forge targets have separate source directories under `versions/`, with shared build configuration at the root.

```powershell
.\gradlew.bat :1.20.1:build
.\gradlew.bat :1.19.2:build
```

For a development client, supply the original Voxy jar or place it in the target's `runs/client/mods` directory:

```powershell
.\gradlew.bat :1.20.1:runClient "-ProxyVoxyJar=C:\path\voxy-0.2.16-beta+1.21.11.jar"
```

Artifacts are written to each version's `build/libs` directory. Install the main Roxy jar; the sources and Fabric shim jars are development outputs.

Optional compatibility is limited to mods available for each target. The 1.20.1 port retains the applicable Create, Dynamic Trees, TFC, Chunky/Chunksmith, Power Grid, Colorwheel, and fog adapters. Integrations without a release for the target version are omitted.

## License

MIT. Bundled libraries retain their original licenses. Voxy remains All Rights Reserved and is supplied separately.
