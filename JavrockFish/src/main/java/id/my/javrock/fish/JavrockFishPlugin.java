package id.my.javrock.fish;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class JavrockFishPlugin extends JavaPlugin {

    private Economy economy;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Vault atau plugin ekonomi tidak ditemukan! Plugin dinonaktifkan.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        ConfigManager configManager = new ConfigManager(this);
        configManager.loadAll();

        ItemFactory itemFactory = new ItemFactory(this, configManager);
        GuiManager guiManager = new GuiManager(configManager, itemFactory, economy);
        NpcTradeManager npcTradeManager = new NpcTradeManager(configManager, itemFactory);
        FishingListener fishingListener = new FishingListener(configManager, itemFactory);
        BlastPickaxeListener blastPickaxeListener = new BlastPickaxeListener(this, itemFactory);
        FishCommands commands = new FishCommands(configManager, itemFactory, guiManager, npcTradeManager, economy);

        getServer().getPluginManager().registerEvents(guiManager, this);
        getServer().getPluginManager().registerEvents(npcTradeManager, this);
        getServer().getPluginManager().registerEvents(fishingListener, this);
        getServer().getPluginManager().registerEvents(blastPickaxeListener, this);

        blastPickaxeListener.startExpirationTask();

        for (String cmd : new String[]{"fishing", "sellfish", "fpos1", "fpos2", "fishnpc", "javrockfish"}) {
            if (getCommand(cmd) != null) {
                getCommand(cmd).setExecutor(commands);
            }
        }

        getLogger().info("JavrockFish v1.4.0 berhasil diaktifkan!");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }
}
