package me.itsmcb.drusk.core.service;

import libs.dev.dejvokep.boostedyaml.block.implementation.Section;
import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.hooks.VoyageHook;
import me.itsmcb.vexelcore.bukkit.api.config.BukkitLocation;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;

public class SpawnService {

    public static final String MAIN_SPAWN_ROUTE = "spawn.location";
    public static final String FIRST_JOIN_SPAWN_ROUTE = "spawn.first-join-location";

    private static final long JOIN_SPAWN_TIMEOUT_SECONDS = 15L;

    private final Drusk instance;

    public SpawnService(@NotNull Drusk instance) {
        this.instance = instance;
    }

    /**
     * Removes legacy Bukkit Location serialization tags from config.yml before YAML loads
     * so unloaded/Voyage dimensions do not fail Location.deserialize on boot.
     */
    public static void stripLegacyLocationTags(@NotNull File configFile) {
        BukkitLocation.stripLegacyLocationTags(configFile);
    }

    public void setSpawn(boolean firstJoin, @NotNull Location location) {
        if (location.getWorld() == null) {
            return;
        }
        String route = firstJoin ? FIRST_JOIN_SPAWN_ROUTE : MAIN_SPAWN_ROUTE;
        if (!firstJoin) {
            location.getWorld().setSpawnLocation(location);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("world", location.getWorld().getName());
        data.put("world-key", location.getWorld().getKey().asString());
        data.put("x", location.getX());
        data.put("y", location.getY());
        data.put("z", location.getZ());
        data.put("yaw", location.getYaw());
        data.put("pitch", location.getPitch());

        instance.getMainConfig().get().set(route, data);
        instance.getMainConfig().save();
        instance.reloadConfig();
    }

    /**
     * Resolves the configured spawn location for an incoming player during {@code AsyncPlayerSpawnLocationEvent}.
     * Marshals config, Bukkit world, and Voyage lookups onto the main server thread while awaiting any async
     * dimension load off-thread.
     */
    public @NotNull Optional<Location> resolveJoinSpawnLocation(boolean firstJoin) {
        if (!instance.isEnabled()) {
            return Optional.empty();
        }
        if (Bukkit.isPrimaryThread()) {
            CompletableFuture<Optional<Location>> future = resolveJoinSpawnFutureOnMainThread(firstJoin);
            if (future.isDone()) {
                try {
                    return future.get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return Optional.empty();
                } catch (CancellationException e) {
                    return Optional.empty();
                } catch (ExecutionException e) {
                    instance.getLogger().log(Level.WARNING, "Failed to resolve join spawn location", e.getCause());
                    return Optional.empty();
                }
            }
            // Never block the main thread waiting on an async dimension load
            instance.getLogger().warning("Spawn world is not yet loaded on the main thread; skipping pre-spawn placement.");
            return Optional.empty();
        }

        try {
            long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(JOIN_SPAWN_TIMEOUT_SECONDS);
            Future<CompletableFuture<Optional<Location>>> mainFuture =
                    Bukkit.getScheduler().callSyncMethod(instance, () -> resolveJoinSpawnFutureOnMainThread(firstJoin));
            CompletableFuture<Optional<Location>> locationFuture = mainFuture.get(JOIN_SPAWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long remainingNanos = Math.max(0L, deadlineNanos - System.nanoTime());
            return locationFuture.get(remainingNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (TimeoutException e) {
            instance.getLogger().warning("Timed out resolving join spawn location.");
            return Optional.empty();
        } catch (CancellationException | IllegalPluginAccessException e) {
            // Expected if the plugin disables or server shuts down while resolving
            return Optional.empty();
        } catch (ExecutionException e) {
            instance.getLogger().log(Level.WARNING, "Failed to resolve join spawn location", e.getCause());
            return Optional.empty();
        }
    }

    private @NotNull CompletableFuture<Optional<Location>> resolveJoinSpawnFutureOnMainThread(boolean firstJoin) {
        if (!instance.getMainConfig().get().getBoolean("spawn.enabled", false)) {
            return CompletableFuture.completedFuture(Optional.<Location>empty());
        }
        boolean shouldTeleport = firstJoin
                ? instance.getMainConfig().get().getBoolean("events.join.spawn-teleport.on-first-join", true)
                : instance.getMainConfig().get().getBoolean("events.join.spawn-teleport.on-join", true);
        if (!shouldTeleport) {
            return CompletableFuture.completedFuture(Optional.<Location>empty());
        }

        Optional<StoredLocation> storedOpt = resolveStoredLocation(firstJoin, true);
        if (storedOpt.isEmpty()) {
            instance.getLogger().warning("Spawn location not set! Can't teleport player to spawn.");
            return CompletableFuture.completedFuture(Optional.<Location>empty());
        }

        StoredLocation stored = storedOpt.get();
        World loadedWorld = resolveLoadedWorld(stored);
        if (loadedWorld != null) {
            return CompletableFuture.completedFuture(Optional.of(stored.toLocation(loadedWorld)));
        }

        CompletableFuture<Optional<World>> voyageFuture = loadVoyageWorld(stored);
        if (voyageFuture != null) {
            return voyageFuture.thenApply(worldOpt -> {
                if (worldOpt.isEmpty()) {
                    instance.getLogger().warning("Spawn world could not be found or loaded!");
                }
                return worldOpt.map(stored::toLocation);
            });
        }

        instance.getLogger().warning("Spawn world could not be found or loaded!");
        return CompletableFuture.completedFuture(Optional.<Location>empty());
    }

    public void teleportToSpawn(@NotNull Player player,
                                boolean firstJoin,
                                boolean notifyIfMissing,
                                @Nullable String successMsg) {
        teleportToSpawn(player, firstJoin, firstJoin, notifyIfMissing, successMsg);
    }

    public void teleportToSpawn(@NotNull Player player,
                                boolean firstJoin,
                                boolean fallbackToMain,
                                boolean notifyIfMissing,
                                @Nullable String successMsg) {
        Optional<StoredLocation> storedOpt = resolveStoredLocation(firstJoin, fallbackToMain);

        if (storedOpt.isEmpty()) {
            if (notifyIfMissing) {
                TextUtils.send(player, "<red>Spawn location not yet set!</red>");
            } else {
                instance.getLogger().warning("Spawn location not set! Can't teleport player to spawn.");
            }
            return;
        }

        StoredLocation stored = storedOpt.get();
        World loadedWorld = resolveLoadedWorld(stored);
        if (loadedWorld != null) {
            player.teleportAsync(stored.toLocation(loadedWorld));
            if (successMsg != null) {
                TextUtils.send(player, successMsg);
            }
            return;
        }

        CompletableFuture<Optional<World>> voyageFuture = loadVoyageWorld(stored);
        if (voyageFuture != null) {
            voyageFuture.thenAccept(worldOpt ->
                    Bukkit.getScheduler().runTask(instance, () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        if (worldOpt.isEmpty()) {
                            if (notifyIfMissing) {
                                TextUtils.send(player, "<red>World not found! Is it loaded?</red>");
                            } else {
                                instance.getLogger().warning("Spawn world could not be found or loaded!");
                            }
                            return;
                        }
                        player.teleportAsync(stored.toLocation(worldOpt.get()));
                        if (successMsg != null) {
                            TextUtils.send(player, successMsg);
                        }
                    }));
            return;
        }

        if (notifyIfMissing) {
            TextUtils.send(player, "<red>World not found! Is it loaded?</red>");
        } else {
            instance.getLogger().warning("Spawn world could not be found or loaded!");
        }
    }

    private @NotNull Optional<StoredLocation> resolveStoredLocation(boolean firstJoin, boolean fallbackToMain) {
        String route = firstJoin ? FIRST_JOIN_SPAWN_ROUTE : MAIN_SPAWN_ROUTE;
        Optional<StoredLocation> storedOpt = readStoredLocation(route);

        if (storedOpt.isEmpty() && firstJoin && fallbackToMain) {
            instance.getLogger().warning("Spawn location for first join not set! Teleporting player to regular spawn...");
            storedOpt = readStoredLocation(MAIN_SPAWN_ROUTE);
        }

        return storedOpt;
    }

    private @Nullable CompletableFuture<Optional<World>> loadVoyageWorld(@NotNull StoredLocation stored) {
        if (!VoyageHook.isAvailable()) {
            return null;
        }
        NamespacedKey keyToLoad = stored.resolveWorldKey()
                .orElseGet(() -> VoyageHook.resolveWorldKey(stored.worldName()).orElse(null));
        if (keyToLoad == null) {
            return null;
        }
        return VoyageHook.loadWorld(keyToLoad);
    }

    private @NotNull Optional<StoredLocation> readStoredLocation(@NotNull String route) {
        Object raw = instance.getMainConfig().get().get(route);
        if (raw instanceof Location loc && loc.getWorld() != null) {
            return Optional.of(new StoredLocation(
                    loc.getWorld().getName(),
                    loc.getWorld().getKey().asString(),
                    loc.getX(),
                    loc.getY(),
                    loc.getZ(),
                    loc.getYaw(),
                    loc.getPitch()
            ));
        }

        Section section = instance.getMainConfig().get().getSection(route);
        if (section == null) {
            return Optional.empty();
        }
        String worldName = section.getString("world");
        String worldKey = section.getString("world-key");
        if ((worldName == null || worldName.isBlank()) && (worldKey == null || worldKey.isBlank())) {
            return Optional.empty();
        }
        double x = getNumber(section, "x", 0.0);
        double y = getNumber(section, "y", 64.0);
        double z = getNumber(section, "z", 0.0);
        float yaw = (float) getNumber(section, "yaw", 0.0);
        float pitch = (float) getNumber(section, "pitch", 0.0);
        return Optional.of(new StoredLocation(worldName, worldKey, x, y, z, yaw, pitch));
    }

    private @Nullable World resolveLoadedWorld(@NotNull StoredLocation stored) {
        Optional<NamespacedKey> keyOpt = stored.resolveWorldKey();
        if (keyOpt.isPresent()) {
            World byKey = Bukkit.getWorld(keyOpt.get());
            if (byKey != null) {
                return byKey;
            }
        }
        if (stored.worldName() != null && !stored.worldName().isBlank()) {
            World byName = Bukkit.getWorld(stored.worldName());
            if (byName != null) {
                return byName;
            }
            NamespacedKey parsedName = NamespacedKey.fromString(stored.worldName());
            if (parsedName != null) {
                return Bukkit.getWorld(parsedName);
            }
        }
        return null;
    }

    private static double getNumber(@NotNull Section section, @NotNull String key, double fallback) {
        Object val = section.get(key);
        if (val instanceof Number num) {
            return num.doubleValue();
        }
        if (val instanceof String str) {
            try {
                return Double.parseDouble(str);
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    private record StoredLocation(
            @Nullable String worldName,
            @Nullable String worldKey,
            double x,
            double y,
            double z,
            float yaw,
            float pitch
    ) {
        Optional<NamespacedKey> resolveWorldKey() {
            if (worldKey != null && !worldKey.isBlank()) {
                return Optional.ofNullable(NamespacedKey.fromString(worldKey));
            }
            return Optional.empty();
        }

        Location toLocation(@NotNull World world) {
            return new Location(world, x, y, z, yaw, pitch);
        }
    }
}