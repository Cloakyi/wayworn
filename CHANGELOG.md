# Changelog

## [1.1.0] - 2026-12-07

- New: **Glow strength** (10 to 300 %) sets how strongly the marks shine in glow mode. Over 100 % they add light to the ground, so they are easy to see by day too.
- New: **Glow colour** (0 to 100 %) sets how much of the profile colour the glow keeps; less turns it toward white light. 75 % looks like 1.0.0.
- Both are in the settings screen and in `config/wayworn.properties` (`glow.strength`, `glow.colour`).

## [1.0.0] - 2026-12-07

First release.

- Marks where you walk: a small square on the block under your foot, stronger the more often you pass by.
- Marks are saved per world, server and dimension.
- Three colour profiles (Earth, Ice, Ember), colours changeable in `config/wayworn.properties`.
- Glow mode: marks light up in the dark and glow with shader packs.
- Keys: G glow, H show or hide, J next colour; one key per colour profile and keys for recording and settings, all changeable.
- Settings screen with Mod Menu support, "Change keys..." opens the key binds at the Wayworn section.
- Minecraft 1.21.11, 26.1 to 26.1.2, 26.2 and 26.3.
