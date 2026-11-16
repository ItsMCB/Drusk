package me.itsmcb.drusk.core.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BackService {

    public record BackLocation(
            @NotNull NamespacedKey worldKey,
            double x,
            double y,
            double z,
            float yaw,
            float pitch
    ) {
        public @NotNull Location toLocation(@NotNull World world) {
            return new Location(world, x, y, z, yaw, pitch);
        }
    }

    private final Map<UUID, BackLocation> lastTeleportLocations = new ConcurrentHashMap<>();

    public void recordLocation(@NotNull UUID uuid, @Nullable Location location) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        lastTeleportLocations.put(uuid, new BackLocation(
                location.getWorld().getKey(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        ));
    }

    public @NotNull Optional<BackLocation> getLastLocation(@NotNull UUID uuid) {
        return Optional.ofNullable(lastTeleportLocations.get(uuid));
    }

    public @Nullable World findLoadedWorld(@NotNull NamespacedKey worldKey) {
        return Bukkit.getWorld(worldKey);
    }
}