package id.my.javrock.fish;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class ItemFactory {

    public final NamespacedKey rodTierKey;
    public final NamespacedKey fishIdKey;
    public final NamespacedKey baitKey;
    public final NamespacedKey upgradeCrystalKey;
    public final NamespacedKey fishNpcKey;
    public final NamespacedKey blastPickaxeKey;
    public final NamespacedKey blastExpireAtKey;

    private final ConfigManager configManager;

    public ItemFactory(JavaPlugin plugin, ConfigManager configManager) {
        this.configManager = configManager;
        this.rodTierKey = new NamespacedKey(plugin, "javrock_rod_tier");
        this.fishIdKey = new NamespacedKey(plugin, "javrock_fish_id");
        this.baitKey = new NamespacedKey(plugin, "javrock_bait");
        this.upgradeCrystalKey = new NamespacedKey(plugin, "javrock_upgrade_crystal");
        this.fishNpcKey = new NamespacedKey(plugin, "javrock_fish_npc");
        this.blastPickaxeKey = new NamespacedKey(plugin, "javrock_blast_pickaxe");
        this.blastExpireAtKey = new NamespacedKey(plugin, "javrock_blast_expire_at");
    }

    public ItemStack createRod(FishModels.RodTier rod) {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.gradientSmallCaps(rod.name(), rod.gradientStart(), rod.gradientEnd()));
            List<Component> lore = new ArrayList<>();
            for (String line : rod.lore()) {
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps(line)));
            }
            lore.add(Component.empty());
            lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("tier pancingan: " + rod.tier() + " / " + configManager.getMaxRodTier())));
            meta.lore(lore);

            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);

            if (rod.luckLevel() > 0) {
                meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, rod.luckLevel(), true);
            }
            if (rod.lureLevel() > 0) {
                meta.addEnchant(Enchantment.LURE, rod.lureLevel(), true);
            }

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(rodTierKey, PersistentDataType.INTEGER, rod.tier());
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createUpgradeCrystal(int amount) {
        Material mat = configManager.getUpgradeItemMaterial();
        ItemStack item = new ItemStack(mat, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.gradientSmallCaps(
                    configManager.getUpgradeItemName(),
                    configManager.getUpgradeItemGradStart(),
                    configManager.getUpgradeItemGradEnd()
            ));
            List<Component> lore = new ArrayList<>();
            for (String line : configManager.getUpgradeItemLore()) {
                if (line.contains("─")) {
                    lore.add(TextUtil.parse("<dark_gray>" + line));
                } else {
                    lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps(line)));
                }
            }
            meta.lore(lore);
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(upgradeCrystalKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createRareFish(FishModels.RareFish fish, int amount) {
        ItemStack item = new ItemStack(fish.material(), amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.gradientSmallCaps(fish.name(), fish.gradientStart(), fish.gradientEnd()));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("level ikan: ")
                    + "<gradient:" + fish.gradientStart() + ":" + fish.gradientEnd() + ">"
                    + TextUtil.toSmallCaps(fish.tier()) + "</gradient>"));

            if (!fish.sellable()) {
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("status: ") + "<red>" + TextUtil.toSmallCaps("tidak bisa dijual")));
                lore.add(Component.empty());
                lore.add(TextUtil.parse("<gold>" + TextUtil.toSmallCaps("tukarkan di pandai pancing (/fishnpc)")));
                lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("hadiah: pickaxe blast lv.1 (3x3)")));
            } else if (fish.points() > 0) {
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("harga jual: ") + "<light_purple>" + fish.points() + " ᴘᴏɪɴᴛꜱ"));
                lore.add(Component.empty());
                lore.add(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("gunakan /sellfish untuk menukar points")));
            } else {
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("harga jual: ") + "<green>$" + String.format("%.2f", fish.price())));
                lore.add(Component.empty());
                lore.add(TextUtil.parse("<aqua>" + TextUtil.toSmallCaps("gunakan /sellfish untuk menjual")));
            }
            meta.lore(lore);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(fishIdKey, PersistentDataType.STRING, fish.id());
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createBait(int amount) {
        ItemStack item = new ItemStack(Material.PRISMARINE_CRYSTALS, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.gradientSmallCaps("ᴜᴍᴘᴀɴ ᴍᴀɴᴄɪɴɢ ᴊᴀᴠʀᴏᴄᴋ", "#00F260", "#0575E6"));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("wajib dimiliki saat memancing")));
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("terpakai 1 setiap lemparan")));
            meta.lore(lore);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(baitKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createBlastPickaxe() {
        return createBlastPickaxe(0L);
    }

    public ItemStack createBlastPickaxe(long expireAtMillis) {
        Material mat = configManager.getBlastPickaxeMaterial();
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.gradientSmallCaps(
                    configManager.getBlastPickaxeName(),
                    configManager.getBlastPickaxeGradStart(),
                    configManager.getBlastPickaxeGradEnd()
            ));
            int durationSec = configManager.getBlastPickaxeDurationSeconds();
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.parse("<gold>" + TextUtil.toSmallCaps("blast I") + " <gray>(3x3 Area Mining)"));
            lore.add(Component.empty());
            for (String line : configManager.getBlastPickaxeLore()) {
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps(line)));
            }
            lore.add(Component.empty());
            if (expireAtMillis <= 0L) {
                lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("durasi aktif: ") + "<white>" + formatDuration(durationSec)));
                lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps("(timer mulai berjalan saat diterima/dipakai)")));
            } else {
                long remainingSec = Math.max(0L, (expireAtMillis - System.currentTimeMillis()) / 1000L);
                lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("sisa waktu: ") + "<red>" + formatDuration(remainingSec)));
            }
            lore.add(TextUtil.parse("<red>" + TextUtil.toSmallCaps("tidak bisa di-enchant • hancur otomatis di mana pun saat habis")));
            meta.lore(lore);

            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            meta.addEnchant(Enchantment.EFFICIENCY, 5, true);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(blastPickaxeKey, PersistentDataType.BYTE, (byte) 1);
            if (expireAtMillis > 0L) {
                pdc.set(blastExpireAtKey, PersistentDataType.LONG, expireAtMillis);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack activateBlastPickaxeIfNeeded(ItemStack item) {
        if (!isBlastPickaxe(item)) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (!pdc.has(blastExpireAtKey, PersistentDataType.LONG)) {
            long expireAt = System.currentTimeMillis() + (configManager.getBlastPickaxeDurationSeconds() * 1000L);
            pdc.set(blastExpireAtKey, PersistentDataType.LONG, expireAt);
            item.setItemMeta(meta);
            updateBlastPickaxeLore(item);
        }
        return item;
    }

    public void updateBlastPickaxeLore(ItemStack item) {
        if (!isBlastPickaxe(item)) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        Long expireAt = meta.getPersistentDataContainer().get(blastExpireAtKey, PersistentDataType.LONG);
        if (expireAt == null) return;

        long remainingSec = Math.max(0L, (expireAt - System.currentTimeMillis()) / 1000L);
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.parse("<gold>" + TextUtil.toSmallCaps("blast I") + " <gray>(3x3 Area Mining)"));
        lore.add(Component.empty());
        for (String line : configManager.getBlastPickaxeLore()) {
            lore.add(TextUtil.parse("<gray>" + TextUtil.toSmallCaps(line)));
        }
        lore.add(Component.empty());
        lore.add(TextUtil.parse("<yellow>" + TextUtil.toSmallCaps("sisa waktu: ") + "<red>" + formatDuration(remainingSec)));
        lore.add(TextUtil.parse("<red>" + TextUtil.toSmallCaps("tidak bisa di-enchant • hancur otomatis di mana pun saat habis")));
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public boolean isBlastPickaxe(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte val = item.getItemMeta().getPersistentDataContainer().get(blastPickaxeKey, PersistentDataType.BYTE);
        return val != null && val == (byte) 1;
    }

    public long getBlastPickaxeExpireAt(ItemStack item) {
        if (!isBlastPickaxe(item)) return 0L;
        Long val = item.getItemMeta().getPersistentDataContainer().get(blastExpireAtKey, PersistentDataType.LONG);
        return val != null ? val : 0L;
    }

    public boolean processAndCheckExpiredItem(ItemStack item, long now, boolean updateLore) {
        if (item == null || item.getType().isAir()) return false;

        if (isBlastPickaxe(item)) {
            activateBlastPickaxeIfNeeded(item);
            long expireAt = getBlastPickaxeExpireAt(item);
            if (expireAt > 0L && now >= expireAt) {
                return true;
            }
            if (updateLore) {
                updateBlastPickaxeLore(item);
            }
            return false;
        }

        if (item.hasItemMeta() && item.getItemMeta() instanceof BlockStateMeta bsm) {
            BlockState state = bsm.getBlockState();
            if (state instanceof ShulkerBox shulker) {
                Inventory shulkerInv = shulker.getInventory();
                boolean changed = false;
                for (int i = 0; i < shulkerInv.getSize(); i++) {
                    ItemStack inner = shulkerInv.getItem(i);
                    if (processAndCheckExpiredItem(inner, now, false)) {
                        shulkerInv.setItem(i, null);
                        changed = true;
                    }
                }
                if (changed) {
                    bsm.setBlockState(shulker);
                    item.setItemMeta(bsm);
                }
            }
        }
        return false;
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds <= 0) return "0d";
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("h ");
        if (hours > 0 || days > 0) sb.append(hours).append("j ");
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append("m ");
        sb.append(seconds).append("d");
        return sb.toString().trim();
    }

    public int getRodTier(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        Integer tier = item.getItemMeta().getPersistentDataContainer().get(rodTierKey, PersistentDataType.INTEGER);
        return tier != null ? tier : 0;
    }

    public boolean isJavrockRod(ItemStack item) {
        return getRodTier(item) > 0;
    }

    public boolean isUpgradeCrystal(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte val = item.getItemMeta().getPersistentDataContainer().get(upgradeCrystalKey, PersistentDataType.BYTE);
        return val != null && val == (byte) 1;
    }

    public String getFishId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(fishIdKey, PersistentDataType.STRING);
    }

    public boolean isBait(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte val = item.getItemMeta().getPersistentDataContainer().get(baitKey, PersistentDataType.BYTE);
        return val != null && val == (byte) 1;
    }
}
