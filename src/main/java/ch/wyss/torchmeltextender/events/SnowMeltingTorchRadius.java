package ch.wyss.torchmeltextender.events;

import ch.wyss.torchmeltextender.TorchMeltExtender;
import ch.wyss.torchmeltextender.config.Settings;
import ch.wyss.torchmeltextender.utils.Utilities;
import com.jeff_media.customblockdata.CustomBlockData;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class SnowMeltingTorchRadius implements Listener {

    private final JavaPlugin plugin = JavaPlugin.getPlugin(TorchMeltExtender.class);
    private final NamespacedKey TORCH_KEY = new NamespacedKey(plugin, "torch");
    private static final String NAMESPACE = "torchmeltextender";

    private final RegionScheduler regionScheduler = Bukkit.getRegionScheduler();

    // ====================
    // Event: Torch Placement
    // ====================
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onTorchPlace(BlockPlaceEvent event) {
        Block placedBlock = event.getBlock();
        World world = placedBlock.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return;

        Material type = placedBlock.getType();
        if (type == Material.TORCH || type == Material.WALL_TORCH) {
            Biome biome = placedBlock.getBiome();
            int y = placedBlock.getY();

            if (Utilities.isSnowyLocation(biome, y)) {
                PersistentDataContainer data = new CustomBlockData(placedBlock, plugin);
                data.set(TORCH_KEY, PersistentDataType.BOOLEAN, true);

                meltSnowInRadiusAsync(placedBlock.getLocation(), Settings.meltingRadius, Settings.checkLineOfSight);
            }
        }
    }

    // ====================
    // Melting Logic (Async safe)
    // ====================
    private void meltSnowInRadiusAsync(Location torchLocation, int radius, boolean checkLineOfSight) {
        // Führe Berechnung asynchron aus, aber block-Änderungen regionsicher
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            Set<Location> snowLocations = new HashSet<>();
            Block torchBlock = torchLocation.getBlock();
            int radiusSquared = radius * radius;
            World world = torchBlock.getWorld();

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + y * y + z * z > radiusSquared) continue;
                        Block b = torchBlock.getRelative(x, y, z);

                        if (Utilities.isSnowLayer(b) && (!checkLineOfSight || hasLineOfSight(world, torchBlock, b))) {
                                snowLocations.add(b.getLocation());
                            }
                    }
                }
            }

            // Melting in batches über RegionScheduler (Paper-safe)
            for (Location loc : snowLocations) {
                long delay = ThreadLocalRandom.current().nextLong(Settings.minMeltingTime, Settings.maxMeltingTime);
                regionScheduler.runDelayed(plugin, loc, scheduledTask -> meltBlockIfSnow(loc.getBlock()), delay);
            }

        });
    }

    // ====================
    // Safe Melting Logic
    // ====================
    private void meltBlockIfSnow(Block block) {
        if (block == null || !block.getChunk().isLoaded()) return;
        if (!Utilities.isSnowLayer(block)) return;

        try {
            Bukkit.getPluginManager().callEvent(new BlockFadeEvent(block, block.getState()));
            block.setType(Material.AIR);
        } catch (Exception e) {
            TorchMeltExtender.getInstance().getLogger().warning("Snow melt error: " + e.getMessage());
        }
    }

    // ====================
    // Optimized Line-of-Sight check
    // ====================
    private boolean hasLineOfSight(World world, Block from, Block to) {
        if (from == null || to == null || world == null) {
            TorchMeltExtender.getInstance().getLogger().severe("Line of Sight check failed due to null parameters: from=" + from + ", to=" + to + ", world=" + world + ", Coords: from=" + (from != null ? from.getLocation() : "null") + ", to=" + (to != null ? to.getLocation() : "null"));
            return false;
        }
        Location start = from.getLocation().add(0.5, 0.9, 0.5);
        Location end = to.getLocation().add(0.5, 0.9, 0.5);

        try {
            if (!isFinite(start) || !isFinite(end)) {
                TorchMeltExtender.getInstance().getLogger().severe("Line of Sight check failed due to non-finite coordinates: start=" + start + ", end=" + end + ", Coords: from=" + (from != null ? from.getLocation() : "null") + ", to=" + (to != null ? to.getLocation() : "null"));
                return false;
            }
        } catch (Exception e) {
            TorchMeltExtender.getInstance().getLogger().severe(", Coords: from=" + from.getLocation() + ", to=" + to.getLocation());
            TorchMeltExtender.getInstance().getLogger().severe("Block types: from=" + from.getType() + ", to=" + to.getType());
            TorchMeltExtender.getInstance().getLogger().severe("Line of Sight check encountered an exception: " + e.getMessage());
            return false;
        }

        double dist = start.distance(end);
        if (dist < 0.1) return true;
        if (dist > 16) return true; // Skip LoS for far snow blocks (performance)
        Vector dir = end.toVector().subtract(start.toVector()).normalize();

        var result = world.rayTraceBlocks(start, dir, dist, FluidCollisionMode.NEVER, true);
        return result == null || result.getHitBlock() == null || result.getHitBlock().equals(to);
    }

    private boolean isFinite(Location loc) {
        return Double.isFinite(loc.getX()) && Double.isFinite(loc.getY()) && Double.isFinite(loc.getZ());
    }

    // ====================
    // Event: Weather change triggers recheck
    // ====================
    @EventHandler
    public void onWeatherChange(WeatherChangeEvent event) {
        if (!Settings.checkChunksOnWeatherChange) return;

        World world = event.getWorld();
        if (!event.toWeatherState() && world.getEnvironment() == World.Environment.NORMAL) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (Chunk chunk : Utilities.getLoadedChunks(false)) {
                    handleChunk(chunk);
                }
            }, 35L);
        }
    }

    // ====================
    // Chunk Handling (Torch metadata)
    // ====================
    private void handleChunk(Chunk chunk) {
        PersistentDataContainer container = chunk.getPersistentDataContainer();
        if (container.getKeys().isEmpty()) return;

        for (NamespacedKey key : container.getKeys()) {
            if (NAMESPACE.equals(key.getNamespace())) {
                try {
                    Location torchLoc = stringToLocation(key.getKey(), chunk);
                    meltSnowInRadiusAsync(torchLoc, Settings.meltingRadius, Settings.checkLineOfSight);
                } catch (Exception e) {
                    TorchMeltExtender.getInstance().getLogger().severe(e.getMessage());
                    TorchMeltExtender.getInstance().getLogger().warning("Failed to parse torch location key: " + key.getKey());
                }
            }
        }
    }

    private Location stringToLocation(String locationString, Chunk chunk) {
        if (locationString == null || chunk == null) {
            throw new IllegalArgumentException("Location string or chunk cannot be null.");
        }
        try {
            // Regex zum Parsen: x<number>y<number>z<number>
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("x(-?\\d+)y(-?\\d+)z(-?\\d+)");
            java.util.regex.Matcher matcher = pattern.matcher(locationString);

            if (!matcher.matches()) {
                throw new IllegalArgumentException("Invalid location string: " + locationString);
            }

            int relX = Integer.parseInt(matcher.group(1));
            int y = Integer.parseInt(matcher.group(2));
            int relZ = Integer.parseInt(matcher.group(3));

            World world = chunk.getWorld();
            int chunkX = chunk.getX() << 4; // x*16
            int chunkZ = chunk.getZ() << 4;

            int absX = chunkX + relX;
            int absZ = chunkZ + relZ;

            return new Location(world, absX, y, absZ);
        } catch (Exception e) {
            Bukkit.getLogger().warning("[TorchMeltExtender] Failed to parse torch location key: " + locationString);
            throw new IllegalArgumentException("Invalid location string: " + locationString, e);
        }
    }
}