<div align="center">

# Wayworn

**Wayworn remembers where you walk. Every step leaves a mark, and busy paths get stronger.**

[![Modrinth](https://img.shields.io/badge/Modrinth-Download-1bd96a?style=flat-square&logo=modrinth&logoColor=white)](https://modrinth.com/mod/wayworn)
[![CurseForge](https://img.shields.io/badge/CurseForge-Download-f16436?style=flat-square&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/wayworn)
[![Release](https://img.shields.io/github/v/release/Cloakyi/wayworn?style=flat-square&color=555&label=Release)](https://github.com/Cloakyi/wayworn/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/Cloakyi/wayworn/build.yml?branch=main&style=flat-square&label=Build)](https://github.com/Cloakyi/wayworn/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20%7C%2026.1%20to%2026.3-555?style=flat-square)
![Fabric](https://img.shields.io/badge/Loader-Fabric-dbd0b4?style=flat-square)
[![License](https://img.shields.io/badge/License-Cloaki%20License-555?style=flat-square)](LICENSE)

<img src="docs/images/earth-shaders.png" width="820" alt="Brown square marks on grass, one for each step, with a shader pack">

[Download](https://modrinth.com/mod/wayworn) · [Wiki](https://github.com/Cloakyi/wayworn/wiki) · [Changelog](CHANGELOG.md) · [Report a bug](https://github.com/Cloakyi/wayworn/issues/new/choose)

</div>

<br>

## <img src="https://cdn.modrinth.com/data/cached_images/ab222e2e712612b189883a9529567dcafdc602da.png" width="24" alt="Pixel ladybug icon"> The idea

Every step leaves a small square mark on the block under your foot. The more often you pass by, the stronger the mark gets. Your usual ways through caves, bases and forests show up on their own, and so do the paths you never took.

It is a memory for your ways, not decoration. The marks do not fade. They are saved per world, server and dimension and are still there the next time you play.

## <img src="https://cdn.modrinth.com/data/cached_images/501bc86a5da826baf1660f0e99878f8adc064e8b.png" width="24" alt="Pixel check mark icon"> What Wayworn does

| | |
|---|---|
| Marks stay | Saved per world, server and dimension in `<gameDir>/wayworn/` |
| Busy paths get stronger | One pass leaves a faint mark, about ten passes a solid one |
| Colour profiles | Earth, Ice and Ember out of the box, colours can be changed in `config/wayworn.properties` |
| Glow mode | Marks light up in the dark, and with shader packs they glow like a torch |
| Glow strength | 10 to 300 %. Above 100 % the marks add light to the ground, so they are easy to see by day too |
| Glow colour | How much of the profile colour the glow keeps. Less turns it toward white light |
| Hide them | One key hides the marks. Recording goes on while they are hidden |
| Pause recording | Keep the old marks and add no new ones |
| Forget a place | Deletes all marks of the current world and dimension |
| Draw distance | 32 to 256 blocks, 64 by default |
| Everywhere | Works in singleplayer and on any server. Only your own steps are recorded, and nothing is sent to the server |
| Lightweight | Client side only, no extra entities and no network traffic |

Marks only appear while you walk on the ground. There are none while you fly, swim, ride something or are in spectator mode.

<div align="center">

<img src="docs/images/ice-glow-shaders.png" width="400" alt="Glowing marks on grass with a shader pack"> <img src="docs/images/glow-night-shaders.png" width="400" alt="Glowing blue marks on dark ground at night with a shader pack">

</div>

## <img src="https://cdn.modrinth.com/data/cached_images/d982cde41463b81d29fdff97c71eb20de11fe38a.png" width="24" alt="Pixel lever icon"> Keys

| Action | Default |
|---|---|
| Make marks glow | **G** |
| Show or hide marks | **H** |
| Next colour profile | **J** |
| Colour profile 1, 2, 3 | not bound |
| Pause or resume recording | not bound |
| Open settings | not bound |

Every key can be changed under *Options › Controls › Key Binds › Wayworn*, or with **Change keys...** in the Wayworn settings. The settings also open from [Mod Menu](https://modrinth.com/mod/modmenu).

<div align="center">

<img src="docs/images/ice-shaders.png" width="400" alt="Blue marks on grass with a shader pack">

</div>

## <img src="https://cdn.modrinth.com/data/cached_images/9d0bf07626db022a6789547fbc2b9f52b9dfb055.png" width="24" alt="Pixel chest icon"> Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version
2. Download the Wayworn file for that version. The version is in the file name, for example `wayworn-1.1.0+26.3.jar`
3. Put [Fabric API](https://modrinth.com/mod/fabric-api) and Wayworn into your `mods` folder
4. Start the game and walk around

For glowing marks with shaders, also install [Iris](https://modrinth.com/mod/iris) and a shader pack.

## <img src="https://cdn.modrinth.com/data/cached_images/28ef5fb89fc49aac86e4a6e941c05dae38d99c4f.png" width="24" alt="Pixel puzzle piece icon"> Versions

Fabric, client side only. Needs Fabric API. Mod Menu is optional.

| Minecraft | Jar |
|---|---|
| 1.21.11 | `wayworn-<version>+1.21.11.jar` |
| 26.1, 26.1.1, 26.1.2 | `wayworn-<version>+26.1.jar` |
| 26.2 | `wayworn-<version>+26.2.jar` |
| 26.3 | `wayworn-<version>+26.3.jar` |

## <img src="https://cdn.modrinth.com/data/cached_images/fa84eeb7ab6355f19b77751e779c50a4ed7087b9.png" width="24" alt="Pixel pickaxe icon"> How it works

Wayworn counts your walking distance. Every 0.75 blocks one foot touches the ground, left and right in turn, and the block under that foot gets a mark. A block keeps one mark, the last step wins, and it counts how often you were there. A new visit counts when the last step on that block is more than 3 seconds old, so one walk over a block is one visit. At 10 visits a mark has full strength.

The marks are drawn as flat squares on top of the blocks, 0.3 blocks wide. In normal mode they use the world's light and darken the ground. In glow mode they are drawn the way vanilla draws spider eyes, which shader packs treat as a light source. Above 100 % glow strength a second, added layer is drawn under each mark the way vanilla draws a charged creeper's aura: its colour is added to what is already on screen, so the mark gets brighter than the ground under it.

| File | Purpose |
|---|---|
| [`TrackRecorder.java`](src/main/java/dev/cloakiy/wayworn/TrackRecorder.java) | Turns movement into steps |
| [`TrackStore.java`](src/main/java/dev/cloakiy/wayworn/TrackStore.java) | Keeps the marks and saves them to disk |
| [`TrackRenderer.java`](src/main/java/dev/cloakiy/wayworn/TrackRenderer.java) | Draws the marks |
| [`Settings.java`](src/main/java/dev/cloakiy/wayworn/Settings.java) | Settings and colour profiles |
| [`Wayworn.java`](src/main/java/dev/cloakiy/wayworn/Wayworn.java) | Entrypoint, keys and file locations |
| [`WaywornScreen.java`](src/main/java/dev/cloakiy/wayworn/WaywornScreen.java) | Settings screen |

The [wiki](https://github.com/Cloakyi/wayworn/wiki/How-it-works) explains it in more detail.

## <img src="https://cdn.modrinth.com/data/cached_images/d982cde41463b81d29fdff97c71eb20de11fe38a.png" width="24" alt="Pixel lever icon"> Building

Requires JDK 25. Pick the Minecraft version with `-Pmc_target`:

```bash
./gradlew build                    # Minecraft 26.3
./gradlew build -Pmc_target=1.21.11 # or 26.1, 26.2
./gradlew runClientGameTest -Pmc_target=1.21.11 --no-configuration-cache
```

The jar is written to `build/libs/`. Each target is set up in `versions/<target>/gradle.properties`. Code that differs between Minecraft versions lives in `versions/compat/`.

## <img src="https://cdn.modrinth.com/data/cached_images/28ef5fb89fc49aac86e4a6e941c05dae38d99c4f.png" width="24" alt="Pixel puzzle piece icon"> Contributing

Bug reports, compatibility reports and pull requests are welcome. Please read the [contributing guide](CONTRIBUTING.md) first.

[Bug report](https://github.com/Cloakyi/wayworn/issues/new?template=bug_report.yml) · [Compatibility report](https://github.com/Cloakyi/wayworn/issues/new?template=compatibility_report.yml) · [Feature request](https://github.com/Cloakyi/wayworn/issues/new?template=feature_request.yml)

## License

Wayworn is released under the [Cloaki License 1.0](LICENSE). You may see, use and change the code. If you publish something that contains it, it goes under the same license, with the notices kept and a link back here. Commercial use has extra rules, and a donation link on your profile already counts. [FORKING.md](FORKING.md) explains everything in plain words.

<br>

---

<div align="center">

<sub>

[cloaki.de](https://cloaki.de) · [Modrinth](https://modrinth.com/user/Cloaki) · [Discord](https://discord.gg/suwEMTC9b7) · [support@cloaki.de](mailto:support@cloaki.de)

[License](LICENSE) · [Notice](NOTICE.md) · [Forks & reuse](FORKING.md) · [Impressum](https://cloaki.de/impressum/) · [Datenschutz](https://cloaki.de/datenschutz/) · [Haftungsausschluss](https://cloaki.de/haftung/)

© 2026 Cloaki. Wayworn is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.

</sub>

</div>
