package me.itsmcb.drusk.hooks;

import me.itsmcb.vexelcore.bukkit.api.utils.PluginUtils;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.libregalaxy.voyage.api.ManagedWorld;
import org.libregalaxy.voyage.api.VoyageAPI;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class VoyageHook {

    private VoyageHook() {}

    public static boolean isAvailable() {
        return PluginUtils.pluginIsLoaded("Voyage") && getApi() != null;
    }

    private static VoyageAPI getApi() {
        if (!PluginUtils.pluginIsLoaded("Voyage")) {
            return null;
        }
        return Bukkit.getServicesManager().load(VoyageAPI.class);
    }

    public static @NotNull CompletableFuture<Optional<World>> loadWorld(@NotNull NamespacedKey worldKey) {
        VoyageAPI api = getApi();
        if (api == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Optional<ManagedWorld> managed = api.getManagedWorld(worldKey);
        if (managed.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return managed.get().load().thenApply(Optional::ofNullable);
    }

    public static @NotNull Optional<NamespacedKey> resolveWorldKey(@Nullable String worldName) {
        VoyageAPI api = getApi();
        if (api == null || worldName == null || worldName.isBlank()) {
            return Optional.empty();
        }
        NamespacedKey parsed = NamespacedKey.fromString(worldName);
        if (parsed != null && api.worldExists(parsed)) {
            return Optional.of(parsed);
        }
        for (NamespacedKey key : api.getAllWorlds()) {
            if (key.asString().equalsIgnoreCase(worldName)
                    || key.getKey().equalsIgnoreCase(worldName)
                    || (key.getNamespace() + "_" + key.getKey()).equalsIgnoreCase(worldName)) {
                return Optional.of(key);
            }
        }
        return Optional.empty();
    }

    public static @NotNull Optional<World> getMainLevel() {
        VoyageAPI api = getApi();
        if (api == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(api.getMainLevel());
    }
}