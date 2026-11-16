package me.itsmcb.drusk.features.specialitems;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.BukkitFeature;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

public class SpecialItemsFeat extends BukkitFeature {

    public static @NotNull NamespacedKey getKey(@NotNull Drusk instance) {
        return new NamespacedKey(instance, "special-item-placer");
    }

    public SpecialItemsFeat(Drusk instance) {
        super("Special Items", "Obtain special items", null, instance);
        registerListener(new SpecialItemsListener(instance, getKey(instance)));
    }
}