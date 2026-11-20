package me.itsmcb.drusk.features.character;

import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

public class Character {

    private final UUID id;
    private String name;
    private String plainName;
    private @Nullable String description;
    private @Nullable String skinValue;
    private @Nullable String skinSignature;
    private CharacterType characterType;
    private final UUID creator;
    private @Nullable String creatorName;
    private final long createdAt;
    private long updatedAt;

    public Character(@NotNull UUID id,
                     @NotNull String name,
                     @Nullable String description,
                     @Nullable String skinValue,
                     @Nullable String skinSignature,
                     @NotNull CharacterType characterType,
                     @NotNull UUID creator,
                     @Nullable String creatorName,
                     long createdAt,
                     long updatedAt) {
        this.id = id;
        this.name = name;
        this.plainName = computePlainName(name);
        this.description = description;
        this.skinValue = skinValue;
        this.skinSignature = skinSignature;
        this.characterType = characterType;
        this.creator = creator;
        this.creatorName = creatorName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Copy constructor used to create thread-safe snapshots for async database persistence.
     */
    public Character(@NotNull Character other) {
        this(
                other.id,
                other.name,
                other.description,
                other.skinValue,
                other.skinSignature,
                other.characterType,
                other.creator,
                other.creatorName,
                other.createdAt,
                other.updatedAt
        );
    }

    public static @NotNull String computePlainName(@NotNull String rawName) {
        return ChatUtils.stripFormattingCodes(rawName).trim();
    }

    public @NotNull UUID getId() {
        return id;
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull String getPlainName() {
        return plainName;
    }

    public void setName(@NotNull String name) {
        this.name = name;
        this.plainName = computePlainName(name);
        this.updatedAt = System.currentTimeMillis();
    }

    public @Nullable String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = (description != null && !description.isBlank()) ? description.trim() : null;
        this.updatedAt = System.currentTimeMillis();
    }

    public @Nullable String getSkinValue() {
        return skinValue;
    }

    public @Nullable String getSkinSignature() {
        return skinSignature;
    }

    public void setSkin(@Nullable String skinValue, @Nullable String skinSignature) {
        this.skinValue = skinValue;
        this.skinSignature = skinSignature;
        this.updatedAt = System.currentTimeMillis();
    }

    public boolean hasValidSkin() {
        return skinValue != null && !skinValue.isBlank()
                && skinSignature != null && !skinSignature.isBlank();
    }

    public @NotNull CharacterType getCharacterType() {
        return characterType;
    }

    public boolean isCommunity() {
        return characterType == CharacterType.COMMUNITY;
    }

    public void setCharacterType(@NotNull CharacterType characterType) {
        this.characterType = characterType;
        this.updatedAt = System.currentTimeMillis();
    }

    public @NotNull UUID getCreator() {
        return creator;
    }

    public @Nullable String getCreatorName() {
        return creatorName;
    }

    public void setCreatorName(@Nullable String creatorName) {
        this.creatorName = creatorName;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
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
}