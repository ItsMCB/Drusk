package me.itsmcb.drusk.core.service;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.core.database.DruskDatabaseService;
import me.itsmcb.drusk.features.firework.CustomFirework;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Manages custom firework presets using lock-free in-memory caches
 * backed by a serialized async SQLite writer.
 */
public class FireworkService {

    private final Drusk instance;
    private final DruskDatabaseService databaseService;

    private final Map<UUID, CustomFirework> fireworks = new ConcurrentHashMap<>();
    private final Map<UUID, CustomFirework> pendingUpserts = new ConcurrentHashMap<>();
    private final Set<UUID> pendingDeletes = ConcurrentHashMap.newKeySet();
    private final ExecutorService dbWriter = Executors.newSingleThreadExecutor(r -> new Thread(r, "Drusk-Firework-Writer"));

    public FireworkService(@NotNull Drusk instance, @NotNull DruskDatabaseService databaseService) {
        this.instance = instance;
        this.databaseService = databaseService;
        loadAllFromDatabase();
    }

    public void reload() {
        forceFlushPendingWrites();
        loadAllFromDatabase();
    }

    public void shutdown() {
        dbWriter.shutdown();
        try {
            if (!dbWriter.awaitTermination(5, TimeUnit.SECONDS)) {
                forceFlushPendingWrites();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        forceFlushPendingWrites();
    }

    public void forceFlushPendingWrites() {
        if (!databaseService.isActive()) {
            pendingDeletes.clear();
            pendingUpserts.clear();
            return;
        }

        for (UUID id : List.copyOf(pendingDeletes)) {
            if (pendingDeletes.remove(id)) {
                try {
                    deleteFireworkSync(id);
                } catch (SQLException e) {
                    instance.getLogger().log(Level.SEVERE, "Failed to flush firework deletion for " + id, e);
                }
            }
        }

        for (Map.Entry<UUID, CustomFirework> entry : pendingUpserts.entrySet()) {
            UUID id = entry.getKey();
            CustomFirework snapshot = pendingUpserts.get(id);
            if (snapshot != null) {
                try {
                    upsertFireworkSync(snapshot);
                } catch (SQLException e) {
                    instance.getLogger().log(Level.SEVERE, "Failed to flush firework upsert for " + id, e);
                } finally {
                    pendingUpserts.remove(id, snapshot);
                }
            }
        }
    }

    private void loadAllFromDatabase() {
        if (!databaseService.isActive()) {
            return;
        }
        Map<UUID, CustomFirework> loaded = new HashMap<>();

        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM drusk_fireworks;");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID id = UUID.fromString(rs.getString("id"));
                    UUID creator = UUID.fromString(rs.getString("creator_uuid"));
                    String creatorName = rs.getString("creator_name");
                    String name = rs.getString("name");
                    boolean isPrivate = rs.getInt("is_private") == 1;
                    ItemStack item = CustomFirework.deserializeItem(rs.getString("item_base64"));
                    if (item == null) {
                        continue;
                    }
                    long createdAt = rs.getLong("created_at");
                    long updatedAt = rs.getLong("updated_at");

                    loaded.put(id, new CustomFirework(id, item, creator, creatorName, isPrivate, name, createdAt, updatedAt));
                } catch (Exception e) {
                    instance.getLogger().log(Level.WARNING, "Skipping malformed firework row in drusk.db", e);
                }
            }
        } catch (SQLException e) {
            instance.getLogger().log(Level.SEVERE, "Failed to load fireworks from drusk.db", e);
            return;
        }

        fireworks.putAll(loaded);
        fireworks.keySet().retainAll(loaded.keySet());
    }

    public @NotNull List<CustomFirework> getAllSavedFireworks() {
        return fireworks.values().stream()
                .sorted(Comparator.comparingLong(CustomFirework::getCreatedAt).reversed())
                .toList();
    }

    public @NotNull List<CustomFirework> getAllSavedFireworksFrom(@NotNull UUID uuid) {
        return fireworks.values().stream()
                .filter(fw -> uuid.equals(fw.getCreator()))
                .sorted(Comparator.comparingLong(CustomFirework::getCreatedAt).reversed())
                .toList();
    }

    public @NotNull List<CustomFirework> getAllPublicFireworks() {
        return fireworks.values().stream()
                .filter(fw -> !fw.isPrivate())
                .sorted(Comparator.comparingLong(CustomFirework::getCreatedAt).reversed())
                .toList();
    }

    public @NotNull Optional<CustomFirework> findById(@NotNull UUID id) {
        return Optional.ofNullable(fireworks.get(id));
    }

    public int getMaxSavedPerPlayer() {
        return instance.getMainConfig().get().getInt("firework.max-saved-per-player", 30);
    }

    public boolean hasReachedSaveLimit(@NotNull Player player) {
        if (player.hasPermission("drusk.admin")) {
            return false;
        }
        int max = getMaxSavedPerPlayer();
        if (max <= 0) {
            return false;
        }
        return getAllSavedFireworksFrom(player.getUniqueId()).size() >= max;
    }

    public @NotNull String resolveCreatorName(@NotNull CustomFirework firework) {
        String stored = firework.getCreatorName();
        if (stored != null && !stored.isBlank()) {
            return stored;
        }
        String bukkitName = Bukkit.getOfflinePlayer(firework.getCreator()).getName();
        return bukkitName != null && !bukkitName.isBlank() ? bukkitName : "Unknown";
    }

    public void syncCreatorName(@NotNull UUID playerUuid, @NotNull String currentName) {
        for (CustomFirework fw : fireworks.values()) {
            if (playerUuid.equals(fw.getCreator()) && !currentName.equals(fw.getCreatorName())) {
                fw.setCreatorName(currentName);
                queueUpsert(fw);
            }
        }
    }

    public @NotNull CustomFirework saveNewFirework(@NotNull Player creator, @NotNull ItemStack rocket) {
        long now = System.currentTimeMillis();
        CustomFirework fw = new CustomFirework(
                UUID.randomUUID(),
                rocket,
                creator.getUniqueId(),
                creator.getName(),
                true,
                null,
                now,
                now
        );
        addSavedFirework(fw);
        return fw;
    }

    public void addSavedFirework(@NotNull CustomFirework firework) {
        fireworks.put(firework.getId(), firework);
        queueUpsert(firework);
    }

    public void updateSavedFirework(@NotNull CustomFirework updated) {
        fireworks.put(updated.getId(), updated);
        queueUpsert(updated);
    }

    public void deleteSavedFirework(@NotNull UUID id) {
        if (fireworks.remove(id) != null) {
            queueDelete(id);
        }
    }

    private void queueUpsert(@NotNull CustomFirework firework) {
        UUID id = firework.getId();
        CustomFirework snapshot = new CustomFirework(firework);
        pendingDeletes.remove(id);
        pendingUpserts.put(id, snapshot);

        if (!dbWriter.isShutdown()) {
            dbWriter.submit(() -> {
                if (pendingDeletes.contains(id)) {
                    return;
                }
                CustomFirework toWrite = pendingUpserts.get(id);
                if (toWrite != null) {
                    try {
                        upsertFireworkSync(toWrite);
                    } catch (SQLException e) {
                        instance.getLogger().log(Level.SEVERE, "Failed async firework save for " + id, e);
                    } finally {
                        pendingUpserts.remove(id, toWrite);
                    }
                }
            });
        }
    }

    private void queueDelete(@NotNull UUID id) {
        pendingUpserts.remove(id);
        pendingDeletes.add(id);

        if (!dbWriter.isShutdown()) {
            dbWriter.submit(() -> {
                if (pendingDeletes.remove(id)) {
                    try {
                        deleteFireworkSync(id);
                    } catch (SQLException e) {
                        instance.getLogger().log(Level.SEVERE, "Failed async firework delete for " + id, e);
                    }
                }
            });
        }
    }

    private synchronized void upsertFireworkSync(@NotNull CustomFirework firework) throws SQLException {
        if (!databaseService.isActive()) {
            return;
        }
        String sql = """
            INSERT INTO drusk_fireworks (
                id, creator_uuid, creator_name, name, is_private, item_base64, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                creator_name = excluded.creator_name,
                name = excluded.name,
                is_private = excluded.is_private,
                item_base64 = excluded.item_base64,
                updated_at = excluded.updated_at;
        """;

        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, firework.getId().toString());
            ps.setString(2, firework.getCreator().toString());
            ps.setString(3, firework.getCreatorName());
            ps.setString(4, firework.getName());
            ps.setInt(5, firework.isPrivate() ? 1 : 0);
            ps.setString(6, CustomFirework.serializeItem(firework.getItem()));
            ps.setLong(7, firework.getCreatedAt());
            ps.setLong(8, firework.getUpdatedAt());
            ps.executeUpdate();
        }
    }

    private synchronized void deleteFireworkSync(@NotNull UUID id) throws SQLException {
        if (!databaseService.isActive()) {
            return;
        }
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM drusk_fireworks WHERE id = ?;")) {
            ps.setString(1, id.toString());
            ps.executeUpdate();
        }
    }
}