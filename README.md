<img align="right" src="docs/icon.png" width="120" height="120" alt="Peanut-shaped bottle filled with glowing green XP">

# Dirty Peanut XP Bottles

Save XP for your next enchantment or share it with a friend. Craft a bottle, fill it at an enchanting table, then **drink it to reuse the bottle** or **throw it to release XP orbs**.

A server-side plugin for Paper 26.3 and Java 25. Players can join with a vanilla client. No resource pack is required.

**[Download the 0.9.2 beta](https://github.com/DirtyPeanut/minecraft-xpbottles/releases/tag/v0.9.2)** · [Installation](#install) · [Configuration](#configure-your-server)

![A Jumbo bottle at an enchanting table showing 1,395 XP stored and 140 XP tax](https://cdn.jsdelivr.net/gh/DirtyPeanut/minecraft-xpbottles@v0.9.2/docs/screenshots/fill.png)

## Craft a bottle

Every default recipe starts with **one glass bottle and one lapis lazuli**. Add the ingredient below for the size you want. The ingredients can go anywhere in the crafting grid.

| Bottle | Extra ingredient | Levels from zero | XP stored | XP to fill with 10% tax |
| :--- | :--- | ---: | ---: | ---: |
| Small | None | 5 | 55 | 61 |
| Medium | Copper ingot | 10 | 160 | 176 |
| Large | Iron ingot | 15 | 315 | 347 |
| Grand | Gold ingot | 20 | 550 | 605 |
| Jumbo | Ender pearl | 30 | 1,395 | 1,535 |

Each bottle stores a fixed number of XP points. A Jumbo holds enough XP to take you from level 0 to 30. If you already have levels, drinking it still adds exactly 1,395 XP.

| Crafting a Jumbo | All five tiers |
| --- | --- |
| ![Lapis lazuli, a glass bottle and an ender pearl in a crafting grid](https://cdn.jsdelivr.net/gh/DirtyPeanut/minecraft-xpbottles@v0.9.2/docs/screenshots/craft.png) | ![Five empty bottles on the top row and their filled versions below](https://cdn.jsdelivr.net/gh/DirtyPeanut/minecraft-xpbottles@v0.9.2/docs/screenshots/shelf.png) |

## Fill and use bottles

Select an empty bottle in your hotbar to see its capacity and fill cost. Filled bottles have an enchanted glint.

| Action | Control | Result |
| :--- | :--- | :--- |
| Fill one | Right-click an enchanting table with an empty bottle | Spend XP to fill one bottle. |
| Fill a stack | Sneak and right-click an enchanting table with empty bottles | Fill as many as your XP and inventory space allow. |
| Drink | Hold right-click with a filled bottle | Receive the stored XP directly and keep the empty bottle. Mending doesn't use this XP. |
| Throw | Sneak and right-click with a filled bottle | The bottle breaks. Anyone can collect the XP orbs, and Mending can use them. |

When drinking from a stack, leave room for the empty bottle. After filling or throwing, release the button and wait six ticks before throwing again. Bottle use is disabled in Creative mode.

| Before filling | After filling |
| --- | --- |
| ![A selected Jumbo costs 1,535 XP including tax](https://cdn.jsdelivr.net/gh/DirtyPeanut/minecraft-xpbottles@v0.9.2/docs/screenshots/price.png) | ![Filled Jumbo tooltip with stored XP, drinking and throwing instructions](https://cdn.jsdelivr.net/gh/DirtyPeanut/minecraft-xpbottles@v0.9.2/docs/screenshots/tooltip.png) |

These examples use vanilla Minecraft textures in a test world. The chest is arranged to compare tiers.

## Install

1. Stop your Paper server.
2. Download [`DirtyPeanutXPBottles-0.9.2.jar`](https://github.com/DirtyPeanut/minecraft-xpbottles/releases/download/v0.9.2/DirtyPeanutXPBottles-0.9.2.jar) and put it in the `plugins` folder. You can [build the JAR from source](#build-and-test).
3. Start the server. With the default settings, the console reports `Ready with 5 recipes, XP fill tax 10%`.

Tested with Paper 26.3 build 278 and Java 25. On Paper 26.4.1 beta build 91, startup and simulated bottle interactions passed. Multiplayer on 26.4.1 and Folia remain untested.

## Configure your server

Edit `plugins/DirtyPeanutXPBottles/config.yml` and restart Paper to apply changes. See the [default configuration](config.yml) for all five recipes.

### Fill tax

```yaml
fill-tax-percent: 10
```

Set the tax to any percentage from 0 to 100, including decimals. Set it to `0` to charge only the XP stored in the bottle. The plugin rounds the tax to the nearest whole XP per bottle, rounding halves up. Filling a stack costs the same per bottle as filling one at a time.

For example, a Small bottle stores 55 XP. At 10%, the tax rounds from 5.5 to 6 XP, so filling it costs 61 XP.

### Custom bottles

Add this entry under `bottles` alongside the existing tiers to create an Aurora Flask.

```yaml
  aurora:
    name: "Aurora Flask"
    color: "#1ACDEF"
    liquid-color: "#925CFF"
    level: 42
    recipe: [GLASS_BOTTLE, GLOWSTONE_DUST]
```

| Setting | How it works |
| :--- | :--- |
| Tier ID (`aurora`) | Use a unique combination of lowercase letters, digits, underscores and hyphens. Keep this ID when renaming a bottle. |
| `name` | The full item name in plain text. |
| `color` | The color of the name and XP text. Use a Minecraft color such as `gold` or a quoted hex value such as `"#FFB515"`. |
| `liquid-color` | The liquid tint. Accepts the same formats as `color`. Omit it to match the text color. |
| `level` | An integer from 1 to 1,948. Capacity equals the XP needed to reach that level from zero. |
| `recipe` | The complete list of 1 to 9 Bukkit item names. Repeat a material to require it in multiple slots. Ingredient order doesn't matter. |

Each recipe must be unique. The plugin checks for conflicts with registered shaped and shapeless recipes at startup. Custom crafting systems that add recipes later may need separate testing.

Removing a tier disables crafting and refilling for that ID. Filled bottles keep their stored XP, even if you change or remove the tier. Players can still drink or throw them. To disable all crafting and filling, use `bottles: {}`. Omitting the section loads the default tiers.

### Troubleshooting

If the console reports `Redemption only`, players can still use filled bottles. Crafting and filling are paused. Check the console for the invalid setting or recipe conflict, correct it in `config.yml`, then restart Paper.

For bug reports, include your Paper build, plugin version, affected bottle and steps to reproduce the issue. Remove player data and credentials from any logs you share.

## Build and test

Use Windows with PowerShell 7.4 or later and set `JAVA_HOME` to a JDK 25 installation. Download [Paper 26.3 build 278](https://fill-data.papermc.io/v1/objects/4f241ca112ac83c862ef6ccb06fa9b6f89a2e65a3ca20d0d3e0ab90815683a80/paper-26.3-278.jar). From the repository root, run the following command with the path to your Paper JAR.

```powershell
./build.ps1 -Paper "C:/path/to/paper-26.3-278.jar"
```

You can also set `PAPER_JAR` or put `paper-26.3-278.jar` in the repository root and run `./build.ps1`. The script checks the Paper SHA-256 before executing it.

The first build downloads dependencies from Maven Central and uses Paperclip to prepare the Minecraft server files. It runs XP arithmetic tests and simulated Paper interactions without starting a game server. The resulting `DirtyPeanutXPBottles-0.9.2.jar` is in the repository root.

## Community

[Contributing](CONTRIBUTING.md) · [Security reports](SECURITY.md) · [Changelog](CHANGELOG.md)

## License

The plugin code is released under the [MIT License](LICENSE). Minecraft assets shown in the screenshots belong to their respective owners.

This is an unofficial Minecraft plugin. It is not approved by or associated with Mojang or Microsoft.
