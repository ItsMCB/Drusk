package me.itsmcb.drusk.features.tools;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.BukkitFeature;

public class ToolsFeature extends BukkitFeature {

    public ToolsFeature(Drusk instance) {
        super("Tools", "Useful server tools", null, instance);
        registerListener(new ArmorStandEditorList(instance));
        //registerListener(new MobSpawnerEditor(instance));
    }
}