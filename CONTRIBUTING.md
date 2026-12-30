# Contributing

Please read the [community guidelines](CODE_OF_CONDUCT.md).

For a bug, include the steps that reproduce it and what you expected. For a new feature, describe the player experience and any changes to existing bottles. Use [private reporting](SECURITY.md) for security concerns.

## Pull requests

1. Create a branch from `main`. Keep each change focused.
2. Add regression tests in `test/Checks.java` for XP calculations or `test/PaperChecks.java` for item and inventory behavior.
3. Follow the [build instructions](#build-and-test). The build must pass before merging.
4. Include test results in the pull request. For gameplay changes, describe what you checked in game and which Paper build you used.

Preserve stored XP across configuration edits. Validate item data before consuming a bottle or crediting XP. Include a migration plan for changes to the saved format.

Keep server files, logs and credentials out of commits. Contributions use the [MIT License](LICENSE).

## Build and test

Use Windows with PowerShell 7.4 or later and set `JAVA_HOME` to a JDK 25 installation. Download [Paper 26.3 build 278](https://fill-data.papermc.io/v1/objects/4f241ca112ac83c862ef6ccb06fa9b6f89a2e65a3ca20d0d3e0ab90815683a80/paper-26.3-278.jar). From the repository root, run the following command with the path to your Paper JAR.

```powershell
./build.ps1 -Paper "C:/path/to/paper-26.3-278.jar"
```

You can also set `PAPER_JAR` or put `paper-26.3-278.jar` in the repository root and run `./build.ps1`. The script checks the Paper SHA-256 before executing it.

The first build downloads dependencies from Maven Central and uses Paperclip to prepare the Minecraft server files. It runs XP arithmetic tests and simulated Paper interactions without starting a game server. The resulting `DirtyPeanutXPBottles-0.9.2.jar` is in the repository root.
