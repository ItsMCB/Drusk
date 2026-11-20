package me.itsmcb.drusk.features.firework;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

public class CustomFirework {

    private final UUID id;
    private final ItemStack item;
    private final UUID creator;
    private @Nullable String creatorName;
    private boolean isPrivate;
    private @Nullable String name;
    private final long createdAt;
    private long updatedAt;

    public CustomFirework(@NotNull UUID id,
                          @NotNull ItemStack item,
                          @NotNull UUID creator,
                          @Nullable String creatorName,
                          boolean isPrivate,
                          @Nullable String name,
                          long createdAt,
                          long updatedAt) {
        this.id = id;
        this.item = item.clone();
        this.creator = creator;
        this.creatorName = creatorName;
        this.isPrivate = isPrivate;
        this.name = (name != null && !name.isBlank()) ? name.trim() : null;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Copy constructor used to create thread-safe snapshots for async database persistence.
     */
    public CustomFirework(@NotNull CustomFirework other) {
        this(
                other.id,
                other.item,
                other.creator,
                other.creatorName,
                other.isPrivate,
                other.name,
                other.createdAt,
                other.updatedAt
        );
    }

    public @NotNull UUID getId() {
        return id;
    }

    public @NotNull ItemStack getItem() {
        return item.clone();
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

    public boolean isPrivate() {
        return isPrivate;
    }

    public void setIsPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
        this.updatedAt = System.currentTimeMillis();
    }

    public @Nullable String getName() {
        return name;
    }

    public void setName(@Nullable String name) {
        this.name = (name != null && !name.isBlank()) ? name.trim() : null;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public static @NotNull String serializeItem(@NotNull ItemStack item) {
        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(new ItemStack[]{item}));
    }

    public static @Nullable ItemStack deserializeItem(@Nullable String base64) {
        if (base64 == null || base64.isBlank()) {
            return null;
        }
        byte[] bytes = Base64.getDecoder().decode(base64);
        ItemStack[] items = ItemStack.deserializeItemsFromBytes(bytes);
        return items.length > 0 ? items[0] : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomFirework other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}