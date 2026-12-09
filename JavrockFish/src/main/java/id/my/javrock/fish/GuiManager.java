package id.my.javrock.fish;

import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GuiManager implements Listener {

    public static class MainMenuHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() { return null; }
    }

    public static class FishListHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() { return null; }
    }

    private final ConfigManager configManager;
    private final ItemFactory itemFactory;
    private final Economy economy;

    public GuiManager(ConfigManager configManager, ItemFactory itemFactory, Economy economy) {
        this.configManager = configManager;
        this.itemFactory = itemFactory;
        this.economy = economy;
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(new MainMenuHolder(), 45, TextUtil.parse(configManager.getMainGuiTitle()));

        ItemStack filler = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 45; i++) inv.setItem(i, filler);

        // Slot 9, 11, 13, 15, 17: Tier 1 s/d Tier 5
        int[] rodSlots = {9, 11, 13, 15, 17};
        int maxTier = Math.min(5, configManager.getMaxRodTier());
        for (int tier = 1; tier <= maxTier; tier++) {
            FishModels.RodTier rod = configManager.getRods().get(tier);
            if (rod == null) continue;
            ItemStack item = itemFactory.createRod(rod);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                lore.add(Component.empty());
                if (tier == 1) {
                    lore.add(TextUtil.parse("<green>" + TextUtil.toSmallCaps("harga beli: ") + "<yellow>$" + String.format("%.2f", rod.price())));
                    lore.add(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("klik untuk membeli pancingan tier 1")));
                } else {
                    int reqCrystal = configManager.getUpgradeCost(tier - 1);
                    lore.add(TextUtil.parse("<gold>" + TextUtil.toSmallCaps("syarat trade upgrade:")));
                    lore.add(TextUtil.parse("<gray>• " + TextUtil.toSmallCaps(reqCrystal + "x " + configManager.getUpgradeItemName())));
                    lore.add(TextUtil.parse("<gray>• " + TextUtil.toSmallCaps("pancingan tier " + (tier - 1))));
                    lore.add(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("tukarkan di npc pandai pancing")));
                }
                meta.lore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(rodSlots[tier - 1], item);
        }

        // Slot 28, 30, 32, 34: Pembelian Umpan (1, 16, 32, 64)
        int[] baitAmounts = {1, 16, 32, 64};
        int[] baitSlots = {28, 30, 32, 34};
        double unitPrice = configManager.getBaitUnitPrice();

        for (int i = 0; i < baitAmounts.length; i++) {
            int qty = baitAmounts[i];
            double total = unitPrice * qty;
            ItemStack bait = itemFactory.createBait(qty);
            ItemMeta meta = bait.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                lore.add(Component.empty());
                lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("jumlah: ") + "<white>" + qty + "x" + (qty == 64 ? " (1 stack)" : "")));
                lore.add(TextUtil.parse("<green>" + TextUtil.toSmallCaps("total harga: ") + "<yellow>$" + String.format("%.2f", total)));
                lore.add(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("klik untuk membeli umpan")));
                meta.lore(lore);
                bait.setItemMeta(meta);
            }
            inv.setItem(baitSlots[i], bait);
        }

        // Slot 40: Tombol Buka Daftar Ikan Langka
        ItemStack fishBook = new ItemStack(Material.BOOK);
        ItemMeta bookMeta = fishBook.getItemMeta();
        if (bookMeta != null) {
            bookMeta.displayName(TextUtil.gradientSmallCaps("ᴅᴀꜰᴛᴀʀ ɪᴋᴀɴ ʟᴀɴɢᴋᴀ & ʜᴀʀɢᴀ ᴊᴜᴀʟ", "#FF8008", "#FFC837"));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("lihat semua jenis ikan langka,")));
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("syarat tier pancing, dan hadiah jual/trade.")));
            lore.add(Component.empty());
            lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("klik untuk membuka katalog")));
            bookMeta.lore(lore);
            fishBook.setItemMeta(bookMeta);
        }
        inv.setItem(40, fishBook);

        player.openInventory(inv);
    }

    public void openFishListMenu(Player player) {
        Inventory inv = Bukkit.createInventory(new FishListHolder(), 54, TextUtil.parse(configManager.getFishGuiTitle()));

        ItemStack filler = createPane(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) inv.setItem(i, filler);

        int slot = 0;
        for (FishModels.RareFish fish : configManager.getFishes().values()) {
            if (slot >= 45) break;
            ItemStack item = itemFactory.createRareFish(fish, 1);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<Component> lore = new ArrayList<>();
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("level ikan: ")
                        + "<gradient:" + fish.gradientStart() + ":" + fish.gradientEnd() + ">"
                        + TextUtil.toSmallCaps(fish.tier()) + "</gradient>"));
                if (!fish.sellable()) {
                    lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("kegunaan: ") + "<gold>" + TextUtil.toSmallCaps("trade pickaxe 3x3 (/fishnpc)")));
                } else if (fish.points() > 0) {
                    lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("harga jual: ") + "<light_purple>" + fish.points() + " ᴘᴏɪɴᴛꜱ"));
                } else {
                    lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("harga jual: ") + "<green>$" + String.format("%.2f", fish.price())));
                }
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("min. pancing: ") + "<aqua>" + TextUtil.toSmallCaps("tier " + fish.minRodTier())));
                meta.lore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }

        // Slot 49: Tombol Kembali
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(TextUtil.parse("<red>" + TextUtil.toSmallCaps("kembali ke menu utama")));
            back.setItemMeta(backMeta);
        }
        inv.setItem(49, back);

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (event.getInventory().getHolder() instanceof MainMenuHolder) {
            event.setCancelled(true);
            int slot = event.getRawSlot();

            if (slot == 9) {
                FishModels.RodTier tier1 = configManager.getRods().get(1);
                if (tier1 == null) return;
                if (economy == null || !economy.has(player, tier1.price())) {
                    player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("uang kamu tidak cukup!")));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                    return;
                }
                if (player.getInventory().firstEmpty() == -1) {
                    player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("inventory kamu penuh!")));
                    return;
                }
                economy.withdrawPlayer(player, tier1.price());
                player.getInventory().addItem(itemFactory.createRod(tier1));
                player.sendMessage(TextUtil.parse("<green>" + TextUtil.toSmallCaps("berhasil membeli ")
                        + "<gradient:" + tier1.gradientStart() + ":" + tier1.gradientEnd() + ">"
                        + TextUtil.toSmallCaps(tier1.name()) + "</gradient>!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                return;
            }

            if (slot == 11 || slot == 13 || slot == 15 || slot == 17) {
                player.sendMessage(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("upgrade pancingan dilakukan lewat trade npc pandai pancing menggunakan ")
                        + "<gradient:" + configManager.getUpgradeItemGradStart() + ":" + configManager.getUpgradeItemGradEnd() + ">"
                        + TextUtil.toSmallCaps(configManager.getUpgradeItemName()) + "</gradient>!"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_AMBIENT, 1f, 1f);
                return;
            }

            int baitQty = switch (slot) {
                case 28 -> 1;
                case 30 -> 16;
                case 32 -> 32;
                case 34 -> 64;
                default -> 0;
            };
            if (baitQty > 0) {
                double totalPrice = configManager.getBaitUnitPrice() * baitQty;
                if (economy == null || !economy.has(player, totalPrice)) {
                    player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("uang kamu tidak cukup untuk membeli umpan!")));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                    return;
                }
                if (player.getInventory().firstEmpty() == -1) {
                    player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("inventory kamu penuh!")));
                    return;
                }
                economy.withdrawPlayer(player, totalPrice);
                player.getInventory().addItem(itemFactory.createBait(baitQty));
                player.sendMessage(TextUtil.parse("<green>" + TextUtil.toSmallCaps("berhasil membeli " + baitQty + "x umpan mancing javrock!")));
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                return;
            }

            if (slot == 40) {
                openFishListMenu(player);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
            }
        } else if (event.getInventory().getHolder() instanceof FishListHolder) {
            event.setCancelled(true);
            if (event.getRawSlot() == 49) {
                openMainMenu(player);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
            }
        }
    }

    private ItemStack createPane(Material mat, String name) {
        ItemStack pane = new ItemStack(mat);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name));
            pane.setItemMeta(meta);
        }
        return pane;
    }
}
