package me.itsmcb.drusk.core.service;

import libs.dev.dejvokep.boostedyaml.block.implementation.Section;
import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.core.database.DruskDatabaseService;
import me.itsmcb.drusk.features.character.Character;
import me.itsmcb.drusk.features.character.CharacterType;
import me.itsmcb.drusk.features.skin.DruskCostume;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.cache.CachedPlayerV2;
import me.itsmcb.vexelcore.bukkit.api.cache.PlayerSkinData;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Manages character presets and active player identity state (nicknames and skins)
 * using lock-free in-memory caches backed by a serialized async SQLite writer.
 */
public class CharacterService {

    public record PlayerProfile(
            @NotNull UUID playerUuid,
            @Nullable String nickname,
            @Nullable String activeSkinValue,
            @Nullable String activeSkinSignature,
            @Nullable UUID activeCharacterId,
            long updatedAt
    ) {
        public boolean hasActiveSkin() {
            return activeSkinValue != null && !activeSkinValue.isBlank()
                    && activeSkinSignature != null && !activeSkinSignature.isBlank();
        }

        public boolean isEmpty() {
            return (nickname == null || nickname.isBlank())
                    && !hasActiveSkin()
                    && activeCharacterId == null;
        }
    }

    private final Drusk instance;
    private final DruskDatabaseService databaseService;

    private final Map<UUID, Character> characters = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();

    // Precomputed texture lookups for fast, main-thread-safe skin identification
    private final Map<String, String> costumeValueLabels = new ConcurrentHashMap<>();
    private final Map<String, String> costumeUrlLabels = new ConcurrentHashMap<>();
    private final Map<String, String> decodedSkinUrlCache = new ConcurrentHashMap<>();

    // Coalesced pending DB writes & serialized writer (Voyage pattern)
    private final Map<UUID, Character> pendingCharacterUpserts = new ConcurrentHashMap<>();
    private final Set<UUID> pendingCharacterDeletes = ConcurrentHashMap.newKeySet();
    private final Map<UUID, PlayerProfile> pendingProfileWrites = new ConcurrentHashMap<>();
    private final ExecutorService dbWriter = Executors.newSingleThreadExecutor(r -> new Thread(r, "Drusk-Character-Writer"));

    public CharacterService(@NotNull Drusk instance, @NotNull DruskDatabaseService databaseService) {
        this.instance = instance;
        this.databaseService = databaseService;
        loadAllFromDatabase();
        reloadCostumeIndex();
    }

    public void reload() {
        forceFlushPendingWrites();
        loadAllFromDatabase();
        reloadCostumeIndex();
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
            pendingCharacterDeletes.clear();
            pendingCharacterUpserts.clear();
            pendingProfileWrites.clear();
            return;
        }

        for (UUID id : List.copyOf(pendingCharacterDeletes)) {
            if (pendingCharacterDeletes.remove(id)) {
                try {
                    deleteCharacterSync(id);
                } catch (SQLException e) {
                    instance.getLogger().log(Level.SEVERE, "Failed to flush character deletion for " + id, e);
                }
            }
        }

        for (Map.Entry<UUID, Character> entry : pendingCharacterUpserts.entrySet()) {
            UUID id = entry.getKey();
            Character snapshot = pendingCharacterUpserts.get(id);
            if (snapshot != null) {
                try {
                    upsertCharacterSync(snapshot);
                } catch (SQLException e) {
                    instance.getLogger().log(Level.SEVERE, "Failed to flush character upsert for " + id, e);
                } finally {
                    pendingCharacterUpserts.remove(id, snapshot);
                }
            }
        }

        for (Map.Entry<UUID, PlayerProfile> entry : pendingProfileWrites.entrySet()) {
            UUID uuid = entry.getKey();
            PlayerProfile snapshot = pendingProfileWrites.get(uuid);
            if (snapshot != null) {
                try {
                    writeProfileSync(snapshot);
                } catch (SQLException e) {
                    instance.getLogger().log(Level.SEVERE, "Failed to flush player profile for " + uuid, e);
                } finally {
                    pendingProfileWrites.remove(uuid, snapshot);
                }
            }
        }
    }

    private void loadAllFromDatabase() {
        if (!databaseService.isActive()) {
            return;
        }
        Map<UUID, Character> loadedCharacters = new HashMap<>();
        Map<UUID, PlayerProfile> loadedProfiles = new HashMap<>();

        try (Connection conn = databaseService.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM drusk_characters;");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        UUID id = UUID.fromString(rs.getString("id"));
                        UUID creator = UUID.fromString(rs.getString("creator_uuid"));
                        String creatorName = rs.getString("creator_name");
                        String name = rs.getString("name");
                        String description = rs.getString("description");
                        String skinValue = rs.getString("skin_value");
                        String skinSignature = rs.getString("skin_signature");
                        CharacterType type = parseCharacterType(rs.getString("visibility"));
                        long createdAt = rs.getLong("created_at");
                        long updatedAt = rs.getLong("updated_at");

                        Character character = new Character(
                                id, name, description, skinValue, skinSignature,
                                type, creator, creatorName, createdAt, updatedAt
                        );
                        loadedCharacters.put(id, character);
                    } catch (Exception e) {
                        instance.getLogger().log(Level.WARNING, "Skipping malformed character row in drusk.db", e);
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM drusk_player_profiles;");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        UUID uuid = UUID.fromString(rs.getString("player_uuid"));
                        String nickname = rs.getString("nickname");
                        String skinValue = rs.getString("active_skin_value");
                        String skinSignature = rs.getString("active_skin_signature");
                        String activeCharRaw = rs.getString("active_character_id");
                        UUID activeCharId = activeCharRaw != null && !activeCharRaw.isBlank()
                                ? UUID.fromString(activeCharRaw)
                                : null;
                        long updatedAt = rs.getLong("updated_at");

                        PlayerProfile profile = new PlayerProfile(
                                uuid, nickname, skinValue, skinSignature, activeCharId, updatedAt
                        );
                        if (!profile.isEmpty()) {
                            loadedProfiles.put(uuid, profile);
                        }
                    } catch (Exception e) {
                        instance.getLogger().log(Level.WARNING, "Skipping malformed player profile row in drusk.db", e);
                    }
                }
            }
        } catch (SQLException e) {
            instance.getLogger().log(Level.SEVERE, "Failed to load characters from drusk.db", e);
            return;
        }

        // Atomic swap avoids clearing maps while async tasks (e.g. TabFeat) read them
        characters.putAll(loadedCharacters);
        characters.keySet().retainAll(loadedCharacters.keySet());
        profiles.putAll(loadedProfiles);
        profiles.keySet().retainAll(loadedProfiles.keySet());
    }

    private static @NotNull CharacterType parseCharacterType(@Nullable String raw) {
        if (raw != null) {
            for (CharacterType ct : CharacterType.values()) {
                if (ct.name().equalsIgnoreCase(raw) || ct.toString().equalsIgnoreCase(raw)) {
                    return ct;
                }
            }
        }
        return CharacterType.UNKNOWN;
    }

    public void reloadCostumeIndex() {
        costumeValueLabels.clear();
        costumeUrlLabels.clear();
        decodedSkinUrlCache.clear();

        Section category = instance.getCostumes().get().getSection("category");
        if (category == null) {
            return;
        }
        for (Object keyObj : category.getKeys()) {
            List<?> raw = category.getList(keyObj.toString());
            if (raw == null) {
                continue;
            }
            for (Object item : raw) {
                if (item instanceof DruskCostume costume && costume.getValue() != null) {
                    String label = costume.getName() + " (Costume)";
                    costumeValueLabels.putIfAbsent(costume.getValue(), label);
                    String url = resolveSkinUrlString(costume.getValue(), costume.getSignature());
                    if (!url.isEmpty()) {
                        costumeUrlLabels.putIfAbsent(url, label);
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Character queries & mutations
    // -------------------------------------------------------------------------

    public @NotNull List<Character> getAllCharacters() {
        return List.copyOf(characters.values());
    }

    public @NotNull List<Character> getCharactersByCreator(@NotNull UUID creator) {
        return characters.values().stream()
                .filter(c -> creator.equals(c.getCreator()))
                .sorted(Comparator.comparingLong(Character::getCreatedAt).reversed())
                .toList();
    }

    public @NotNull List<Character> getCommunityCharacters() {
        return characters.values().stream()
                .filter(Character::isCommunity)
                .sorted(Comparator.comparingLong(Character::getCreatedAt).reversed())
                .toList();
    }

    public @NotNull Optional<Character> findById(@NotNull UUID id) {
        return Optional.ofNullable(characters.get(id));
    }

    public @NotNull Optional<Character> findAccessibleByName(@NotNull UUID playerUuid, @NotNull String input) {
        String plainInput = Character.computePlainName(input);
        List<Character> mine = getCharactersByCreator(playerUuid);

        // 1. Prefer player's own character (exact match first, then stripped plain name)
        Optional<Character> ownExact = mine.stream()
                .filter(c -> c.getName().equalsIgnoreCase(input))
                .findFirst();
        if (ownExact.isPresent()) {
            return ownExact;
        }
        Optional<Character> ownPlain = mine.stream()
                .filter(c -> c.getPlainName().equalsIgnoreCase(plainInput))
                .findFirst();
        if (ownPlain.isPresent()) {
            return ownPlain;
        }

        // 2. Fallback to community characters (exact match first, then stripped plain name)
        List<Character> community = getCommunityCharacters();
        Optional<Character> commExact = community.stream()
                .filter(c -> c.getName().equalsIgnoreCase(input))
                .findFirst();
        if (commExact.isPresent()) {
            return commExact;
        }
        return community.stream()
                .filter(c -> c.getPlainName().equalsIgnoreCase(plainInput))
                .findFirst();
    }

    public boolean hasDuplicateName(@NotNull UUID creator, @NotNull String plainName, @Nullable UUID excludeCharacterId) {
        return characters.values().stream()
                .filter(c -> creator.equals(c.getCreator()))
                .filter(c -> excludeCharacterId == null || !excludeCharacterId.equals(c.getId()))
                .anyMatch(c -> c.getPlainName().equalsIgnoreCase(plainName));
    }

    public int getMaxSavedPerPlayer() {
        return instance.getMainConfig().get().getInt("character.max-saved-per-player", 30);
    }

    public boolean hasReachedSaveLimit(@NotNull Player player) {
        if (player.hasPermission("drusk.admin")) {
            return false;
        }
        int max = getMaxSavedPerPlayer();
        if (max <= 0) {
            return false;
        }
        return getCharactersByCreator(player.getUniqueId()).size() >= max;
    }

    public @NotNull String resolveCreatorName(@NotNull Character character) {
        String stored = character.getCreatorName();
        if (stored != null && !stored.isBlank()) {
            return stored;
        }
        String bukkitName = Bukkit.getOfflinePlayer(character.getCreator()).getName();
        return bukkitName != null && !bukkitName.isBlank() ? bukkitName : "Unknown";
    }

    public void syncCreatorName(@NotNull UUID playerUuid, @NotNull String currentName) {
        for (Character character : characters.values()) {
            if (playerUuid.equals(character.getCreator()) && !currentName.equals(character.getCreatorName())) {
                character.setCreatorName(currentName);
                queueCharacterUpsert(character);
            }
        }
    }

    public void addCharacter(@NotNull Character character) {
        characters.put(character.getId(), character);
        queueCharacterUpsert(character);
    }

    public void updateCharacter(@NotNull Character updated) {
        characters.put(updated.getId(), updated);
        queueCharacterUpsert(updated);
    }

    public void deleteCharacter(@NotNull UUID id) {
        if (characters.remove(id) != null) {
            queueCharacterDelete(id);
        }
    }

    private void queueCharacterUpsert(@NotNull Character character) {
        UUID id = character.getId();
        Character snapshot = new Character(character);
        pendingCharacterDeletes.remove(id);
        pendingCharacterUpserts.put(id, snapshot);

        if (!dbWriter.isShutdown()) {
            dbWriter.submit(() -> {
                if (pendingCharacterDeletes.contains(id)) {
                    return;
                }
                Character toWrite = pendingCharacterUpserts.get(id);
                if (toWrite != null) {
                    try {
                        upsertCharacterSync(toWrite);
                    } catch (SQLException e) {
                        instance.getLogger().log(Level.SEVERE, "Failed async character save for " + id, e);
                    } finally {
                        pendingCharacterUpserts.remove(id, toWrite);
                    }
                }
            });
        }
    }

    private void queueCharacterDelete(@NotNull UUID id) {
        pendingCharacterUpserts.remove(id);
        pendingCharacterDeletes.add(id);

        if (!dbWriter.isShutdown()) {
            dbWriter.submit(() -> {
                if (pendingCharacterDeletes.remove(id)) {
                    try {
                        deleteCharacterSync(id);
                    } catch (SQLException e) {
                        instance.getLogger().log(Level.SEVERE, "Failed async character delete for " + id, e);
                    }
                }
            });
        }
    }

    private synchronized void upsertCharacterSync(@NotNull Character character) throws SQLException {
        if (!databaseService.isActive()) {
            return;
        }
        String sql = """
            INSERT INTO drusk_characters (
                id, creator_uuid, creator_name, name, plain_name, description,
                skin_value, skin_signature, visibility, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                creator_name = excluded.creator_name,
                name = excluded.name,
                plain_name = excluded.plain_name,
                description = excluded.description,
                skin_value = excluded.skin_value,
                skin_signature = excluded.skin_signature,
                visibility = excluded.visibility,
                updated_at = excluded.updated_at;
        """;

        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, character.getId().toString());
            ps.setString(2, character.getCreator().toString());
            ps.setString(3, character.getCreatorName());
            ps.setString(4, character.getName());
            ps.setString(5, character.getPlainName());
            ps.setString(6, character.getDescription());
            ps.setString(7, character.getSkinValue());
            ps.setString(8, character.getSkinSignature());
            ps.setString(9, character.getCharacterType().name());
            ps.setLong(10, character.getCreatedAt());
            ps.setLong(11, character.getUpdatedAt());
            ps.executeUpdate();
        }
    }

    private synchronized void deleteCharacterSync(@NotNull UUID id) throws SQLException {
        if (!databaseService.isActive()) {
            return;
        }
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM drusk_characters WHERE id = ?;")) {
            ps.setString(1, id.toString());
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // Player active identity profile (nickname + active skin)
    // -------------------------------------------------------------------------

    public @NotNull Optional<PlayerProfile> getPlayerProfile(@NotNull UUID playerUuid) {
        return Optional.ofNullable(profiles.get(playerUuid));
    }

    public void setProfileNickname(@NotNull UUID playerUuid, @Nullable String nickname, @Nullable UUID activeCharacterId) {
        String cleanNick = (nickname != null && !nickname.isBlank()) ? nickname : null;
        PlayerProfile updated = profiles.compute(playerUuid, (uuid, existing) -> {
            long now = System.currentTimeMillis();
            if (existing == null) {
                return new PlayerProfile(uuid, cleanNick, null, null, activeCharacterId, now);
            }
            return new PlayerProfile(uuid, cleanNick, existing.activeSkinValue(), existing.activeSkinSignature(), activeCharacterId, now);
        });
        cleanupAndQueueProfile(playerUuid, updated);
    }

    public void saveActiveSkin(@NotNull UUID playerUuid, @Nullable String value, @Nullable String signature) {
        saveActiveSkin(playerUuid, value, signature, null);
    }

    public void saveActiveSkin(@NotNull UUID playerUuid,
                               @Nullable String value,
                               @Nullable String signature,
                               @Nullable UUID activeCharacterId) {
        boolean valid = value != null && !value.isBlank() && signature != null && !signature.isBlank();
        String cleanValue = valid ? value : null;
        String cleanSig = valid ? signature : null;

        PlayerProfile updated = profiles.compute(playerUuid, (uuid, existing) -> {
            long now = System.currentTimeMillis();
            if (existing == null) {
                return new PlayerProfile(uuid, null, cleanValue, cleanSig, activeCharacterId, now);
            }
            return new PlayerProfile(uuid, existing.nickname(), cleanValue, cleanSig, activeCharacterId, now);
        });
        cleanupAndQueueProfile(playerUuid, updated);
    }

    public void clearActiveSkin(@NotNull UUID playerUuid) {
        saveActiveSkin(playerUuid, null, null, null);
    }

    public void clearPlayerProfile(@NotNull UUID playerUuid) {
        profiles.remove(playerUuid);
        PlayerProfile empty = new PlayerProfile(playerUuid, null, null, null, null, System.currentTimeMillis());
        queueProfileWrite(empty);
    }

    private void cleanupAndQueueProfile(@NotNull UUID playerUuid, @NotNull PlayerProfile updated) {
        if (updated.isEmpty()) {
            profiles.remove(playerUuid, updated);
        }
        queueProfileWrite(updated);
    }

    private void queueProfileWrite(@NotNull PlayerProfile snapshot) {
        UUID uuid = snapshot.playerUuid();
        pendingProfileWrites.put(uuid, snapshot);

        if (!dbWriter.isShutdown()) {
            dbWriter.submit(() -> {
                PlayerProfile toWrite = pendingProfileWrites.get(uuid);
                if (toWrite != null) {
                    try {
                        writeProfileSync(toWrite);
                    } catch (SQLException e) {
                        instance.getLogger().log(Level.SEVERE, "Failed async profile save for " + uuid, e);
                    } finally {
                        pendingProfileWrites.remove(uuid, toWrite);
                    }
                }
            });
        }
    }

    private synchronized void writeProfileSync(@NotNull PlayerProfile profile) throws SQLException {
        if (!databaseService.isActive()) {
            return;
        }
        if (profile.isEmpty()) {
            try (Connection conn = databaseService.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM drusk_player_profiles WHERE player_uuid = ?;")) {
                ps.setString(1, profile.playerUuid().toString());
                ps.executeUpdate();
            }
            return;
        }

        String sql = """
            INSERT INTO drusk_player_profiles (
                player_uuid, nickname, active_skin_value, active_skin_signature, active_character_id, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(player_uuid) DO UPDATE SET
                nickname = excluded.nickname,
                active_skin_value = excluded.active_skin_value,
                active_skin_signature = excluded.active_skin_signature,
                active_character_id = excluded.active_character_id,
                updated_at = excluded.updated_at;
        """;

        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, profile.playerUuid().toString());
            ps.setString(2, profile.nickname());
            ps.setString(3, profile.activeSkinValue());
            ps.setString(4, profile.activeSkinSignature());
            ps.setString(5, profile.activeCharacterId() != null ? profile.activeCharacterId().toString() : null);
            ps.setLong(6, profile.updatedAt());
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // Permissions & high-level character actions
    // -------------------------------------------------------------------------

    /**
     * Allows browsing skin packs and using skin copy/customization tools.
     */
    public boolean canUseSkinEditor(@NotNull Player player) {
        return player.hasPermission("drusk.skin") || player.hasPermission("drusk.admin");
    }

    /**
     * Allows applying skins stored in saved/community character presets.
     */
    public boolean canUseCharacterSkins(@NotNull Player player) {
        return player.hasPermission("drusk.character.skin")
                || player.hasPermission("drusk.skin")
                || player.hasPermission("drusk.admin");
    }

    public void saveCurrentAsCharacter(@NotNull Player player,
                                       @NotNull String rawName,
                                       @Nullable String description,
                                       boolean publish,
                                       @Nullable Consumer<Character> onSuccess,
                                       @Nullable Consumer<String> onError) {
        String sanitizedName = NicknameService.sanitizeForPermissions(player, rawName);
        if (!NicknameService.isValidNickname(sanitizedName)) {
            notifyError(player, onError, "Character name must be 1-25 visible characters!");
            return;
        }
        if (!player.hasPermission("drusk.admin") && NicknameService.isImpersonating(player, sanitizedName)) {
            notifyError(player, onError, "You cannot name a character after another player's username!");
            return;
        }
        if (hasReachedSaveLimit(player)) {
            notifyError(player, onError, "You have reached the maximum of " + getMaxSavedPerPlayer() + " saved characters!");
            return;
        }
        String plainName = Character.computePlainName(sanitizedName);
        if (hasDuplicateName(player.getUniqueId(), plainName, null)) {
            notifyError(player, onError, "You already have a saved character named \"" + plainName + "\"!");
            return;
        }

        CharacterType type = publish ? CharacterType.COMMUNITY : CharacterType.PRIVATE;
        String cleanDesc = (description != null && !description.isBlank()) ? description.trim() : null;
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);

        if (textureAndSig[0] != null && textureAndSig[1] != null) {
            long now = System.currentTimeMillis();
            Character character = new Character(
                    UUID.randomUUID(), sanitizedName, cleanDesc,
                    textureAndSig[0], textureAndSig[1],
                    type, player.getUniqueId(), player.getName(), now, now
            );
            addCharacter(character);
            TextUtils.send(player,
                    "<green>Saved character <dark_aqua><name></dark_aqua> (<visibility>)!</green>",
                    Placeholder.unparsed("name", sanitizedName),
                    Placeholder.unparsed("visibility", type.toString()));
            if (onSuccess != null) {
                onSuccess.accept(character);
            }
            return;
        }

        // Fallback to CacheManagerV2 if profile properties aren't currently populated
        VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(player.getUniqueId())
                .thenAccept(cp -> Bukkit.getScheduler().runTask(instance, () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    String tex = cp.getPlayerSkinData().getTexture();
                    String sig = cp.getPlayerSkinData().getSignature();
                    long now = System.currentTimeMillis();
                    Character character = new Character(
                            UUID.randomUUID(), sanitizedName, cleanDesc,
                            tex, sig,
                            type, player.getUniqueId(), player.getName(), now, now
                    );
                    addCharacter(character);
                    TextUtils.send(player,
                            "<green>Saved character <dark_aqua><name></dark_aqua> (<visibility>)!</green>",
                            Placeholder.unparsed("name", sanitizedName),
                            Placeholder.unparsed("visibility", type.toString()));
                    if (onSuccess != null) {
                        onSuccess.accept(character);
                    }
                }))
                .exceptionally(ex -> {
                    Bukkit.getScheduler().runTask(instance, () -> {
                        if (player.isOnline()) {
                            notifyError(player, onError, "Could not capture skin textures for this character.");
                        }
                    });
                    return null;
                });
    }

    public void updateCharacterSkinToCurrent(@NotNull Player player,
                                             @NotNull Character character,
                                             @Nullable Runnable onSuccess,
                                             @Nullable Consumer<String> onError) {
        String[] vs = PlayerUtils.getValueAndSignature(player);
        if (vs[0] != null && vs[1] != null) {
            character.setSkin(vs[0], vs[1]);
            updateCharacter(character);
            TextUtils.send(player, "<green>Updated saved skin for <dark_aqua><name></dark_aqua>!</green>",
                    Placeholder.unparsed("name", character.getName()));
            if (onSuccess != null) {
                onSuccess.run();
            }
            return;
        }

        VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(player.getUniqueId())
                .thenAccept(cp -> Bukkit.getScheduler().runTask(instance, () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    String tex = cp.getPlayerSkinData().getTexture();
                    String sig = cp.getPlayerSkinData().getSignature();
                    if (tex == null || sig == null) {
                        notifyError(player, onError, "Could not capture your current skin texture.");
                        return;
                    }
                    character.setSkin(tex, sig);
                    updateCharacter(character);
                    TextUtils.send(player, "<green>Updated saved skin for <dark_aqua><name></dark_aqua>!</green>",
                            Placeholder.unparsed("name", character.getName()));
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                }))
                .exceptionally(ex -> {
                    Bukkit.getScheduler().runTask(instance, () -> {
                        if (player.isOnline()) {
                            notifyError(player, onError, "Could not capture your current skin texture.");
                        }
                    });
                    return null;
                });
    }

    public @Nullable Character saveCopyOfCharacter(@NotNull Player player, @NotNull Character source) {
        if (hasReachedSaveLimit(player)) {
            TextUtils.send(player, "<red>You have reached the maximum of <max> saved characters!</red>",
                    Placeholder.unparsed("max", String.valueOf(getMaxSavedPerPlayer())));
            return null;
        }

        String sanitized = NicknameService.sanitizeForPermissions(player, source.getName());
        if (!NicknameService.isValidNickname(sanitized)) {
            sanitized = "Copy";
        }
        String finalName = makeUniqueCopyName(player.getUniqueId(), sanitized);
        if (!player.hasPermission("drusk.admin") && NicknameService.isImpersonating(player, finalName)) {
            TextUtils.send(player, "<red>Cannot copy a character whose name matches another player's username.</red>");
            return null;
        }

        long now = System.currentTimeMillis();
        Character copy = new Character(
                UUID.randomUUID(),
                finalName,
                source.getDescription(),
                source.getSkinValue(),
                source.getSkinSignature(),
                CharacterType.PRIVATE,
                player.getUniqueId(),
                player.getName(),
                now,
                now
        );
        addCharacter(copy);
        TextUtils.send(player, "<green>Saved a copy as <dark_aqua><name></dark_aqua> to Your Characters!</green>",
                Placeholder.unparsed("name", finalName));
        return copy;
    }

    private @NotNull String makeUniqueCopyName(@NotNull UUID creator, @NotNull String baseFormattedName) {
        String plainBase = Character.computePlainName(baseFormattedName);
        if (!hasDuplicateName(creator, plainBase, null)) {
            return baseFormattedName;
        }
        for (int i = 2; i <= 99; i++) {
            String suffix = " (" + i + ")";
            String candidatePlain = trimPlainToLength(plainBase, 25 - suffix.length()) + suffix;
            if (!hasDuplicateName(creator, candidatePlain, null)) {
                return candidatePlain;
            }
        }
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static @NotNull String trimPlainToLength(@NotNull String input, int maxLen) {
        if (maxLen <= 0) {
            return "";
        }
        return input.length() <= maxLen ? input : input.substring(0, maxLen).trim();
    }

    public boolean equipCharacter(@NotNull Player player, @NotNull Character character) {
        String rawName = character.getName();
        String sanitizedNick = NicknameService.sanitizeForPermissions(player, rawName);

        // Validate nickname BEFORE mutating skin or profile so equips never half-apply
        if (!NicknameService.isValidNickname(sanitizedNick)) {
            TextUtils.send(player, "<red>This character's name is invalid and cannot be equipped.</red>");
            return false;
        }
        if (!player.hasPermission("drusk.admin") && NicknameService.isImpersonating(player, sanitizedNick)) {
            TextUtils.send(player, "<red>You cannot equip a character whose name matches another player's username.</red>");
            return false;
        }

        boolean skinApplied = false;
        boolean skippedSkinForPerm = false;
        if (character.hasValidSkin()) {
            if (canUseCharacterSkins(player)) {
                String value = character.getSkinValue();
                String sig = character.getSkinSignature();
                PlayerUtils.setSkin(player, value, sig);
                saveActiveSkin(player.getUniqueId(), value, sig, character.getId());
                skinApplied = true;
            } else {
                skippedSkinForPerm = true;
            }
        }

        instance.getContext().getNicknameService().setNickname(player.getUniqueId(), sanitizedNick, character.getId());

        if (skippedSkinForPerm) {
            TextUtils.send(player,
                    "<green>Equipped character name <dark_aqua><name></dark_aqua>!</green> <gray>(Skin unchanged — requires permission.)</gray>",
                    Placeholder.unparsed("name", sanitizedNick));
        } else if (skinApplied || !character.hasValidSkin()) {
            TextUtils.send(player,
                    "<green>Equipped character <dark_aqua><name></dark_aqua>!</green>",
                    Placeholder.unparsed("name", sanitizedNick));
        }
        return true;
    }

    public boolean equipCharacterSkinOnly(@NotNull Player player, @NotNull Character character) {
        if (!canUseCharacterSkins(player)) {
            TextUtils.send(player, "<red>You don't have permission to apply character skins.</red>");
            return false;
        }
        if (!character.hasValidSkin()) {
            TextUtils.send(player, "<red>This character does not have valid skin texture data.</red>");
            return false;
        }
        String value = character.getSkinValue();
        String sig = character.getSkinSignature();
        PlayerUtils.setSkin(player, value, sig);
        saveActiveSkin(player.getUniqueId(), value, sig, null);
        TextUtils.send(player, "<green>Equipped skin of character <dark_aqua><name></dark_aqua>!</green>",
                Placeholder.unparsed("name", character.getName()));
        return true;
    }

    public void resetCharacter(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        boolean hadActiveSkin = getPlayerProfile(uuid).map(PlayerProfile::hasActiveSkin).orElse(false);

        clearPlayerProfile(uuid);
        instance.getContext().getNicknameService().applyDisplayName(player);

        if (hadActiveSkin || canUseCharacterSkins(player)) {
            PlayerUtils.setRealSkin(player, player, instance);
        }
        TextUtils.send(player, "<green>Reset your character customization.</green>");
    }

    private static void notifyError(@NotNull Player player, @Nullable Consumer<String> onError, @NotNull String message) {
        if (onError != null) {
            onError.accept(message);
        } else {
            TextUtils.send(player, "<red><msg></red>", Placeholder.unparsed("msg", message));
        }
    }

    // -------------------------------------------------------------------------
    // Skin identification
    // -------------------------------------------------------------------------

    /**
     * Identifies what skin the player is currently wearing by checking:
     * 1. Their own saved characters
     * 2. Published community characters (never leaks other players' private characters)
     * 3. Built-in costumes (precomputed index)
     * 4. Own default / online players / already-cached Mojang players
     */
    public @NotNull String identifySkinLabel(@NotNull Player player) {
        URL currentUrl = player.getPlayerProfile().getTextures().getSkin();
        String currentUrlStr = currentUrl != null ? currentUrl.toString() : null;
        String currentValue = null;
        for (var prop : player.getPlayerProfile().getProperties()) {
            if (prop.getName().equals("textures")) {
                currentValue = prop.getValue();
                break;
            }
        }
        if (currentValue == null && currentUrlStr == null) {
            return "Default";
        }

        // 1. Player's own saved characters
        for (Character character : getCharactersByCreator(player.getUniqueId())) {
            if (matchesTexture(currentUrlStr, currentValue, character.getSkinValue(), character.getSkinSignature())) {
                return character.getName() + "&r (Character)";
            }
        }

        // 2. Community characters
        for (Character character : getCommunityCharacters()) {
            if (matchesTexture(currentUrlStr, currentValue, character.getSkinValue(), character.getSkinSignature())) {
                return character.getName() + "&r (Community)";
            }
        }

        // 3. Precomputed built-in / saved costumes
        if (currentValue != null) {
            String byValue = costumeValueLabels.get(currentValue);
            if (byValue != null) {
                return byValue;
            }
        }
        if (currentUrlStr != null) {
            String byUrl = costumeUrlLabels.get(currentUrlStr);
            if (byUrl != null) {
                return byUrl;
            }
        }

        // 4. Own cached Mojang profile first (to identify "Default")
        var selfFuture = VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(player.getUniqueId());
        if (selfFuture.isDone() && !selfFuture.isCompletedExceptionally()) {
            CachedPlayerV2 selfCp = selfFuture.join();
            if (selfCp != null && matchesTexture(currentUrlStr, currentValue,
                    selfCp.getPlayerSkinData().getTexture(), selfCp.getPlayerSkinData().getSignature())) {
                return selfCp.getUsername() + " (Default)";
            }
        }

        // 5. Online players' current profiles (zero cache I/O)
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(player.getUniqueId())) {
                continue;
            }
            for (var prop : online.getPlayerProfile().getProperties()) {
                if (prop.getName().equals("textures")
                        && matchesTexture(currentUrlStr, currentValue, prop.getValue(), prop.getSignature())) {
                    return online.getName() + " (Player)";
                }
            }
        }

        // 6. Other cached players already in memory
        for (String name : VexelCoreBukkitAPI.getCacheManager().getAllPlayerUsernames()) {
            var future = VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(name);
            if (future.isDone() && !future.isCompletedExceptionally()) {
                CachedPlayerV2 cp = future.join();
                if (cp != null && matchesTexture(currentUrlStr, currentValue,
                        cp.getPlayerSkinData().getTexture(), cp.getPlayerSkinData().getSignature())) {
                    if (cp.getUUID().equals(player.getUniqueId())) {
                        return cp.getUsername() + " (Default)";
                    }
                    return cp.getUsername() + " (Player)";
                }
            }
        }

        return "Custom";
    }

    private boolean matchesTexture(@Nullable String currentUrlStr,
                                   @Nullable String currentValue,
                                   @Nullable String candidateValue,
                                   @Nullable String candidateSignature) {
        if (candidateValue == null || candidateValue.isBlank()) {
            return false;
        }
        if (Objects.equals(currentValue, candidateValue)) {
            return true;
        }
        if (currentUrlStr != null) {
            String candidateUrl = resolveSkinUrlString(candidateValue, candidateSignature);
            return !candidateUrl.isEmpty() && Objects.equals(currentUrlStr, candidateUrl);
        }
        return false;
    }

    private @NotNull String resolveSkinUrlString(@NotNull String value, @Nullable String signature) {
        return decodedSkinUrlCache.computeIfAbsent(value, v -> {
            try {
                URL url = new PlayerSkinData(v, signature).getSkinUrl();
                return url != null ? url.toString() : "";
            } catch (Exception ignored) {
                return "";
            }
        });
    }
}