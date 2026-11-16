package me.itsmcb.drusk.features.status;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class StatusCMD extends DruskRootCommand {

    public StatusCMD(@NotNull DruskContext context) {
        super(context, "status", "View the status of various server aspects", "drusk.admin", false);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new PlayerSCMD(context),
                new PlayerDataSCMD(context),
                new ServerSCMD(context),
                new JVMSCMD(context),
                new StorageSCmd(context)
        );
    }
}