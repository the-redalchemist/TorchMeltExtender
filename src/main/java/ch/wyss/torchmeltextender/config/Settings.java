package ch.wyss.torchmeltextender.config;
import ch.wyss.torchmeltextender.TorchMeltExtender;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Plugin Settings
 *
 * @author JimiIT92
 */
public class Settings {

    /**
     * Config Instance
     */
    private static FileConfiguration CONFIG;
    /**
     * The radius in which snow will melt
     * Warning: this only works with torches
     */
    public static int meltingRadius;

    /**
     * If the custom melting radius is enabled
     */
    public static boolean useCustomMeltingRadius;

    /**
     * The minimum time in ticks for snow to melt outside the default melting radius of a torch
     */
    public static int minMeltingTime;

    /**
     * The maximum time in ticks for snow to melt outside the default melting radius of a torch
     */
    public static int maxMeltingTime;

    public static boolean checkChunksOnWeatherChange;

    public static Set<Biome> alwaysSnowyBiomes;

    public static Map<Biome, Integer> snowyBiomesWithHeightRestrictions;

    public static boolean checkLineOfSight;

    /**
     * Load configuration
     */
    public static void load() {
        CONFIG = TorchMeltExtender.getInstance().getConfig();
        meltingRadius = getInt("meltingRadius");
        useCustomMeltingRadius = getBoolean("useCustomMeltingRadius");
        minMeltingTime = getInt("minMeltingTime");
        maxMeltingTime = getInt("maxMeltingTime");
        checkChunksOnWeatherChange = getBoolean("checkChunksOnWeatherChange");
        checkLineOfSight = getBoolean("checkLineOfSight");
        alwaysSnowyBiomes = loadAlwaysSnowyBiomeData();
        snowyBiomesWithHeightRestrictions = loadSnowyBiomesWithHeightRestrictions();
    }

    /**
     * Get a boolean value from the Configuration
     *
     * @param key Config Key
     * @return Boolean Value
     */
    private static boolean getBoolean(String key) {
        return CONFIG.getBoolean(key);
    }

    /**
     * Get an integer value from the Configuration
     *
     * @param key Config Key
     * @return Integer Value
     */
    private static int getInt(String key) {
        return CONFIG.getInt(key);
    }

    public static Set<Biome> loadAlwaysSnowyBiomeData() {
        Set<Biome> snowyBiomes = new HashSet<>();

        try {
            List<String> biomeNames = CONFIG.getStringList("snowy_biomes.always_snowy");
            if (biomeNames.isEmpty()) {
                throw new IllegalArgumentException("No snowy biomes defined under 'snowy_biomes.always_snowy' in the config!");
            }

            // Neue Registry-API ab 1.21+
            var biomeRegistry = Bukkit.getRegistry(Biome.class);

            for (String raw : biomeNames) {
                if (raw == null || raw.isBlank()) continue;

                String entry = raw.trim();
                Biome biome = null;

                try {
                    NamespacedKey key;
                    if (entry.contains(":")) {
                        // z. B. "minecraft:snowy_plains"
                        String[] parts = entry.split(":", 2);
                        key = new NamespacedKey(parts[0], parts[1]);
                    } else {
                        // Standard-Namespace "minecraft"
                        key = NamespacedKey.minecraft(entry.toLowerCase(Locale.ROOT));
                    }

                    // Hole Biome aus Registry (null, wenn nicht existent)
                    biome = biomeRegistry.get(key);
                } catch (Exception ignored) {
                    // Falls der Key ungültig ist oder die Registry null liefert
                }

                if (biome != null) {
                    snowyBiomes.add(biome);
                } else {
                    TorchMeltExtender.getInstance().getLogger().warning("[BetterSnowierSnow] Invalid biome name in 'always_snowy': " + entry);
                }
            }
        } catch (Exception e) {
            TorchMeltExtender.getInstance().getLogger().severe("[BetterSnowierSnow] Error loading always snowy biomes: " + e.getMessage());
        }

        return snowyBiomes;
    }


    private static Map<Biome, Integer> loadSnowyBiomesWithHeightRestrictions() {
        Map<Biome, Integer> snowyBiomesWithHeight = new HashMap<>();

        try {
            ConfigurationSection section = CONFIG.getConfigurationSection("snowy_biomes.height_restricted");
            if (section == null) {
                throw new IllegalArgumentException("'snowy_biomes.height_restricted' section is missing in the config!");
            }

            // Neue Registry-API ab 1.21+
            var biomeRegistry = Bukkit.getRegistry(Biome.class);

            for (String rawBiomeName : section.getKeys(false)) {
                if (rawBiomeName == null || rawBiomeName.isBlank()) continue;

                String entry = rawBiomeName.trim();
                Biome biome = null;

                try {
                    NamespacedKey key;
                    if (entry.contains(":")) {
                        // z. B. "minecraft:snowy_plains"
                        String[] parts = entry.split(":", 2);
                        key = new NamespacedKey(parts[0], parts[1]);
                    } else {
                        key = NamespacedKey.minecraft(entry.toLowerCase(Locale.ROOT));
                    }

                    // Registry lookup (modern, non-deprecated)
                    biome = biomeRegistry.get(key);
                } catch (Exception ignored) {
                    // Key ungültig -> Fallback auf Enum
                }

                if (biome != null) {
                    int height = CONFIG.getInt("snowy_biomes.height_restricted." + rawBiomeName);
                    snowyBiomesWithHeight.put(biome, height);
                } else {
                    TorchMeltExtender.getInstance().getLogger().warning("[BetterSnowierSnow] Invalid biome name in 'height_restricted': " + entry);
                }
            }
        } catch (Exception e) {
            TorchMeltExtender.getInstance().getLogger().severe("[BetterSnowierSnow] Error loading snowy biomes with height restrictions: " + e.getMessage());
        }

        return snowyBiomesWithHeight;
    }

}