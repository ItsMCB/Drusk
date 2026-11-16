package me.itsmcb.drusk.core.service;

import libs.dev.dejvokep.boostedyaml.block.implementation.Section;
import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.features.character.Character;
import me.itsmcb.drusk.features.character.CharacterSkin;
import me.itsmcb.drusk.features.character.CharacterType;
import me.itsmcb.drusk.features.skin.DruskCostume;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.cache.CachedPlayerV2;
import me.itsmcb.vexelcore.bukkit.api.cache.PlayerSkinData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class CharacterService {

    public static final String CHARACTERS_ROUTE = "characters";
    public static final String ACTIVE_SKINS_ROUTE = "active-skins";

    private final Drusk instance;

    public CharacterService(@NotNull Drusk instance) {
        this.instance = instance;
    }

    public @NotNull List<Character> getAllCharacters() {
        List<?> raw = instance.getCharacters().get().getList(CHARACTERS_ROUTE);
        List<Character> characters = new ArrayList<>();
        if (raw == null) {
            return characters;
        }
        for (Object obj : raw) {
            if (obj instanceof Character c) {
                characters.add(c);
            }
        }
        return characters;
    }

    public @NotNull List<Character> getCharactersByCreator(@NotNull UUID creator) {
        return getAllCharacters().stream()
                .filter(c -> creator.equals(c.getCreator()))
                .toList();
    }

    public @NotNull List<Character> getCommunityCharacters() {
        return getAllCharacters().stream()
                .filter(c -> c.getCharacterType() == CharacterType.COMMUNITY)
                .toList();
    }

    public @NotNull Optional<Character> findById(@NotNull UUID id) {
        return getAllCharacters().stream()
                .filter(c -> id.equals(c.getId()))
                .findFirst();
    }

    public @NotNull Optional<Character> findAccessibleByName(@NotNull UUID playerUuid, @NotNull String name) {
        // Prefer player's own character first, then community characters
        Optional<Character> own = getCharactersByCreator(playerUuid).stream()
                .filter(c -> c.getName() != null && c.getName().equalsIgnoreCase(name))
                .findFirst();
        if (own.isPresent()) {
            return own;
        }
        return getCommunityCharacters().stream()
                .filter(c -> c.getName() != null && c.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public void addCharacter(@NotNull Character character) {
        List<Character> all = getAllCharacters();
        all.add(character);
        saveAll(all);
    }

    public void updateCharacter(@NotNull Character updated) {
        List<Character> all = getAllCharacters();
        all.removeIf(c -> updated.getId().equals(c.getId()));
        all.add(updated);
        saveAll(all);
    }

    public void deleteCharacter(@NotNull UUID id) {
        List<Character> all = getAllCharacters();
        if (all.removeIf(c -> id.equals(c.getId()))) {
            saveAll(all);
        }
    }

    private void saveAll(@NotNull List<Character> characters) {
        instance.getCharacters().get().set(CHARACTERS_ROUTE, characters);
        instance.getCharacters().save();
    }

    public void saveActiveSkin(@NotNull UUID playerUuid, @Nullable String value, @Nullable String signature) {
        String route = ACTIVE_SKINS_ROUTE + "." + playerUuid;
        if (value == null || signature == null) {
            instance.getCharacters().get().set(route, null);
        } else {
            instance.getCharacters().get().set(route, new CharacterSkin("Active", value, signature, playerUuid.toString()));
        }
        instance.getCharacters().save();
    }

    public void clearActiveSkin(@NotNull UUID playerUuid) {
        saveActiveSkin(playerUuid, null, null);
    }

    public @NotNull Optional<CharacterSkin> getActiveSkin(@NotNull UUID playerUuid) {
        Object raw = instance.getCharacters().get().get(ACTIVE_SKINS_ROUTE + "." + playerUuid);
        if (raw instanceof CharacterSkin skin && skin.getValue() != null && skin.getSignature() != null) {
            return Optional.of(skin);
        }
        return Optional.empty();
    }

    public boolean canUseSkins(@NotNull Player player) {
        return player.hasPermission("drusk.skin") || player.hasPermission("drusk.character.skin");
    }

    /**
     * Identifies what skin the player is currently wearing by checking
     * saved Characters, built-in Costumes, and cached Mojang players.
     */
    public @NotNull String identifySkinLabel(@NotNull Player player) {
        URL currentUrl = player.getPlayerProfile().getTextures().getSkin();
        String currentValue = null;
        for (var prop : player.getPlayerProfile().getProperties()) {
            if (prop.getName().equals("textures")) {
                currentValue = prop.getValue();
                break;
            }
        }
        if (currentValue == null && currentUrl == null) {
            return "Default";
        }

        // 1. Saved characters
        for (Character character : getAllCharacters()) {
            CharacterSkin skin = character.getCharacterSkin();
            if (skin != null && matchesTexture(currentUrl, currentValue, skin.getValue(), skin.getSignature())) {
                return character.getName() + " (Character)";
            }
        }

        // 2. Built-in / saved costumes
        Section category = instance.getCostumes().get().getSection("category");
        if (category != null) {
            for (Object keyObj : category.getKeys()) {
                List<?> raw = category.getList(keyObj.toString());
                if (raw == null) {
                    continue;
                }
                for (Object item : raw) {
                    if (item instanceof DruskCostume costume
                            && matchesTexture(currentUrl, currentValue, costume.getValue(), costume.getSignature())) {
                        return costume.getName() + " (Costume)";
                    }
                }
            }
        }

        // 3. Cached players in memory
        for (String name : VexelCoreBukkitAPI.getCacheManager().getAllPlayerUsernames()) {
            var future = VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(name);
            if (future.isDone() && !future.isCompletedExceptionally()) {
                CachedPlayerV2 cp = future.join();
                if (cp != null && matchesTexture(currentUrl, currentValue,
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

    private static boolean matchesTexture(@Nullable URL currentUrl,
                                          @Nullable String currentValue,
                                          @Nullable String candidateValue,
                                          @Nullable String candidateSignature) {
        if (candidateValue == null) {
            return false;
        }
        if (Objects.equals(currentValue, candidateValue)) {
            return true;
        }
        if (currentUrl != null) {
            URL candidateUrl = new PlayerSkinData(candidateValue, candidateSignature).getSkinUrl();
            return Objects.equals(currentUrl, candidateUrl);
        }
        return false;
    }
}