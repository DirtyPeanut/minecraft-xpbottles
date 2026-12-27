package dirtypeanut.xp;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

record Tier(String id, String name, TextColor color, int liquidRgb, int level, List<Material> ingredients) {
    static boolean upgrade(ConfigurationSection config, ConfigurationSection defaults) {
        boolean changed = false;
        boolean taxOnly = !config.contains("bottles");
        for (String id : defaults.getConfigurationSection("bottles").getKeys(false)) {
            String path = "bottles." + id;
            if (!taxOnly && (!config.isConfigurationSection(path) ||
                    config.contains(path + ".name") || config.contains(path + ".color"))) continue;
            for (String field : defaults.getConfigurationSection(path).getKeys(false)) {
                if (!taxOnly && (field.equals("level") || field.equals("recipe"))) continue;
                String key = path + "." + field;
                if (!config.contains(key)) {
                    config.set(key, defaults.get(key));
                    changed = true;
                }
            }
        }
        return changed;
    }

    static boolean validId(String id) { return id.matches("[a-z0-9_-]+"); }

    private static TextColor parseColor(Object raw, String path) {
        if (raw instanceof String value) {
            if (value.matches("#[0-9a-fA-F]{6}")) return TextColor.fromHexString(value);
            TextColor named = NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT));
            if (named != null) return named;
        }
        throw new IllegalArgumentException(path + " must be a Minecraft color or quoted #RRGGBB");
    }

    static int points(int level) {
        return Math.toIntExact(Experience.threshold(level));
    }

    int xp() { return points(level); }

    static Map<String, Tier> load(ConfigurationSection config) {
        var tiers = new LinkedHashMap<String, Tier>();
        Map<List<Material>, String> used = new HashMap<>();
        var section = config.getConfigurationSection("bottles");
        if (section == null) throw new IllegalArgumentException("bottles must be a YAML mapping");
        for (String id : section.getKeys(false)) {
            if (!validId(id)) throw new IllegalArgumentException("Invalid bottle ID " + id + " (use a-z, 0-9, _ or -)");
            String path = "bottles." + id;
            if (!(config.get(path + ".name") instanceof String label) || label.isBlank())
                throw new IllegalArgumentException(path + ".name must be nonempty text");
            TextColor color = parseColor(config.get(path + ".color"), path + ".color");
            int liquid = config.contains(path + ".liquid-color")
                ? parseColor(config.get(path + ".liquid-color"), path + ".liquid-color").value()
                : color.value();
            Object raw = config.get(path + ".level");
            // Keep the taxed cost of a 64-stack within a signed int.
            if (!(raw instanceof Integer level) || level < 1 || level > 1948)
                throw new IllegalArgumentException(path + ".level must be an integer from 1 to 1948");
            if (!(config.get(path + ".recipe") instanceof List<?> names)
                    || names.isEmpty() || names.size() > 9)
                throw new IllegalArgumentException(path + ".recipe needs 1 to 9 ingredients");
            List<Material> items = new ArrayList<>();
            for (Object name : names) {
                Material material = name instanceof String text ? Material.matchMaterial(text) : null;
                if (material == null || material.isAir() || !material.isItem())
                    throw new IllegalArgumentException(path + ".recipe has invalid item " + name);
                items.add(material);
            }
            String previous = used.put(items.stream().sorted().toList(), path);
            if (previous != null)
                throw new IllegalArgumentException(path + ".recipe duplicates " + previous + ".recipe");
            tiers.put(id, new Tier(id, label, color, liquid, level, List.copyOf(items)));
        }
        return Collections.unmodifiableMap(tiers);
    }
}
