package ch.wyss.torchmeltextender.utils;

import ch.wyss.torchmeltextender.config.Settings;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static ch.wyss.torchmeltextender.config.Settings.alwaysSnowyBiomes;
import static ch.wyss.torchmeltextender.config.Settings.snowyBiomesWithHeightRestrictions;

/**
 * Plugin Utility functions
 *
 * @author JimiIT92
 */
public class Utilities {
    /**
     * Check if a Block is of a given Material
     *
     * @param block    Block to check
     * @param material Material to check against
     * @return True if the block is of the given Material, False otherwise
     */
    public static boolean is(Block block, Material material) {
        return block.getType() == material;
    }

    /**
     * Check if a Block is a Snow Layer
     *
     * @param block Block to check
     * @return True if is a Snow Layer, False otherwise
     */
    public static boolean isSnowLayer(Block block) {
        return is(block, Material.SNOW);
    }

    /**
     * Check if a Location is in a Cold Biome
     *
     * @param biome Biome
     *              Location Y
     * @return True if the Location is in a Cold Biome, False otherwise
     */
    public static boolean isSnowyLocation(Biome biome, int y) {
        return alwaysSnowyBiomes.contains(biome) ||
                (snowyBiomesWithHeightRestrictions.containsKey(biome) && y >= snowyBiomesWithHeightRestrictions.get(biome));
    }

    /**
     * Get the Loaded Chunks for snow pose
     *
     * @return Loaded Chunks
     */
    public static Set<Chunk> getLoadedChunks(boolean checkForRain) {
        final int viewDistance = Math.min(Bukkit.getViewDistance(), 7);
        Set<Chunk> chunkSet = new HashSet<>();
        Bukkit.getOnlinePlayers().stream()
                .filter(player -> isValidWorld(player.getWorld(), checkForRain))
                .map(player -> player.getLocation().getChunk())
                .forEach(chunk -> {
                    int chunkX = chunk.getX();
                    int chunkZ = chunk.getZ();
                    for (int x = chunkX - viewDistance; x <= chunkX + viewDistance; x++) {
                        for (int z = chunkZ - viewDistance; z <= chunkZ + viewDistance; z++) {
                            chunkSet.add(chunk.getWorld().getChunkAt(x, z));
                        }
                    }
                });
        return chunkSet.stream().filter(Chunk::isLoaded).collect(Collectors.toSet());
    }

    /**
     * Check if the World is valid for snow pose strategies
     *
     * @param world World
     * @return True if the World is valid for snow pose strategies, False otherwise
     */
    public static boolean isValidWorld(World world, boolean checkForRain) {
        boolean isValidWorld = "world".equals(world.getName());
        return isValidWorld && world.getEnvironment() == World.Environment.NORMAL
                && (!checkForRain || world.hasStorm());
    }
}
