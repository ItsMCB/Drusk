package me.itsmcb.drusk.features.item;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.features.item.lore.ItemLore;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemCmd extends DruskRootCommand {

    public ItemCmd(@NotNull DruskContext context) {
        super(context, "item", "Display or edit the item in your hand.", "drusk.item.edit", true);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new ItemInfoScmd(context),
                new ItemModelData(context),
                new ItemRename(context),
                new ItemLore(context)
        );
    }
}