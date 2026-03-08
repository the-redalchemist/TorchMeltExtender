package ch.wyss.torchmeltextender;

import ch.wyss.torchmeltextender.config.Settings;
import ch.wyss.torchmeltextender.events.SnowMeltingTorchRadius;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;


public final class TorchMeltExtender extends JavaPlugin {

    private static TorchMeltExtender plugin;
    private static FileConfiguration config;

    @Override
    public void onEnable() {
        // Plugin startup logic
        plugin = this;
        saveDefaultConfig(); // creates a config.yml file if it does not exist
        config = getConfig(); // loads the config.yml file
        reloadConfig();

        PluginManager pluginManager = getServer().getPluginManager();
        if (Settings.useCustomMeltingRadius) {
            pluginManager.registerEvents(new SnowMeltingTorchRadius(), this);
        }
        getLogger().info("TorchMeltExtender enabled");
    }

    @Override
    public void onDisable() {
        getLogger().info("TorchMeltExtender disabled");
    }

    public static TorchMeltExtender getInstance() {
        return plugin;
    }

    /**
     * Load the configuration
     */
    @Override
    public void reloadConfig() {
        super.reloadConfig();
        Settings.load();
    }

}
