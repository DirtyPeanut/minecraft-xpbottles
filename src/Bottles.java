package dirtypeanut.xp;

import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import io.papermc.paper.datacomponent.item.PotionContents;
import java.math.BigDecimal;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.plugin.java.JavaPlugin;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;
import static org.bukkit.persistence.PersistentDataType.STRING;
import static org.bukkit.persistence.PersistentDataType.INTEGER;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;

public final class Bottles extends JavaPlugin implements Listener {
    // A naturally stackable carrier avoids potion stack overrides and brewing.
    static final Material CARRIER = Material.BRICK;
    static final NamespacedKey FORMAT = new NamespacedKey("dirtypeanutxpbottles", "format");
    static final String VERSION = "1";
    static final NamespacedKey tag = new NamespacedKey("dirtypeanutxpbottles", "bottle");
    private final Set<NamespacedKey> recipes = new LinkedHashSet<>();
    static final NamespacedKey STORED = new NamespacedKey("dirtypeanutxpbottles", "stored_xp");
    private Map<String, Tier> tiers = Map.of();
    private boolean recovery;
    private FillTax tax;
    private final Map<UUID, Integer> lastUse = new HashMap<>();

    @EventHandler public void quit(PlayerQuitEvent e) { lastUse.remove(e.getPlayer().getUniqueId()); }

    @Override public void onEnable() {
        // Redemption must remain available even if a recipe or config is broken.
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new Crafting(), this);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void start(org.bukkit.event.server.ServerLoadEvent event) {
        if (!recipes.isEmpty()) return;
        try {
            saveDefaultConfig();
            File file = new File(getDataFolder(), "config.yml");
            var config = new YamlConfiguration();
            config.load(file);
            var defaults = new YamlConfiguration();
            try (var reader = new java.io.InputStreamReader(getResource("config.yml"), java.nio.charset.StandardCharsets.UTF_8)) {
                defaults.load(reader);
            }
            boolean upgrade = Tier.upgrade(config, defaults);
            var planned = Tier.load(config);
            var rate = new FillTax(new BigDecimal(config.getString("fill-tax-percent", "10")));
            Crafting.check(planned);
            for (Tier tier : planned.values()) {
                NamespacedKey key = new NamespacedKey(this, tier.id());
                if (!Bukkit.addRecipe(recipe(key, tag, tier)))
                    throw new IllegalStateException("Duplicate recipe " + key);
                recipes.add(key);
            }
            String checked = config.saveToString();
            if (upgrade) saveAtomic(file.toPath(), checked);
            saveAtomic(getDataFolder().toPath().resolve("last-good.yml"), checked);
            tax = rate;
            tiers = planned;
            recovery = false;
            Bukkit.getOnlinePlayers().forEach(p -> p.discoverRecipes(recipes));
            getLogger().info("Ready with " + recipes.size() + " recipes, XP fill tax " + tax.percent() + "%");
        } catch (Exception ex) {
            recovery = true;
            tiers = Map.of();
            removeRecipes();
            getLogger().log(java.util.logging.Level.SEVERE,
                "Redemption only. Fix config.yml or restore last-good.yml, then restart.", ex);
        }
    }

    private static void saveAtomic(Path path, String content) throws IOException {
        Path tmp = Files.createTempFile(path.getParent(), "bottles-", ".tmp");
        try {
            Files.writeString(tmp, content);
            Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    static ShapelessRecipe recipe(NamespacedKey key, NamespacedKey tag, Tier tier) {
        var recipe = new ShapelessRecipe(key, bottle(tag, tier, false));
        for (Material m : tier.ingredients()) recipe.addIngredient(m);
        return recipe;
    }

    @Override public void onDisable() { removeRecipes(); }

    private void removeRecipes() {
        recipes.forEach(Bukkit::removeRecipe);
        recipes.clear();
    }

    @EventHandler public void join(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipes(recipes);
    }

    private static Component line(String value, TextColor color) {
        return text(value, color).decoration(TextDecoration.ITALIC, false);
    }

    private static String number(int xp) { return String.format(Locale.US, "%,d", xp); }

    static ItemStack bottle(NamespacedKey tag, Tier tier, boolean full) {
        ItemStack item = ItemStack.of(CARRIER);
        var meta = item.getItemMeta();
        meta.itemName(line(tier.name(), tier.color()));
        meta.setItemModel(NamespacedKey.minecraft("potion"));
        meta.setEnchantmentGlintOverride(full);


        meta.getPersistentDataContainer().set(FORMAT, STRING, VERSION);
        meta.getPersistentDataContainer().set(tag, STRING, tier.id() + (full ? ":full" : ":empty"));
        List<Component> lore = new ArrayList<>();
        lore.add(line(full ? "Filled" : "Empty", full ? GREEN : GRAY));
        if (full) {
            // Text also survives JSON stores that narrow small NBT integers to bytes.
            meta.getPersistentDataContainer().set(STORED, STRING, Integer.toString(tier.xp()));
            lore.add(line("Contains " + number(tier.xp()) + " XP", tier.color()));
            lore.add(line("Level " + tier.level() + " from zero", GRAY));
        }
        lore.add(Component.empty());
        if (full) {
            lore.add(line("Right-click to drink and keep the bottle.", WHITE));
            lore.add(line("Sneak + right-click to throw.", WHITE));
            lore.add(line("Throwing destroys the bottle!", RED));
            meta.setUseRemainder(bottle(tag, tier, false));
        } else {
            lore.add(line("Select in hotbar to see capacity and cost.", YELLOW));
            lore.add(line("Right-click an enchanting table to fill.", WHITE));
            lore.add(line("Sneak + right-click to fill multiple.", WHITE));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
            .addHiddenComponents(DataComponentTypes.POTION_CONTENTS));
        item.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents()
            .customColor(Color.fromRGB(tier.liquidRgb())));
        if (full) item.setData(DataComponentTypes.CONSUMABLE,
            ItemStack.of(Material.POTION).getData(DataComponentTypes.CONSUMABLE));
        return item;
    }

    static boolean marked(ItemStack item) {
        if (item == null || item.getType() != CARRIER) return false;
        var data = item.getPersistentDataContainer();
        return data.has(tag) || data.has(FORMAT) || data.has(STORED);
    }

    // Decode independently of active recipes so retired bottles remain redeemable.
    static String identify(NamespacedKey tag, ItemStack item, boolean full) {
        if (!marked(item)) return null;
        var data = item.getPersistentDataContainer();
        if (!data.has(tag, STRING) || !data.has(FORMAT, STRING) ||
                !VERSION.equals(data.get(FORMAT, STRING)) || (!full && data.has(STORED))) return null;
        String value = item.getPersistentDataContainer().get(tag, STRING);
        String suffix = full ? ":full" : ":empty";
        if (value == null || !value.endsWith(suffix)) return null;
        String id = value.substring(0, value.length() - suffix.length());
        return Tier.validId(id) ? id : null;
    }

    private Tier active(Player p, String id) {
        Tier tier = tiers.get(id);
        if (tier == null) p.sendActionBar(text(recovery ? "Filling temporarily unavailable. Stored XP is still redeemable." : "This bottle has been retired and cannot be refilled.", RED));
        return tier;
    }

    @EventHandler(ignoreCancelled = true)
    public void select(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        String s = identify(tag, p.getInventory().getItem(e.getNewSlot()), false);
        if (s != null) {
            Tier tier = active(p, s);
            if (tier == null) return;
            int cost = tax.cost(tier);
            p.sendActionBar(text(tier.name() + " costs " + number(cost) + " XP (" +
                number(tier.xp()) + " stored + " + number(cost - tier.xp()) + " tax)", YELLOW));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void interact(PlayerInteractEvent e) {
        if (!e.getAction().isRightClick() || e.getHand() == null ||
            e.useItemInHand() == Event.Result.DENY) return;
        Player p = e.getPlayer();
        ItemStack held = p.getInventory().getItem(e.getHand());
        if (held == null || !held.equals(e.getItem())) return;
        String empty = identify(tag, held, false);
        if (empty != null && e.getClickedBlock() != null &&
            e.getClickedBlock().getType() == Material.ENCHANTING_TABLE) {
            if (e.useInteractedBlock() == Event.Result.DENY) return;
            e.setCancelled(true);
            if (p.getGameMode() == GameMode.CREATIVE) {
                p.sendActionBar(text("Switch out of Creative to use XP bottles.", RED));
                return;
            }
            Tier tier = active(p, empty);
            if (tier == null) return;
            Integer tick = lastUse.put(p.getUniqueId(), Bukkit.getCurrentTick());
            if (tick != null && tick == Bukkit.getCurrentTick()) return;
            fill(p, e.getHand(), held, tier, tag, tax);
            return;
        }
        String full = identify(tag, held, true);
        if (full == null) {
            if (empty == null && marked(held)) {
                e.setCancelled(true);
                p.sendActionBar(text("Invalid XP bottle. Contact a server admin.", RED));
            }
            return;
        }
        if (p.getGameMode() == GameMode.CREATIVE) {
            e.setCancelled(true);
            p.sendActionBar(text("Switch out of Creative to use XP bottles.", RED));
            return;
        }
        if (!p.isSneaking()) return;
        e.setCancelled(true);
        // A held bulk-fill click can repeat after the stack changes to filled.
        // Require a short release before interpreting it as a destructive throw.
        Integer previous = lastUse.put(p.getUniqueId(), Bukkit.getCurrentTick());
        if (previous != null && Bukkit.getCurrentTick() - previous < 6) return;
        toss(p, e.getHand(), held, full, tag);
    }

    static void toss(Player p, EquipmentSlot hand, ItemStack held, String full, NamespacedKey tag) {
        ItemStack snapshot = held.clone();
        int xp = stored(snapshot, full);
        if (xp <= 0) {
            p.sendActionBar(text("Invalid XP bottle. Contact a server admin.", RED));
            return;
        }
        if (!snapshot.equals(p.getInventory().getItem(hand))) return;
        ThrownExpBottle shot = p.launchProjectile(ThrownExpBottle.class, null,
            entity -> {
                var data = entity.getPersistentDataContainer();
                data.set(FORMAT, STRING, VERSION);
                data.set(tag, STRING, full);
                data.set(STORED, INTEGER, xp);
            });
        if (shot == null || !shot.isValid()) return;
        if (!snapshot.equals(p.getInventory().getItem(hand))) {
            shot.remove();
            return;
        }
        p.getInventory().setItem(hand, snapshot.getAmount() == 1 ? null : snapshot.asQuantity(snapshot.getAmount()-1));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_BOTTLE_THROW, 0.5f, 1f);
    }

    static void fill(Player p, EquipmentSlot hand, ItemStack held, Tier tier, NamespacedKey tag, FillTax tax) {
        int balance = Experience.balance(p);
        if (balance < 0) { p.sendActionBar(text("XP balance out of range.", RED)); return; }
        int cost = tax.cost(tier);
        if (balance < cost) {
            p.sendActionBar(text("You need " + number(cost - balance) + " more XP.", RED));
            return;
        }
        PlayerInventory inv = p.getInventory();
        ItemStack output = bottle(tag, tier, true);
        int space = 0;
        for (ItemStack stack : inv.getStorageContents()) {
            if (stack == null || stack.isEmpty()) space += 64;
            else if (output.isSimilar(stack)) space += Math.max(0, 64 - stack.getAmount());
        }
        int n = tax.count(tier, balance, held.getAmount(), p.isSneaking(), space);
        if (n == held.getAmount()) {
            inv.setItem(hand, output.asQuantity(n));
        } else if (n > 0) {
            // Only debit actual insertions, even if another plugin restricts stack sizes.
            for (ItemStack rest : inv.addItem(output.asQuantity(n)).values()) n -= rest.getAmount();
            inv.setItem(hand, held.asQuantity(held.getAmount() - n));
        }
        if (n == 0) {
            p.sendActionBar(text("Make room for a filled bottle.", RED));
            return;
        }
        Experience.set(p, balance - n * cost);
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1);
        p.sendActionBar(text("Stored " + number(n * tier.xp()) + " XP in " + n + " " +
            "x " + tier.name() + " | Tax " + number(n * (cost - tier.xp())) + " XP", GREEN));
    }

    @EventHandler(ignoreCancelled = true)
    public void preventBrewing(BrewEvent e) {
        for (int slot = 0; slot < 3; slot++) {
            ItemStack item = e.getContents().getItem(slot);
            if (item != null && item.getPersistentDataContainer().has(tag, STRING)) {
                e.setCancelled(true);
                return;
            }
        }
    }

    // Keep native hold-to-drink timing but own the exchange. Never leave a
    // second vanilla consumption or a foreign replacement pending after payment.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void drink(PlayerItemConsumeEvent e) {
        redeem(e, tag);
    }

    static int stored(ItemStack item, String size) {
        if (size == null || !size.equals(identify(tag, item, true))) return 0;
        var data = item.getPersistentDataContainer();
        if (!data.has(STORED, STRING)) return 0;
        try {
            int xp = Integer.parseInt(data.get(STORED, STRING));
            return xp > 0 && xp <= Tier.points(1948) ? xp : 0;
        } catch (NumberFormatException invalid) { return 0; }
    }

    static void redeem(PlayerItemConsumeEvent e, NamespacedKey tag) {
        if (e.isCancelled()) return;
        Player p = e.getPlayer();
        PlayerInventory inv = p.getInventory();
        ItemStack held = inv.getItem(e.getHand());
        String id = identify(tag, held, true);
        if (!marked(held) && !marked(e.getItem())) return;
        e.setCancelled(true);
        if (p.getGameMode() == GameMode.CREATIVE || id == null || !held.isSimilar(e.getItem())) return;
        if (e.getReplacement() != null) {
            p.sendActionBar(text("Another plugin changed this drink. No XP transferred.", RED));
            return;
        }
        int xp = stored(held, id);
        int balance = Experience.balance(p);
        ItemStack empty = held.getItemMeta().getUseRemainder();
        if (xp <= 0 || empty == null || empty.getAmount() != 1 || !id.equals(identify(tag, empty, false))) {
            p.sendActionBar(text("Invalid XP bottle. Contact a server admin.", RED));
            return;
        }
        if (balance < 0 || balance > Integer.MAX_VALUE - xp) {
            p.sendActionBar(text("Too much XP to drink this bottle.", RED));
            return;
        }
        if (held.getAmount() == 1) {
            inv.setItem(e.getHand(), empty);
        } else {
            ItemStack remaining = held.asQuantity(held.getAmount()-1);
            if (!inv.addItem(empty).isEmpty()) {
                p.sendActionBar(text("Make room for an empty bottle.", RED));
                return;
            }
            inv.setItem(e.getHand(), remaining);
        }
        Experience.set(p, balance + xp);
        p.sendActionBar(text("Recovered " + number(xp) + " XP.", GREEN));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void splash(ExpBottleEvent e) {
        release(e, tag);
    }

    static void release(ExpBottleEvent e, NamespacedKey tag) {
        var data = e.getEntity().getPersistentDataContainer();
        if (!data.has(tag) && !data.has(FORMAT) && !data.has(STORED)) return;
        e.setExperience(0);
        if (!data.has(tag, STRING) || !Tier.validId(data.get(tag, STRING)) ||
                !data.has(FORMAT, STRING) || !VERSION.equals(data.get(FORMAT, STRING)) ||
                !data.has(STORED, INTEGER)) return;
        int xp = data.get(STORED, INTEGER);
        if (xp > 0 && xp <= Tier.points(1948)) e.setExperience(xp);
    }
}
