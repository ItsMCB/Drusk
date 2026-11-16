package me.itsmcb.drusk.features.item.lore;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskCommandGroup;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemLore extends DruskCommandGroup {

    public ItemLore(@NotNull DruskContext context) {
        super(context, "lore", "Edit item lore", "drusk.item.edit");
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new ItemSetLore(context),
                new ItemRemoveLore(context),
                new ItemResetLore(context)
        );
    }
}