# Wayworn

Wayworn remembers where you walk. Every step leaves a small square mark on the block under your foot, and the more often you pass by, the stronger the mark gets. Your usual ways through caves, bases and forests show up on their own, and so do the paths you never took.

## Features

- Marks stay. They are saved per world, server and dimension and are still there the next time you play.
- Busy paths get stronger. One pass leaves a faint mark, about ten passes a solid one.
- Colour profiles. Earth, Ice and Ember out of the box, colours can be changed in `config/wayworn.properties`.
- Glow mode. Marks light up in the dark, and with shader packs they glow like a torch.
- Hide them with one key. Recording goes on while they are hidden.
- Forget a place. Deletes all marks of the current world and dimension.

## Keys

| Action | Default |
|---|---|
| Make marks glow | G |
| Show or hide marks | H |
| Next colour profile | J |
| Colour profile 1, 2, 3 | not bound |
| Pause or resume recording | not bound |
| Open settings | not bound |

Every key can be changed under Options > Controls > Key Binds > Wayworn, or with "Change keys..." in the Wayworn settings.

## Versions

Fabric, client side only. Needs Fabric API. Mod Menu is optional.

| Minecraft | Jar |
|---|---|
| 1.21.11 | `wayworn-<version>+1.21.11.jar` |
| 26.1, 26.1.1, 26.1.2 | `wayworn-<version>+26.1.jar` |
| 26.2 | `wayworn-<version>+26.2.jar` |
| 26.3 | `wayworn-<version>+26.3.jar` |

## Building

Java 25 is needed to build. Pick the target with `-Pmc_target`:

```
./gradlew build -Pmc_target=26.3
./gradlew runClientGameTest -Pmc_target=1.21.11 --no-configuration-cache
```

## License

Wayworn is released under the [Cloaki License 1.0](LICENSE). You may see, use and change the code. If you publish something that contains it, it goes under the same license, with the notices kept and a link back here. Commercial use has extra rules, and a donation link on your profile already counts. [FORKING.md](FORKING.md) explains everything in plain words.

Copyright (c) 2026 [Cloaki](https://cloaki.de). Not an official Minecraft product and not associated with Mojang or Microsoft.
