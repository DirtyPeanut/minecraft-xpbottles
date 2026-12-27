package dirtypeanut.xp;

import java.util.*;
import org.bukkit.*;
import org.bukkit.inventory.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.block.Crafter;

final class Crafting implements Listener {
    static boolean protectedInput(ItemStack[] items) {
        for (ItemStack item : items) {
            if (Bottles.marked(item)) return true;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void preview(PrepareItemCraftEvent e) {
        if (protectedInput(e.getInventory().getMatrix())) e.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void craft(CraftItemEvent e) {
        if (protectedInput(e.getInventory().getMatrix())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void automated(CrafterCraftEvent e) {
        if (e.getBlock().getState() instanceof Crafter c &&
            protectedInput(c.getInventory().getContents())) e.setCancelled(true);
    }

    // A shapeless recipe can also occupy the precise pattern of a shaped one.
    // Match each ingredient to a distinct accepted slot, including choice groups.
    static boolean overlaps(List<ItemStack> items, Recipe other) {
        List<RecipeChoice> slots;
        if (other instanceof ShapelessRecipe r) slots = r.getChoiceList();
        else if (other instanceof ShapedRecipe r) {
            slots = new ArrayList<>();
            var choices = r.getChoiceMap();
            for (String row : r.getShape()) for (char ch : row.toCharArray())
                if (choices.get(ch) != null) slots.add(choices.get(ch));
        } else return false;
        if (items.size() != slots.size()) return false;
        int[] owners = new int[slots.size()];
        Arrays.fill(owners, -1);
        for (int i=0; i<items.size(); i++)
            if (!assign(i,items,slots,owners,new boolean[slots.size()])) return false;
        return true;
    }

    private static boolean assign(int i, List<ItemStack> items, List<RecipeChoice> slots,
                                  int[] owners, boolean[] seen) {
        for (int j=0; j<slots.size(); j++) {
            if (seen[j] || !slots.get(j).test(items.get(i))) continue;
            seen[j] = true;
            if (owners[j] < 0 || assign(owners[j],items,slots,owners,seen)) {
                owners[j] = i;
                return true;
            }
        }
        return false;
    }

    static void check(Map<String,Tier> tiers) {
        Map<String,List<ItemStack>> inputs = new LinkedHashMap<>();
        tiers.forEach((id,t) -> inputs.put(id,t.ingredients().stream().map(ItemStack::of).toList()));
        var recipes = Bukkit.recipeIterator();
        while (recipes.hasNext()) {
            Recipe other = recipes.next();
            for (var entry : inputs.entrySet()) {
                if (overlaps(entry.getValue(), other))
                    throw new IllegalArgumentException("bottles." + entry.getKey() +
                        ".recipe overlaps " + (other instanceof Keyed k ? k.getKey() : other.getClass().getSimpleName()));
            }
        }
    }
}
