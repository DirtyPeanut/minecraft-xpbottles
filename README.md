<img align="right" width="116" height="116" src="docs/images/logo.png" alt="Peanut-shaped bottle filled with green XP">

# Dirty Peanut XP Bottles

Players can store XP in bottles at an enchanting table. Drink a filled bottle to recover the XP and keep the bottle, or throw it to release XP orbs that anyone can collect.

**[Download](https://github.com/DirtyPeanut/minecraft-xpbottles/releases/latest)** · [Installation](#install) · [Player guide](docs/player-guide.md) · [Server settings](docs/configuration.md) · [Changelog](CHANGELOG.md)

![A Jumbo bottle at an enchanting table showing 1,395 XP stored and 140 XP tax](docs/screenshots/fill.png)

## Features

| Feature | How it works |
| --- | --- |
| Bottle sizes | Five default recipes store fixed amounts of XP, from 55 to 1,395 points. |
| Filling | Select an empty bottle to see the cost. Fill one bottle or as many as a stack allows. |
| Drinking | Stored XP goes directly to the player. The empty bottle can be refilled. |
| Throwing | The bottle breaks and releases orbs. Other players can collect them and Mending can use them. |
| Server settings | Change the fill tax or define bottles with custom names, colors, recipes and capacities. |

## Compatibility

| Component | Requirement | Tested versions |
| --- | --- | --- |
| Paper | Required | 26.3 build 278 and 26.4.1 beta build 91 |
| Java | Required | 25 |
| Minecraft client | Vanilla | No client mod or resource pack required |

On Paper 26.4.1, startup and simulated bottle interactions passed. Multiplayer on that version and Folia remain untested.

## Install

1. Stop Paper. Download the [latest release](https://github.com/DirtyPeanut/minecraft-xpbottles/releases/latest) and put the plugin JAR in `plugins/`. Replace the previous JAR if updating.
2. Start Paper. With the default settings the console reports `Ready with 5 recipes, XP fill tax 10%`.
3. In Survival, craft a glass bottle with lapis lazuli. Select the Small bottle and check the cost. With enough XP, right-click an enchanting table to fill it.

## Documentation

### For players

<a id="craft-a-bottle"></a>
<a id="fill-and-use-bottles"></a>

- [Bottle sizes, recipes and XP costs](docs/player-guide.md#craft-a-bottle)
- [Filling, drinking and throwing bottles](docs/player-guide.md#fill-and-use-bottles)

### For server owners

<a id="configure-your-server"></a>
<a id="custom-bottles"></a>
<a id="troubleshooting"></a>

- [Server configuration](docs/configuration.md) and [fill tax](docs/configuration.md#fill-tax)
- [Custom bottle recipes and capacities](docs/configuration.md#custom-bottles)
- [Troubleshooting and redemption mode](docs/configuration.md#troubleshooting)

## Known limitations

Bottle use is disabled in Creative mode. When drinking from a stack, leave room for the empty bottle. Drinking bypasses Mending. Throw the bottle if you want XP orbs for repairs.

Custom crafting systems that register recipes after startup can introduce conflicts. Check the [server guide](docs/configuration.md) before changing tier IDs or removing recipes.

<a id="build-and-test"></a>

## Development

See [Contributing](CONTRIBUTING.md) for the build environment, tests and pull request workflow.

## Support and contributing

[Report a bug or request a feature](https://github.com/DirtyPeanut/minecraft-xpbottles/issues/new/choose). Include the plugin version and Paper build with bug reports. Follow the [private reporting instructions](SECURITY.md) for security issues.

## Credits and license

The plugin code uses the [MIT license](LICENSE). Minecraft assets in the screenshots belong to their respective owners.

This is an unofficial Minecraft plugin. It is not approved by or associated with Mojang or Microsoft.

## AI disclosure

Dirty Peanut XP Bottles was developed with AI assistance. The icon is original pixel art. Screenshots show vanilla Minecraft textures in a test world.
