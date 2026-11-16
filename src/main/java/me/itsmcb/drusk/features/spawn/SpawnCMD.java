package me.itsmcb.drusk.features.spawn;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpawnCMD extends DruskRootCommand {

    public SpawnCMD(@NotNull DruskContext context) {
        super(context, "spawn", "Set or visit the initial area on the server.", "", true, "spawn");
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new SpawnSetSCmd(context),
                new SpawnPreviewSCmd(context)
        );
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        context.getSpawnService().teleportToSpawn(player, false, true, "<gray>Teleported to spawn.</gray>");
    }
}