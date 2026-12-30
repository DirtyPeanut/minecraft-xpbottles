# Server settings

[Installation](../README.md#install) · [Player guide](player-guide.md) · [Server settings](configuration.md) · [Changelog](../CHANGELOG.md)

## Configure your server

Edit `plugins/DirtyPeanutXPBottles/config.yml` and restart Paper to apply changes. See the [default configuration](../config.yml) for all five recipes.

## Fill tax

```yaml
fill-tax-percent: 10
```

Set the tax to any percentage from 0 to 100, including decimals. Set it to `0` to charge only the XP stored in the bottle. The plugin rounds the tax to the nearest whole XP per bottle, rounding halves up. Filling a stack costs the same per bottle as filling one at a time.

For example, a Small bottle stores 55 XP. At 10%, the tax rounds from 5.5 to 6 XP, so filling it costs 61 XP.

## Custom bottles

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

## Troubleshooting

If the console reports `Redemption only`, players can still use filled bottles. Crafting and filling are paused. Check the console for the invalid setting or recipe conflict, correct it in `config.yml`, then restart Paper.

For bug reports, include your Paper build, plugin version, affected bottle and steps to reproduce the issue. Remove player data and credentials from any logs you share.
