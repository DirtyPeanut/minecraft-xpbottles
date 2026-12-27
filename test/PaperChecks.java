package dirtypeanut.xp;
import org.bukkit.*;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.craftbukkit.persistence.*;
import org.bukkit.inventory.*;
import org.bukkit.craftbukkit.inventory.*;
import org.bukkit.craftbukkit.*;
import java.lang.reflect.Proxy;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.minecraft.server.Bootstrap;
import net.minecraft.SharedConstants;
public class PaperChecks {
 static void tooltip(ItemStack stack, boolean filled) {
    var nativeItem=CraftItemStack.asNMSCopy(stack);
    assert nativeItem.hasFoil()==filled;
    var lines=nativeItem.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.EMPTY,null,
        net.minecraft.world.item.TooltipFlag.NORMAL);
    var text=lines.stream().map(line -> line.getString()).toList();
    if (text.size() < 2) throw new AssertionError(text);
    assert text.get(1).equals(filled?"Filled":"Empty") : text;
    assert stack.getMaxStackSize()==64;
    assert stack.getItemMeta().getItemModel().equals(NamespacedKey.minecraft("potion"));
 }
 public static void main(String[] args) throws Exception {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
    CraftRegistry.setMinecraftRegistry(net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY));
    Bukkit.setServer((Server)Proxy.newProxyInstance(Server.class.getClassLoader(),new Class[]{Server.class},
       (o,m,a) -> switch(m.getName()) {
           case "getItemFactory" -> CraftItemFactory.instance();
           case "getLogger" -> java.util.logging.Logger.getGlobal();
           case "getName","getVersion","getBukkitVersion","getMinecraftVersion" -> "26.3";
           case "getUnsafe" -> org.bukkit.craftbukkit.util.CraftMagicNumbers.INSTANCE;
           default -> throw new UnsupportedOperationException(m.getName());
       }));
    var lookup = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
    for(var group : net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup))
        group.forEach((holder,data) -> holder.bindComponents(data));
    var tag = Bottles.tag;
    assert tag.equals(new NamespacedKey("dirtypeanutxpbottles","bottle"));
    var tax = new FillTax(java.math.BigDecimal.TEN);
    var codec = net.minecraft.world.item.ItemStack.CODEC;
    var ops = lookup.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
    var config = new org.bukkit.configuration.file.YamlConfiguration();
    config.load(new java.io.InputStreamReader(Bottles.class.getResourceAsStream("/config.yml")));
    var defaults = Tier.load(config);
    var old = new org.bukkit.configuration.file.YamlConfiguration();
    old.set("fill-tax-percent", 3.5);
    assert Tier.upgrade(old,config);
    var upgraded = new org.bukkit.configuration.file.YamlConfiguration();
    upgraded.loadFromString(old.saveToString());
    assert Tier.load(upgraded).equals(defaults);
    assert upgraded.getDouble("fill-tax-percent")==3.5;
    for (Object invalid : java.util.List.of(0,-1,1949,5.5,"five")) {
        config.set("bottles.jumbo.level", invalid);
        try {Tier.load(config);throw new AssertionError(invalid);}
        catch(IllegalArgumentException expected) { assert expected.getMessage().contains("jumbo.level"); }
    }
    assert defaults.size()==5;
    upgraded.set("bottles.small",null);
    upgraded.set("bottles.grand.name",null);
    upgraded.set("bottles.grand.color",null);
    upgraded.set("bottles.grand.liquid-color",null);
    upgraded.set("bottles.grand.level",21);
    assert Tier.upgrade(upgraded,config);
    assert Tier.load(upgraded).get("grand").level()==21;
    assert !Tier.load(upgraded).containsKey("small");
    assert !Tier.upgrade(upgraded,config);
    config.set("bottles.jumbo.level",30);
    var added = new org.bukkit.configuration.file.YamlConfiguration();
    added.loadFromString(config.saveToString());
    added.set("bottles.aurora.name","Aurora Flask");
    added.set("bottles.aurora.color","#1ACDEF");
    added.set("bottles.aurora.level",42);
    added.set("bottles.aurora.recipe",java.util.List.of("glass_bottle","glowstone_dust"));
    var six = Tier.load(added);
    assert six.size()==6 && six.get("aurora").liquidRgb()==0x1ACDEF;
    added.set("bottles.aurora.liquid-color","red");
    added.set("bottles.aurora.name","Ember Flask");
    for(String key:defaults.keySet()) added.set("bottles."+key,null);
    assert !Tier.upgrade(added,config);
    var one = Tier.load(added);
    assert one.size()==1 && one.get("aurora").liquidRgb()==0xFF5555;
    for(String field:java.util.List.of("color","liquid-color","name")) {
        Object previous=added.get("bottles.aurora."+field);
        added.set("bottles.aurora."+field,field.equals("name")?" ":"#f00");
        try { Tier.load(added); throw new AssertionError(field); }
        catch(IllegalArgumentException expected) { assert expected.getMessage().contains("aurora."+field); }
        added.set("bottles.aurora."+field,previous);
    }
    added.set("bottles.aurora",null);
    assert !Tier.upgrade(added,config);
    assert Tier.load(added).isEmpty();
    config.set("bottles.jumbo.level",50);
    config.set("bottles.jumbo.recipe", java.util.List.of("glass_bottle","diamond","diamond"));
    var custom = Tier.load(config);
    assert custom.get("jumbo").xp()==5345;
    assert tax.cost(custom.get("jumbo"))==5880;
    for (Object invalid : java.util.List.of(java.util.List.of("lapis_lazuli","glass_bottle"),
        java.util.List.of("AIR"),java.util.List.of("fake_item"), java.util.List.of(),
        java.util.Collections.nCopies(10,"DIAMOND"),"DIAMOND")) {
        config.set("bottles.jumbo.recipe",invalid);
        try {Tier.load(config);throw new AssertionError(invalid);}
        catch(IllegalArgumentException expected) { assert expected.getMessage().contains("jumbo.recipe"); }
    }
    for(var tiers : java.util.List.of(defaults,custom,six,one)) for(String s:tiers.keySet()){
        var tier=tiers.get(s);
        var empty=Bottles.bottle(tag,tier,false);
        var full=Bottles.bottle(tag,tier,true);
        assert empty.getMaxStackSize()==64 && full.getMaxStackSize()==64;
        assert !empty.hasData(DataComponentTypes.CONSUMABLE);
        assert full.hasData(DataComponentTypes.CONSUMABLE);
        assert full.getItemMeta().getUseRemainder().equals(empty);
        assert s.equals(Bottles.identify(tag,full,true));
        var name = (net.kyori.adventure.text.TextComponent) full.getItemMeta().itemName();
        assert name.content().equals(tier.name()) && name.color().equals(tier.color());
        assert full.getData(DataComponentTypes.POTION_CONTENTS).customColor().asRGB()==tier.liquidRgb();
        assert Bottles.identify(tag,empty,true)==null;
        assert s.equals(Bottles.identify(tag,empty,false));
        var recipe = Bottles.recipe(new NamespacedKey("test",s),tag,tier);
        assert recipe.getResult().equals(empty);
        tooltip(recipe.getResult(),false);
        tooltip(full,true);
        var choices=recipe.getChoiceList();
        assert choices.size()==tier.ingredients().size();
        for(int i=0;i<choices.size();i++) {
            assert choices.get(i) instanceof RecipeChoice.MaterialChoice material
                && material.getChoices().equals(java.util.List.of(tier.ingredients().get(i)));
        }
        if (defaults.containsKey(s)) assert empty.equals(Bottles.bottle(tag,defaults.get(s),false));
        var json = lookup.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var serialized = codec.encodeStart(json,CraftItemStack.asNMSCopy(full)).getOrThrow();
        assert CraftItemStack.asBukkitCopy(codec.parse(json,serialized).getOrThrow()).equals(full);
        var saved = codec.encodeStart(ops,CraftItemStack.asNMSCopy(full.asQuantity(64))).getOrThrow();
        var restored = CraftItemStack.asBukkitCopy(codec.parse(ops,saved).getOrThrow());
        assert restored.equals(full.asQuantity(64));
        assert Bottles.stored(restored,s)==tier.xp();
        assert restored.getItemMeta().getUseRemainder().equals(empty);
        assert Bottles.identify(tag,ItemStack.of(Material.EXPERIENCE_BOTTLE),true)==null;
        assert Bottles.identify(tag,ItemStack.of(Material.POTION),true)==null;
        for (boolean bulk : new boolean[]{false,true}) {
            var hand = new ItemStack[]{empty.asQuantity(4)};
            int[] balance = {tax.cost(tier)*3+1};
            int[] inserted = {0};
            int[] returned = {0};
            int[] lvl = {Experience.level(balance[0])};
            boolean[] space = {true};
            boolean[] cancelled = {false}, switched = {false}, removed = {false};
            PlayerInventory inventory = (PlayerInventory) Proxy.newProxyInstance(Server.class.getClassLoader(),
                new Class[]{PlayerInventory.class}, (o,m,a) -> switch (m.getName()) {
                    case "getItem" -> hand[0];
                    case "getStorageContents" -> new ItemStack[]{hand[0],null};
                    case "addItem" -> {
                        var stack = ((ItemStack[])a[0])[0];
                        if (stack.isSimilar(empty)) {
                            var leftovers = new java.util.HashMap<Integer, ItemStack>();
                            if (space[0]) returned[0]++;
                            else leftovers.put(0,stack);
                            yield leftovers;
                        }
                        assert stack.isSimilar(full);
                        inserted[0]+=stack.getAmount();
                        yield new java.util.HashMap<>();
                    }
                    case "setItem" -> { hand[0]=(ItemStack)a[1]; yield null; }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
            var data = new CraftPersistentDataContainer(new CraftPersistentDataTypeRegistry());
            var projectile = (ThrownExpBottle)Proxy.newProxyInstance(Server.class.getClassLoader(),
                new Class[]{ThrownExpBottle.class}, (o,m,a) -> switch(m.getName()) {
                    case "getPersistentDataContainer" -> data;
                    case "isValid" -> !cancelled[0];
                    case "remove" -> {removed[0]=true;yield null;}
                    default -> throw new UnsupportedOperationException(m.getName());
                });
            var world = (World)Proxy.newProxyInstance(Server.class.getClassLoader(),new Class[]{World.class},
                (o,m,a) -> { if (m.getName().equals("playSound")) return null;
                    throw new UnsupportedOperationException(m.getName()); });
            var playerType = org.bukkit.entity.Player.class;
            var player = (org.bukkit.entity.Player) Proxy.newProxyInstance(Server.class.getClassLoader(),
                new Class[]{playerType}, (o,m,a) -> switch(m.getName()) {
                    case "getWorld" -> world;
                    case "getGameMode" -> GameMode.SURVIVAL;
                    case "launchProjectile" -> {
                        // launchProjectile erases the initializer's entity type in the proxy.
                        @SuppressWarnings("unchecked")
                        var initializer=(java.util.function.Consumer<ThrownExpBottle>)a[2];
                        initializer.accept(projectile);
                        if(switched[0]) hand[0]=empty;
                        yield projectile;
                    }
                    case "getLevel" -> Experience.level(balance[0]);
                    case "getExp" -> {
                        int l = Experience.level(balance[0]);
                        yield (float)(balance[0]-Experience.threshold(l))/(Experience.threshold(l+1)-Experience.threshold(l));
                    }
                    case "setLevel" -> {lvl[0]=(int)a[0];yield null;}
                    case "setExp" -> {
                        long start=Experience.threshold(lvl[0]);
                        balance[0]=Math.toIntExact(start+Math.round((float)a[0]*(Experience.threshold(lvl[0]+1)-start)));
                        yield null;
                    }
                    case "setTotalExperience" -> {assert balance[0]==(int)a[0];yield null;}
                    case "getInventory" -> inventory;
                    case "isSneaking" -> bulk;
                    case "calculateTotalExperiencePoints" -> balance[0];
                    case "setExperienceLevelAndProgress" -> {balance[0]=(int)a[0]; yield null;}
                    case "sendActionBar","getLocation","playSound" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
            Bottles.fill(player,EquipmentSlot.HAND,hand[0],tier,tag,tax);
            assert inserted[0]==(bulk ? 3 : 1);
            assert hand[0].equals(empty.asQuantity(4-inserted[0]));
            assert balance[0]==1+(bulk ? 0 : 2)*tax.cost(tier);
            hand[0]=full.asQuantity(2);
            int before=balance[0];
            for (var key : java.util.List.of(Bottles.STORED,Bottles.FORMAT,tag)) {
                var damaged=full.clone();
                damaged.editMeta(m -> m.getPersistentDataContainer().remove(key));
                hand[0]=damaged.clone();
                var event=new PlayerItemConsumeEvent(player,damaged,EquipmentSlot.HAND);
                Bottles.redeem(event,tag);
                assert event.isCancelled() && balance[0]==before && hand[0].equals(damaged);
                Bottles.toss(player,EquipmentSlot.HAND,damaged,s,tag);
                assert hand[0].equals(damaged) && data.isEmpty();
                assert Crafting.protectedInput(new ItemStack[]{damaged});
            }
            for (String invalid : java.util.List.of("0","-1","bad","2147483647")) {
                var damaged=full.clone();
                damaged.editMeta(m -> m.getPersistentDataContainer().set(Bottles.STORED,
                    org.bukkit.persistence.PersistentDataType.STRING, invalid));
                assert Bottles.stored(damaged,s)==0;
            }
            hand[0]=full.asQuantity(2);
            Bottles.redeem(new PlayerItemConsumeEvent(player,hand[0],EquipmentSlot.HAND),tag);
            assert balance[0]==before+tier.xp();
            assert returned[0]==1 && hand[0].equals(full);
            var conflict = new PlayerItemConsumeEvent(player,full,EquipmentSlot.HAND);
            conflict.setReplacement(full.clone());
            Bottles.redeem(conflict,tag);
            assert conflict.isCancelled() && balance[0]==before+tier.xp() && hand[0].equals(full);
            var aborted = new PlayerItemConsumeEvent(player,full,EquipmentSlot.HAND);
            aborted.setCancelled(true);
            Bottles.redeem(aborted,tag);
            assert balance[0]==before+tier.xp() && hand[0].equals(full);
            hand[0]=full.asQuantity(2);
            space[0]=false;
            Bottles.redeem(new PlayerItemConsumeEvent(player,hand[0],EquipmentSlot.HAND),tag);
            assert returned[0]==1 && hand[0].getAmount()==2 && balance[0]==before+tier.xp();
            space[0]=true;
            balance[0]=Integer.MAX_VALUE;
            Bottles.redeem(new PlayerItemConsumeEvent(player,hand[0],EquipmentSlot.HAND),tag);
            assert balance[0]==Integer.MAX_VALUE && hand[0].getAmount()==2;
            balance[0]=0;
            hand[0]=full.clone();
            Bottles.redeem(new PlayerItemConsumeEvent(player,hand[0],EquipmentSlot.OFF_HAND),tag);
            assert balance[0]==tier.xp() && lvl[0]==tier.level() && hand[0].equals(empty);
            assert Crafting.protectedInput(new ItemStack[]{null,empty,full});
            assert !Crafting.protectedInput(new ItemStack[]{ItemStack.of(Material.POTION)});
            assert Crafting.overlaps(tier.ingredients().stream().map(ItemStack::of).toList(),recipe);
            hand[0]=full.asQuantity(2);
            var impact=new ExpBottleEvent(projectile,null,null,null,7);
            Bottles.release(impact,tag);
            assert impact.getExperience()==7;
            cancelled[0]=true;
            Bottles.toss(player,EquipmentSlot.HAND,hand[0],s,tag);
            assert hand[0].getAmount()==2;
            cancelled[0]=false;
            switched[0]=true;
            Bottles.toss(player,EquipmentSlot.HAND,hand[0],s,tag);
            assert removed[0] && hand[0].equals(empty);
            switched[0]=false;
            hand[0]=full.asQuantity(2);
            Bottles.toss(player,EquipmentSlot.HAND,hand[0],s,tag);
            assert hand[0].equals(full);
            Bottles.release(impact,tag);
            assert impact.getExperience()==tier.xp();
            data.remove(Bottles.STORED);
            Bottles.release(impact,tag);
            assert impact.getExperience()==0;
            Bottles.toss(player,EquipmentSlot.HAND,hand[0],s,tag);
            assert hand[0]==null;
        }
        System.out.println("Passed "+s+" "+tier.xp()+" XP");
    }
 }
}
