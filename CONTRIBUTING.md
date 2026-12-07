# Contributing to Wayworn

Thanks for helping out! Wayworn does one thing: it remembers where you walk and shows it. Please keep that in mind when suggesting features.

## Reporting bugs

1. Check the [existing issues](https://github.com/Cloakyi/wayworn/issues) and the [Troubleshooting](https://github.com/Cloakyi/wayworn/wiki/Troubleshooting) page first.
2. Open a [bug report](https://github.com/Cloakyi/wayworn/issues/new?template=bug_report.yml) and fill in every field.
3. Attach your `logs/latest.log` and, if possible, a screenshot or video.

Problems with another mod, shader pack or resource pack go into a [compatibility report](https://github.com/Cloakyi/wayworn/issues/new?template=compatibility_report.yml).

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Build with `./gradlew build -Pmc_target=<target>` (JDK 25) for every target your change touches, and test the jar in game, with and without shaders. The targets are `1.21.11`, `26.1`, `26.2` and `26.3`.
3. Keep changes focused. One fix or feature per pull request.
4. Add an entry to [CHANGELOG.md](CHANGELOG.md) under a new "Unreleased" heading.
5. Fill in the pull request template.

Code that differs between Minecraft versions goes into `versions/compat/`, not into `src/main`.

## Code style

- Follow the style of the existing code: tabs in Gradle files, four spaces in Java.
- Keep comments short and explain *why*, not *what*.

## License

By contributing you agree that your contribution is licensed under the [Cloaki License](LICENSE) and that it may carry the copyright notice described in [NOTICE.md](NOTICE.md). New Java files start with the two-line SPDX header used in the existing files:

```java
// SPDX-License-Identifier: LicenseRef-Cloaki
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.
```

Want to publish your own version instead? Read [FORKING.md](FORKING.md).
