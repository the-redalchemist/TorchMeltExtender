# TorchMeltExtender Plugin

A Spigot/Paper plugin (API 1.21) that extends the snow melting radius of torches in snowy biomes.

## How it works

When a **Torch** or **Wall Torch** is placed in a snowy biome, the plugin:
1. Stores the torch location persistently using `CustomBlockData` (NBT per block/chunk).
2. Scans a **spherical radius** around the torch for snow layers (`SNOW`).
3. Schedules each found snow block to melt after a random delay.
4. Optionally checks **line of sight** between the torch and each snow block (ray trace, skipped for blocks > 16 blocks away for performance).

When **rain stops**, all loaded chunks near online players (up to view distance 7) are scanned for stored torch locations and the melting logic is triggered again.

> ⚠️ Only works in the Overworld (`world`) and only in **snowy biomes** (see biome config below).  
> ⚠️ Only **regular torches** and **wall torches** are supported – not soul torches or other light sources.

## Features

- Configurable **spherical** melting radius (default: 4 blocks)
- Optional line-of-sight check (ray trace) so snow behind walls is not melted
- Randomised per-block melt delay for a natural look
- On weather-clear: re-scans all loaded chunks for tracked torches
- Persistent torch tracking via chunk NBT (survives server restarts)
- Biome-aware: configurable always-snowy biomes and height-restricted biomes

## Commands

This plugin has **no commands**. All configuration is done via `config.yml`.

## Configuration (`config.yml`)

### Snow Melting Settings
| Key | Default | Description |
|-----|---------|-------------|
| `useCustomMeltingRadius` | `true` | Enable/disable the entire custom melting logic |
| `meltingRadius` | `4` | Spherical radius in blocks around a torch |
| `checkLineOfSight` | `true` | Skip snow blocks that have no clear line of sight to the torch (max. 16 blocks, ray trace) |

### Melting Timing
| Key | Default | Description |
|-----|---------|-------------|
| `minMeltingTime` | `40` | Minimum delay before a snow block melts (ticks, 20 ticks = 1 s) |
| `maxMeltingTime` | `120` | Maximum delay before a snow block melts (ticks) |

### Performance Settings
| Key | Default | Description |
|-----|---------|-------------|
| `checkChunksOnWeatherChange` | `true` | Re-scan all loaded chunks when rain stops. Can cause lag with many players/chunks. Only the world named `world` is scanned. |

### Biome Configuration
| Section | Description |
|---------|-------------|
| `snowy_biomes.always_snowy` | Biomes that always count as snowy (list of biome names) |
| `snowy_biomes.height_restricted` | Biomes that only count as snowy above a certain Y level (`BIOME_NAME: <minY>`) |

**Default always-snowy biomes:** `SNOWY_PLAINS`, `SNOWY_SLOPES`, `SNOWY_BEACH`, `SNOWY_TAIGA`, `ICE_SPIKES`, `FROZEN_PEAKS`, `JAGGED_PEAKS`, `FROZEN_OCEAN`, `FROZEN_RIVER`, `GROVE`, `DEEP_FROZEN_OCEAN`

**Default height-restricted biomes:**

| Biome | Min Y |
|-------|-------|
| `WINDSWEPT_HILLS` | 113 |
| `WINDSWEPT_GRAVELLY_HILLS` | 113 |
| `WINDSWEPT_FOREST` | 113 |
| `STONY_SHORE` | 113 |
| `TAIGA` | 153 |
| `OLD_GROWTH_SPRUCE_TAIGA` | 153 |
| `OLD_GROWTH_PINE_TAIGA` | 193 |

## Requirements

- Paper 1.21+
- [CustomBlockData](https://github.com/JEFF-Media-GbR/CustomBlockData) (shaded into the jar)
