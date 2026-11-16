package me.itsmcb.drusk.core.service;

import libs.dev.dejvokep.boostedyaml.spigot.SpigotSerializer;
import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.common.api.config.BoostedConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TextService {

    private final File textsDir;
    private final List<String> texts = new ArrayList<>();

    public TextService(@NotNull Drusk instance) {
        this.textsDir = instance.getDataFolder().toPath().resolve("texts").toFile();
    }

    public void reload() {
        textsDir.mkdirs();
        texts.clear();
        File[] files = textsDir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            if (!name.endsWith(".yml")) {
                continue;
            }
            int dotIndex = name.lastIndexOf('.');
            if (dotIndex > 0) {
                texts.add(name.substring(0, dotIndex));
            }
        }
    }

    public @NotNull List<String> getTexts() {
        return Collections.unmodifiableList(texts);
    }

    public @Nullable String findMatchingText(@NotNull String name) {
        return texts.stream().filter(t -> t.equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    @SuppressWarnings("unchecked")
    public @NotNull List<List<BukkitMsgBuilder>> loadSections(@NotNull String fileName) {
        BoostedConfig config = new BoostedConfig(textsDir, fileName, null, SpigotSerializer.getInstance());
        List<?> raw = config.get().getList("sections");
        if (raw == null) {
            return List.of();
        }
        return (List<List<BukkitMsgBuilder>>) raw;
    }
}