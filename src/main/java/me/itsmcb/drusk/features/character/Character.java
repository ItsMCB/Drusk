package me.itsmcb.drusk.features.character;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@SerializableAs("Character")
public class Character implements ConfigurationSerializable {

    private final UUID id;
    private String name;
    private @Nullable String description;
    private CharacterSkin characterSkin;
    private CharacterType characterType;
    private final UUID creator;
    private final long createdAt;

    public Character(String name, CharacterSkin characterSkin, CharacterType characterType, UUID creator) {
        this(UUID.randomUUID(), name, null, characterSkin, characterType, creator, System.currentTimeMillis());
    }

    public Character(@NotNull UUID id,
                     @NotNull String name,
                     @Nullable String description,
                     @Nullable CharacterSkin characterSkin,
                     @NotNull CharacterType characterType,
                     @NotNull UUID creator,
                     long createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.characterSkin = characterSkin;
        this.characterType = characterType;
        this.creator = creator;
        this.createdAt = createdAt;
    }

    public @NotNull UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public @Nullable String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = description;
    }

    public CharacterSkin getCharacterSkin() {
        return characterSkin;
    }

    public void setCharacterSkin(@Nullable CharacterSkin characterSkin) {
        this.characterSkin = characterSkin;
    }

    public CharacterType getCharacterType() {
        return characterType;
    }

    public void setCharacterType(@NotNull CharacterType characterType) {
        this.characterType = characterType;
    }

    public UUID getCreator() {
        return creator;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Character other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public @NotNull Map<String, Object> serialize() {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("id", id.toString());
        map.put("name", name);
        if (description != null && !description.isBlank()) {
            map.put("description", description);
        }
        map.put("skin", characterSkin);
        map.put("type", characterType.name());
        map.put("creator", creator.toString());
        map.put("created-at", createdAt);
        return map;
    }

    public static Character deserialize(Map<String, Object> map) {
        CharacterType characterType = CharacterType.UNKNOWN;
        // Attempt to set type, otherwise keep it as unknown
        Object rawType = map.get("type");
        if (rawType instanceof String typeStr) {
            try {
                characterType = CharacterType.valueOf(typeStr.toUpperCase());
            } catch (Exception ignored) {
                for (CharacterType ct : CharacterType.values()) {
                    if (ct.toString().equalsIgnoreCase(typeStr)) {
                        characterType = ct;
                        break;
                    }
                }
            }
        }
        UUID id = map.get("id") instanceof String idStr ? UUID.fromString(idStr) : UUID.randomUUID();
        String description = map.get("description") instanceof String desc ? desc : null;
        long createdAt = map.get("created-at") instanceof Number num ? num.longValue() : System.currentTimeMillis();

        return new Character(
                id,
                (String) map.get("name"),
                description,
                (CharacterSkin) map.get("skin"),
                characterType,
                UUID.fromString((String) map.get("creator")),
                createdAt
        );
    }
}