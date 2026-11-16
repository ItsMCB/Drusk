package me.itsmcb.drusk.features.skin.copy;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskCommandGroup;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CopySCmd extends DruskCommandGroup {

    public CopySCmd(@NotNull DruskContext context) {
        super(context, "copy", "Copy a skin from a source", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new TargetSCmd(context),
                new OnlineSCmd(context),
                new UsernameSCmd(context),
                new HandScmd(context)
        );
    }
}