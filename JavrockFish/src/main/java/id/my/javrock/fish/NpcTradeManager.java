package id.my.javrock.fish;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NpcTradeManager implements Listener {

    private final ConfigManager configManager;
    private final ItemFactory itemFactory;

    public NpcTradeManager(ConfigManager configManager, ItemFactory itemFactory) {
        this.configManager = configManager;
        this.itemFactory = itemFactory;
    }

    public Villager spawnFishNpc(Location loc) {
        Villager villager = (Villager) loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
        villager.customName(TextUtil.parse(configManager.getNpcName()));
        villager.setCustomNameVisible(true);
        villager.setProfession(Villager.Profession.FISHERMAN);
        villager.setVillagerType(Villager.Type.PLAINS);
        villager.setVillagerLevel(5);
        villager.setAI(false);
        villager.setSilent(true);
        villager.setInvulnerable(true);
        villager.setCollidable(false);
        villager.setPersistent(true);
        villager.getPersistentDataContainer().set(itemFactory.fishNpcKey, PersistentDataType.BYTE, (byte) 1);
        return villager;
    }

    public int removeNearbyFishNpcs(Location loc, double radius) {
        int count = 0;
        for (Entity entity : loc.getWorld().getNearbyEntities(loc, radius, radius, radius)) {
            if (isFishNpc(entity)) {
                entity.remove();
                count++;
            }
        }
        return count;
    }

    public boolean isFishNpc(Entity entity) {
        if (entity == null) return false;
        Byte flag = entity.getPersistentDataContainer().get(itemFactory.fishNpcKey, PersistentDataType.BYTE);
        return flag != null && flag == (byte) 1;
    }

    @SuppressWarnings("deprecation")
    public void openUpgradeTrade(Player player) {
        Merchant merchant = Bukkit.createMerchant(TextUtil.parse(configManager.getNpcTradeTitle()));
        List<MerchantRecipe> recipes = new ArrayList<>();

        // 1. Trade Upgrade Pancingan Tier 1->2, 2->3, 3->4, 4->5
        int maxTier = configManager.getMaxRodTier();
        for (int fromTier = 1; fromTier < maxTier; fromTier++) {
            int toTier = fromTier + 1;
            FishModels.RodTier fromRod = configManager.getRods().get(fromTier);
            FishModels.RodTier toRod = configManager.getRods().get(toTier);
            if (fromRod == null || toRod == null) continue;

            int crystalCost = configManager.getUpgradeCost(fromTier);
            ItemStack ingredient1 = itemFactory.createUpgradeCrystal(crystalCost);
            ItemStack ingredient2 = itemFactory.createRod(fromRod);
            ItemStack result = itemFactory.createRod(toRod);

            MerchantRecipe recipe = new MerchantRecipe(result, 0, 999999, false, 0, 0.0f);
            recipe.addIngredient(ingredient1);
            recipe.addIngredient(ingredient2);
            recipes.add(recipe);
        }

        // 2. Trade Mutiara Arus -> Umpan Pancingan
        if (configManager.isBaitTradeEnabled()) {
            int crystalCost = configManager.getBaitTradeCrystalCost();
            int baitAmount = configManager.getBaitTradeResultAmount();
            ItemStack ingredient = itemFactory.createUpgradeCrystal(crystalCost);
            ItemStack result = itemFactory.createBait(baitAmount);

            MerchantRecipe baitRecipe = new MerchantRecipe(result, 0, 999999, false, 0, 0.0f);
            baitRecipe.addIngredient(ingredient);
            recipes.add(baitRecipe);
        }

        // 3. Trade Ikan Terlangka -> Pickaxe Blast Lv.1 (3x3)
        if (configManager.isPickaxeTradeEnabled()) {
            for (Map.Entry<String, Integer> entry : configManager.getPickaxeTradeRecipes()) {
                FishModels.RareFish reqFish = configManager.getFishes().get(entry.getKey());
                if (reqFish != null) {
                    ItemStack ingredient = itemFactory.createRareFish(reqFish, entry.getValue());
                    ItemStack result = itemFactory.createBlastPickaxe();

                    MerchantRecipe pickaxeRecipe = new MerchantRecipe(result, 0, 999999, false, 0, 0.0f);
                    pickaxeRecipe.addIngredient(ingredient);
                    recipes.add(pickaxeRecipe);
                }
            }
        }

        merchant.setRecipes(recipes);
        player.openMerchant(merchant, true);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 1f, 1f);
    }

    @EventHandler
    public void onMerchantResultClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory() instanceof MerchantInventory)) return;
        if (event.getSlotType() != InventoryType.SlotType.RESULT) return;

        ItemStack current = event.getCurrentItem();
        if (itemFactory.isBlastPickaxe(current)) {
            itemFactory.activateBlastPickaxeIfNeeded(current);
            player.sendMessage(TextUtil.parse("<gold>" + TextUtil.toSmallCaps("kamu menukarkan ikan terlangka dengan pickaxe blast 3x3! timer durasi 4 hari dimulai sekarang.")));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.2f);
        }
    }

    @EventHandler
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!isFishNpc(event.getRightClicked())) return;

        event.setCancelled(true);
        openUpgradeTrade(event.getPlayer());
    }

    @EventHandler
    public void onNpcDamage(EntityDamageEvent event) {
        if (isFishNpc(event.getEntity())) {
            event.setCancelled(true);
        }
    }
}
