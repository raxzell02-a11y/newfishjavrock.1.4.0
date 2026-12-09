package id.my.javrock.fish;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BlastPickaxeListener implements Listener {

    private final JavaPlugin plugin;
    private final ItemFactory itemFactory;
    private final Set<UUID> breaking3x3 = new HashSet<>();

    public BlastPickaxeListener(JavaPlugin plugin, ItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    public void startExpirationTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                checkAndCleanPlayer(player, now);
                if (player.getOpenInventory() != null) {
                    cleanInventory(player.getOpenInventory().getTopInventory(), now, false);
                }
            }
            for (World world : Bukkit.getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    cleanEntityIfExpired(entity, now);
                }
            }
        }, 20L, 20L);

        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            for (World world : Bukkit.getWorlds()) {
                for (Chunk chunk : world.getLoadedChunks()) {
                    cleanChunkContainers(chunk, now);
                }
            }
        }, 100L, 600L);
    }

    private void checkAndCleanPlayer(Player player, long now) {
        PlayerInventory inv = player.getInventory();
        boolean destroyedAny = cleanInventory(inv, now, true);

        cleanInventory(player.getEnderChest(), now, false);

        if (player.getOpenInventory() != null) {
            ItemStack cursor = player.getOpenInventory().getCursor();
            if (itemFactory.processAndCheckExpiredItem(cursor, now, false)) {
                player.getOpenInventory().setCursor(null);
                destroyedAny = true;
            }
        }

        if (destroyedAny) {
            player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
    }

    private boolean cleanInventory(Inventory inv, long now, boolean updateLore) {
        if (inv == null) return false;
        boolean destroyedAny = false;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item == null || item.getType().isAir()) continue;
            if (itemFactory.processAndCheckExpiredItem(item, now, updateLore)) {
                inv.setItem(i, null);
                destroyedAny = true;
            }
        }
        return destroyedAny;
    }

    private void cleanChunkContainers(Chunk chunk, long now) {
        if (chunk == null || !chunk.isLoaded()) return;
        for (BlockState state : chunk.getTileEntities()) {
            if (state instanceof Container container) {
                cleanInventory(container.getInventory(), now, false);
            }
        }
        for (Entity entity : chunk.getEntities()) {
            cleanEntityIfExpired(entity, now);
        }
    }

    private void cleanEntityIfExpired(Entity entity, long now) {
        if (entity instanceof Item dropped) {
            ItemStack stack = dropped.getItemStack();
            if (itemFactory.processAndCheckExpiredItem(stack, now, false)) {
                dropped.remove();
            }
        } else if (entity instanceof ItemFrame frame) {
            ItemStack framed = frame.getItem();
            if (itemFactory.processAndCheckExpiredItem(framed, now, false)) {
                frame.setItem(null);
            }
        } else if (entity instanceof ArmorStand stand) {
            EntityEquipment eq = stand.getEquipment();
            if (eq != null) {
                if (itemFactory.processAndCheckExpiredItem(eq.getItemInMainHand(), now, false)) {
                    eq.setItemInMainHand(null);
                }
                if (itemFactory.processAndCheckExpiredItem(eq.getItemInOffHand(), now, false)) {
                    eq.setItemInOffHand(null);
                }
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        checkAndCleanPlayer(event.getPlayer(), System.currentTimeMillis());
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        cleanChunkContainers(event.getChunk(), System.currentTimeMillis());
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        long now = System.currentTimeMillis();
        cleanInventory(event.getInventory(), now, false);
        if (event.getPlayer() instanceof Player player) {
            checkAndCleanPlayer(player, now);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        long now = System.currentTimeMillis();
        cleanInventory(event.getInventory(), now, false);
        if (event.getPlayer() instanceof Player player) {
            checkAndCleanPlayer(player, now);
        }
    }

    @EventHandler
    public void onInventoryMove(InventoryMoveItemEvent event) {
        long now = System.currentTimeMillis();
        if (itemFactory.processAndCheckExpiredItem(event.getItem(), now, false)) {
            event.setCancelled(true);
            event.setItem(null);
        }
    }

    @EventHandler
    public void onHopperPickup(InventoryPickupItemEvent event) {
        long now = System.currentTimeMillis();
        if (itemFactory.processAndCheckExpiredItem(event.getItem().getItemStack(), now, false)) {
            event.setCancelled(true);
            event.getItem().remove();
        }
    }

    @EventHandler
    public void onPlayerPickup(EntityPickupItemEvent event) {
        long now = System.currentTimeMillis();
        if (itemFactory.processAndCheckExpiredItem(event.getItem().getItemStack(), now, false)) {
            event.setCancelled(true);
            event.getItem().remove();
            if (event.getEntity() instanceof Player player) {
                player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 telah habis dan item otomatis hancur!")));
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
            }
        }
    }

    @EventHandler
    public void onPlayerDrop(PlayerDropItemEvent event) {
        long now = System.currentTimeMillis();
        ItemStack stack = event.getItemDrop().getItemStack();
        if (itemFactory.processAndCheckExpiredItem(stack, now, false)) {
            event.getItemDrop().remove();
            event.getPlayer().sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            event.getPlayer().playSound(event.getPlayer().getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
    }

    @EventHandler
    public void onItemSpawn(ItemSpawnEvent event) {
        long now = System.currentTimeMillis();
        if (itemFactory.processAndCheckExpiredItem(event.getEntity().getItemStack(), now, false)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemFrameInteract(PlayerInteractEntityEvent event) {
        if (event.getRightClicked() instanceof ItemFrame frame) {
            long now = System.currentTimeMillis();
            if (itemFactory.processAndCheckExpiredItem(frame.getItem(), now, false)) {
                frame.setItem(null);
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item != null && itemFactory.processAndCheckExpiredItem(item, System.currentTimeMillis(), true)) {
            event.setCancelled(true);
            if (event.getHand() != null) {
                event.getPlayer().getInventory().setItem(event.getHand(), null);
            }
            event.getPlayer().sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            event.getPlayer().playSound(event.getPlayer().getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (item != null && itemFactory.processAndCheckExpiredItem(item, System.currentTimeMillis(), true)) {
            player.getInventory().setItem(event.getNewSlot(), null);
            player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
    }

    @EventHandler
    public void onEnchant(PrepareItemEnchantEvent event) {
        if (itemFactory.isBlastPickaxe(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getItem(0);
        ItemStack second = event.getInventory().getItem(1);
        if (itemFactory.isBlastPickaxe(first) || itemFactory.isBlastPickaxe(second)) {
            event.setResult(null);
        }
    }

    @EventHandler
    public void onGrindstoneOrSmithingClick(InventoryClickEvent event) {
        long now = System.currentTimeMillis();
        if (itemFactory.processAndCheckExpiredItem(event.getCurrentItem(), now, false)) {
            event.setCurrentItem(null);
            event.setCancelled(true);
            return;
        }
        if (itemFactory.processAndCheckExpiredItem(event.getCursor(), now, false)) {
            event.getView().setCursor(null);
            event.setCancelled(true);
            return;
        }
        if (event.getInventory().getType().name().equals("GRINDSTONE") || event.getInventory().getType().name().equals("SMITHING")) {
            if (itemFactory.isBlastPickaxe(event.getCurrentItem()) || itemFactory.isBlastPickaxe(event.getCursor())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (breaking3x3.contains(uuid)) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!itemFactory.isBlastPickaxe(tool)) return;

        itemFactory.activateBlastPickaxeIfNeeded(tool);
        long expireAt = itemFactory.getBlastPickaxeExpireAt(tool);
        if (expireAt > 0L && System.currentTimeMillis() >= expireAt) {
            event.setCancelled(true);
            player.getInventory().setItemInMainHand(null);
            player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
            return;
        }

        Block center = event.getBlock();
        if (!isMineableByPickaxe(center.getType())) return;

        BlockFace facing = getPlayerPrimaryFace(player);
        breaking3x3.add(uuid);
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    Block target = getRelativeBlock(center, facing, a, b);
                    if (target.getType().isAir()) continue;
                    if (!isMineableByPickaxe(target.getType())) continue;
                    if (target.getType().getHardness() < 0) continue;
                    player.breakBlock(target);
                }
            }
        } finally {
            breaking3x3.remove(uuid);
        }
    }

    private BlockFace getPlayerPrimaryFace(Player player) {
        float pitch = player.getLocation().getPitch();
        if (pitch < -45f) return BlockFace.UP;
        if (pitch > 45f) return BlockFace.DOWN;
        return player.getFacing();
    }

    private Block getRelativeBlock(Block center, BlockFace face, int a, int b) {
        return switch (face) {
            case UP, DOWN -> center.getRelative(a, 0, b);
            case NORTH, SOUTH -> center.getRelative(a, b, 0);
            case EAST, WEST -> center.getRelative(0, b, a);
            default -> center.getRelative(a, b, 0);
        };
    }

    private boolean isMineableByPickaxe(Material mat) {
        if (!mat.isBlock() || mat.isAir() || mat == Material.WATER || mat == Material.LAVA) return false;
        if (mat == Material.BEDROCK || mat == Material.BARRIER || mat == Material.END_PORTAL_FRAME || mat == Material.COMMAND_BLOCK) {
            return false;
        }
        String name = mat.name();
        return name.contains("STONE")
                || name.contains("ORE")
                || name.contains("DEEPSLATE")
                || name.contains("NETHERRACK")
                || name.contains("BASALT")
                || name.contains("BLACKSTONE")
                || name.contains("END_STONE")
                || name.contains("BRICK")
                || name.contains("TERRACOTTA")
                || name.contains("CONCRETE")
                || name.contains("PRISMARINE")
                || name.contains("QUARTZ")
                || name.contains("SANDSTONE")
                || name.contains("OBSIDIAN")
                || name.contains("AMETHYST")
                || name.contains("COPPER")
                || name.contains("IRON")
                || name.contains("GOLD")
                || name.contains("DIAMOND")
                || name.contains("EMERALD")
                || name.contains("ANCIENT_DEBRIS")
                || name.contains("ICE")
                || name.contains("ANDESITE")
                || name.contains("DIORITE")
                || name.contains("GRANITE")
                || name.contains("TUFF")
                || name.contains("CALCITE")
                || name.contains("DRIPSTONE");
    }
}
