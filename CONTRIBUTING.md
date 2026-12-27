# Contributing

Please read the [community guidelines](CODE_OF_CONDUCT.md).

For a bug, include the steps that reproduce it and what you expected. For a new feature, describe the player experience and any changes to existing bottles. Use [private reporting](SECURITY.md) for security concerns.

## Pull requests

1. Create a branch from `main`. Keep each change focused.
2. Add regression tests in `test/Checks.java` for XP calculations or `test/PaperChecks.java` for item and inventory behavior.
3. Follow the [build instructions](README.md#build-and-test). The build must pass before merging.
4. Include test results in the pull request. For gameplay changes, describe what you checked in game and which Paper build you used.

Preserve stored XP across configuration edits. Validate item data before consuming a bottle or crediting XP. Include a migration plan for changes to the saved format.

Keep server files, logs and credentials out of commits. Contributions use the [MIT License](LICENSE).
