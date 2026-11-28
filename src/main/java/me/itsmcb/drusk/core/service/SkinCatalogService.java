package me.itsmcb.drusk.core.service;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import me.itsmcb.drusk.Drusk;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

/**
 * Fetches, caches on disk, and serves the compiled Libre Galaxy Games skin catalog
 * from {@code /api/skins/plugin.json} on startup and {@code /drusk reload}.
 */
public class SkinCatalogService {

    public static final String DEFAULT_API_URL = "https://play.libregalaxy.org/api/skins/plugin.json";

    public record PluginSkin(
            String id,
            String name,
            String model,
            String hash,
            String value,
            @Nullable String signature,
            String status,
            @Nullable String replacedBy,
            @Nullable String edition,
            @Nullable String variantOf,
            @Nullable String variantLabel,
            @Nullable List<String> variants,
            @Nullable String creditSummary,
            @Nullable String originUrl,
            @Nullable List<String> tags
    ) {
        public boolean isActive() {
            return "active".equalsIgnoreCase(status);
        }

        public boolean hasValidSignature() {
            return value != null && !value.isBlank() && signature != null && !signature.isBlank();
        }

        public @NotNull List<String> safeVariants() {
            return variants != null ? variants : List.of();
        }

        public @NotNull List<String> safeTags() {
            return tags != null ? tags : List.of();
        }
    }

    public record PluginCollection(
            String id,
            String name,
            String kind,
            @Nullable String parent,
            @Nullable List<String> children,
            int sortOrder,
            @Nullable String description,
            @Nullable String edition,
            @Nullable String releaseDate,
            @Nullable String coverSkin,
            @Nullable String creditSummary,
            @Nullable List<String> skins
    ) {
        public @NotNull List<String> safeChildren() {
            return children != null ? children : List.of();
        }

        public @NotNull List<String> safeSkins() {
            return skins != null ? skins : List.of();
        }
    }

    public record PluginCatalog(
            int schemaVersion,
            String generatedAt,
            String contentHash,
            @Nullable List<String> rootCollections,
            @Nullable Map<String, String> replacements,
            @Nullable Map<String, PluginSkin> skins,
            @Nullable Map<String, PluginCollection> collections
    ) {
        public static PluginCatalog empty() {
            return new PluginCatalog(2, "", "", List.of(), Map.of(), Map.of(), Map.of());
        }

        public @NotNull List<String> safeRootCollections() {
            return rootCollections != null ? rootCollections : List.of();
        }

        public @NotNull Map<String, String> safeReplacements() {
            return replacements != null ? replacements : Map.of();
        }

        public @NotNull Map<String, PluginSkin> safeSkins() {
            return skins != null ? skins : Map.of();
        }

        public @NotNull Map<String, PluginCollection> safeCollections() {
            return collections != null ? collections : Map.of();
        }
    }

    public enum SyncStatus {
        UPDATED,
        NOT_MODIFIED,
        FAILED
    }

    public record SyncResult(@NotNull SyncStatus status, @NotNull String message) {}

    private final Drusk plugin;
    private final Gson gson = new Gson();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final Path cacheFile;
    private final Path etagFile;

    private final AtomicReference<PluginCatalog> catalogRef = new AtomicReference<>(PluginCatalog.empty());
    private volatile @Nullable String currentEtag;
    private volatile @Nullable Runnable onCatalogUpdated;

    public SkinCatalogService(@NotNull Drusk plugin) {
        this.plugin = plugin;
        Path dataDir = plugin.getDataFolder().toPath();
        this.cacheFile = dataDir.resolve("skin-catalog-cache.json");
        this.etagFile = dataDir.resolve("skin-catalog.etag");
        loadFromDiskCache();
    }

    public void setOnCatalogUpdated(@Nullable Runnable callback) {
        this.onCatalogUpdated = callback;
    }

    public void reload() {
        refreshAsync();
    }

    public @NotNull CompletableFuture<SyncResult> refreshAsync() {
        return CompletableFuture.supplyAsync(this::syncNow);
    }

    private @NotNull SyncResult syncNow() {
        String apiUrl = plugin.getMainConfig().get().getString("skins.api-url", DEFAULT_API_URL);
        if (apiUrl == null || apiUrl.isBlank()) {
            return new SyncResult(SyncStatus.FAILED, "skins.api-url is blank in config.yml");
        }

        try {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl.trim()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("User-Agent", "Drusk/" + plugin.getPluginMeta().getVersion())
                    .GET();

            String etag = this.currentEtag;
            if (etag != null && !etag.isBlank()) {
                reqBuilder.header("If-None-Match", etag);
            }

            HttpResponse<String> response = httpClient.send(
                    reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() == 304) {
                return new SyncResult(SyncStatus.NOT_MODIFIED, "Skin catalog is already up to date.");
            }

            if (response.statusCode() != 200) {
                String msg = "Skin catalog API returned HTTP " + response.statusCode();
                plugin.getLogger().warning(msg);
                return new SyncResult(SyncStatus.FAILED, msg);
            }

            String body = response.body();
            PluginCatalog parsed = gson.fromJson(body, PluginCatalog.class);
            if (parsed == null || parsed.safeSkins().isEmpty()) {
                String msg = "Skin catalog API returned empty or invalid payload.";
                plugin.getLogger().warning(msg);
                return new SyncResult(SyncStatus.FAILED, msg);
            }

            String newEtag = response.headers().firstValue("ETag").orElse(null);
            catalogRef.set(parsed);
            currentEtag = newEtag;
            writeDiskCache(body, newEtag);

            Runnable callback = this.onCatalogUpdated;
            if (callback != null) {
                callback.run();
            }

            String summary = "Synced " + parsed.safeSkins().size() + " skins across "
                    + parsed.safeCollections().size() + " collections (hash: " + parsed.contentHash() + ").";
            plugin.getLogger().info("[SkinCatalog] " + summary);
            return new SyncResult(SyncStatus.UPDATED, summary);
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "[SkinCatalog] Sync failed (using cached catalog): " + e.getMessage());
            return new SyncResult(SyncStatus.FAILED, e.getMessage() != null ? e.getMessage() : "Network error");
        }
    }

    private void loadFromDiskCache() {
        try {
            if (Files.exists(etagFile)) {
                currentEtag = Files.readString(etagFile, StandardCharsets.UTF_8).trim();
            }
            if (Files.exists(cacheFile)) {
                String raw = Files.readString(cacheFile, StandardCharsets.UTF_8);
                PluginCatalog parsed = gson.fromJson(raw, PluginCatalog.class);
                if (parsed != null) {
                    catalogRef.set(parsed);
                    plugin.getLogger().info("[SkinCatalog] Loaded " + parsed.safeSkins().size()
                            + " cached skins from disk.");
                }
            }
        } catch (IOException | JsonSyntaxException e) {
            plugin.getLogger().log(Level.WARNING, "[SkinCatalog] Could not load disk cache: " + e.getMessage());
        }
    }

    private void writeDiskCache(@NotNull String rawJson, @Nullable String etag) {
        try {
            Files.createDirectories(cacheFile.getParent());
            Path tmp = cacheFile.resolveSibling(cacheFile.getFileName() + ".tmp");
            Files.writeString(tmp, rawJson, StandardCharsets.UTF_8);
            Files.move(tmp, cacheFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

            if (etag != null && !etag.isBlank()) {
                Files.writeString(etagFile, etag, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "[SkinCatalog] Failed to write disk cache: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Read API (lock-free, main-thread-safe)
    // -------------------------------------------------------------------------

    public @NotNull PluginCatalog getCatalog() {
        return catalogRef.get();
    }

    public @NotNull List<PluginCollection> getRootCollections() {
        PluginCatalog cat = catalogRef.get();
        return cat.safeRootCollections().stream()
                .map(id -> cat.safeCollections().get(id))
                .filter(Objects::nonNull)
                .toList();
    }

    public @NotNull Optional<PluginCollection> getCollection(@NotNull String id) {
        return Optional.ofNullable(catalogRef.get().safeCollections().get(id));
    }

    public @NotNull List<PluginCollection> getChildCollections(@NotNull PluginCollection parent) {
        PluginCatalog cat = catalogRef.get();
        return parent.safeChildren().stream()
                .map(id -> cat.safeCollections().get(id))
                .filter(Objects::nonNull)
                .toList();
    }

    public @NotNull List<PluginSkin> getSkinsInCollection(@NotNull PluginCollection collection) {
        PluginCatalog cat = catalogRef.get();
        return collection.safeSkins().stream()
                .map(id -> cat.safeSkins().get(id))
                .filter(Objects::nonNull)
                .filter(PluginSkin::isActive)
                .filter(PluginSkin::hasValidSignature)
                .toList();
    }

    public @NotNull Optional<PluginSkin> getSkin(@NotNull String id) {
        PluginCatalog cat = catalogRef.get();
        String resolvedId = cat.safeReplacements().getOrDefault(id, id);
        return Optional.ofNullable(cat.safeSkins().get(resolvedId));
    }

    public @NotNull Collection<PluginSkin> getAllSkins() {
        return Collections.unmodifiableCollection(catalogRef.get().safeSkins().values());
    }

    public @NotNull List<PluginSkin> searchSkins(@NotNull String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return List.of();
        }
        return catalogRef.get().safeSkins().values().stream()
                .filter(PluginSkin::isActive)
                .filter(PluginSkin::hasValidSignature)
                .filter(skin -> matchesQuery(skin, q))
                .toList();
    }

    private static boolean matchesQuery(@NotNull PluginSkin skin, @NotNull String q) {
        if (skin.name() != null && skin.name().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (skin.id() != null && skin.id().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (skin.creditSummary() != null && skin.creditSummary().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (skin.edition() != null && skin.edition().toLowerCase(Locale.ROOT).contains(q)) return true;
        for (String tag : skin.safeTags()) {
            if (tag.toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return false;
    }

    /**
     * Resolves a Mojang base64 texture value to use as the head icon for a collection button.
     */
    public @Nullable String resolveCoverTexture(@NotNull PluginCollection collection) {
        PluginCatalog cat = catalogRef.get();
        if (collection.coverSkin() != null) {
            PluginSkin cover = cat.safeSkins().get(collection.coverSkin());
            if (cover != null && cover.value() != null) {
                return cover.value();
            }
        }
        for (String skinId : collection.safeSkins()) {
            PluginSkin s = cat.safeSkins().get(skinId);
            if (s != null && s.value() != null) {
                return s.value();
            }
        }
        for (String childId : collection.safeChildren()) {
            PluginCollection child = cat.safeCollections().get(childId);
            if (child != null) {
                String tex = resolveCoverTexture(child);
                if (tex != null) return tex;
            }
        }
        return null;
    }
}