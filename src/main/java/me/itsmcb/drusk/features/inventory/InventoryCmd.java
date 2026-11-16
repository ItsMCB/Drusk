package me.itsmcb.drusk.features.inventory;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class InventoryCmd extends DruskRootCommand {

    public InventoryCmd(@NotNull DruskContext context) {
        super(context, "inventory", "Manage a player's inventory.", "drusk.admin", true);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new ClearSCmd(context),
                new OpenSCmd(context)
        );
    }
}