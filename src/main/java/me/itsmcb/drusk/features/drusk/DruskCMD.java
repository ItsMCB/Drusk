package me.itsmcb.drusk.features.drusk;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DruskCMD extends DruskRootCommand {

    public DruskCMD(@NotNull DruskContext context) {
        super(context, "drusk", "Manage Drusk", "drusk.admin", false);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(new ReloadSCmd(context));
    }
}