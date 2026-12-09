package id.my.javrock.fish;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class FishingListener implements Listener {

    private final ConfigManager configManager;
    private final ItemFactory itemFactory;

    public FishingListener(ConfigManager configManager, ItemFactory itemFactory) {
        this.configManager = configManager;
        this.itemFactory = itemFactory;
    }

    @EventHandler
    public void onEnchant(PrepareItemEnchantEvent event) {
        if (itemFactory.isJavrockRod(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getItem(0);
        ItemStack second = event.getInventory().getItem(1);
        if (itemFactory.isJavrockRod(first) || itemFactory.isJavrockRod(second)) {
            event.setResult(null);
        }
    }

    @EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack handItem = getHeldRod(player);
        int rodTier = itemFactory.getRodTier(handItem);

        if (rodTier <= 0) {
            return;
        }

        if (event.getState() == PlayerFishEvent.State.FISHING) {
            if (!configManager.isInsideZone(player.getLocation())) {
                event.setCancelled(true);
                player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("kamu hanya bisa memancing di area pemancingan yang ditentukan!")));
                return;
            }

            if (!hasBait(player)) {
                event.setCancelled(true);
                player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("kamu membutuhkan umpan mancing javrock! beli di /fishing atau tukar mutiara arus di /fishnpc")));
                return;
            }

            if (configManager.isConsumeBaitOnCast()) {
                consumeOneBait(player);
            }
        } else if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            if (!configManager.isInsideZone(player.getLocation())) {
                event.setCancelled(true);
                return;
            }

            FishModels.RareFish caught = configManager.rollFish(rodTier);
            if (caught != null && event.getCaught() instanceof Item caughtEntity) {
                ItemStack rareItem = itemFactory.createRareFish(caught, 1);
                caughtEntity.setItemStack(rareItem);

                Component fishNameComp = TextUtil.gradientSmallCaps(caught.name(), caught.gradientStart(), caught.gradientEnd());
                player.sendMessage(TextUtil.parse("<green>" + TextUtil.toSmallCaps("selamat! kamu mendapatkan ")).append(fishNameComp));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);

                if (caught.broadcast()) {
                    Component bc = TextUtil.parse("<gradient:#FF512F:#F09819>[ᴊᴀᴠʀᴏᴄᴋ ꜰɪꜱʜ]</gradient> <yellow>"
                            + TextUtil.toSmallCaps(player.getName() + " berhasil memancing ikan terlangka: "))
                            .append(fishNameComp)
                            .append(TextUtil.parse(" <gold>(" + TextUtil.toSmallCaps(caught.tier()) + ")!"));
                    Bukkit.broadcast(bc);
                }

                // Peluang reward tambahan: Mutiara Arus Javrock untuk upgrade pancingan atau tukar umpan di Villager NPC
                if (configManager.rollUpgradeCrystal(rodTier)) {
                    ItemStack crystal = itemFactory.createUpgradeCrystal(1);
                    if (player.getInventory().firstEmpty() != -1) {
                        player.getInventory().addItem(crystal);
                    } else {
                        player.getWorld().dropItemNaturally(player.getLocation(), crystal);
                    }
                    Component crystalName = TextUtil.gradientSmallCaps(
                            configManager.getUpgradeItemName(),
                            configManager.getUpgradeItemGradStart(),
                            configManager.getUpgradeItemGradEnd()
                    );
                    player.sendMessage(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("bonus tangkapan! kamu memperoleh 1x ")).append(crystalName));
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.4f);
                }
            }
        }
    }

    private ItemStack getHeldRod(Player player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        if (itemFactory.isJavrockRod(main)) return main;
        ItemStack off = player.getInventory().getItemInOffHand();
        if (itemFactory.isJavrockRod(off)) return off;
        return null;
    }

    private boolean hasBait(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (itemFactory.isBait(item) && item.getAmount() > 0) {
                return true;
            }
        }
        return false;
    }

    private void consumeOneBait(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (itemFactory.isBait(item) && item.getAmount() > 0) {
                if (item.getAmount() == 1) {
                    inv.setItem(i, null);
                } else {
                    item.setAmount(item.getAmount() - 1);
                }
                break;
            }
        }
    }
}
