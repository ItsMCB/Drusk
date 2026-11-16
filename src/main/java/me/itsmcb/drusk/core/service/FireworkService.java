package me.itsmcb.drusk.core.service;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.features.firework.CustomFirework;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FireworkService {

    private final Drusk instance;

    public FireworkService(@NotNull Drusk instance) {
        this.instance = instance;
    }

    public @NotNull List<CustomFirework> getAllSavedFireworks() {
        List<?> raw = instance.getFireworks().get().getList("fireworks");
        List<CustomFirework> fireworks = new ArrayList<>();
        if (raw == null) {
            return fireworks;
        }
        for (Object obj : raw) {
            if (obj instanceof CustomFirework cf) {
                fireworks.add(cf);
            }
        }
        return fireworks;
    }

    public @NotNull List<CustomFirework> getAllSavedFireworksFrom(@NotNull UUID uuid) {
        return getAllSavedFireworks().stream()
                .filter(fw -> uuid.equals(fw.getCreator()))
                .toList();
    }

    public @NotNull List<CustomFirework> getAllPublicFireworks() {
        return getAllSavedFireworks().stream()
                .filter(fw -> !fw.isPrivate())
                .toList();
    }

    public void addSavedFirework(@NotNull CustomFirework firework) {
        List<CustomFirework> fireworks = getAllSavedFireworks();
        fireworks.add(firework);
        instance.getFireworks().get().set("fireworks", fireworks);
        instance.getFireworks().save();
    }

    public void updateSavedFirework(@NotNull CustomFirework oldData, @Nullable CustomFirework newData) {
        List<CustomFirework> fireworks = getAllSavedFireworks();
        fireworks.remove(oldData);
        if (newData != null) {
            fireworks.add(newData);
        }
        instance.getFireworks().get().set("fireworks", fireworks);
        instance.getFireworks().save();
    }
}