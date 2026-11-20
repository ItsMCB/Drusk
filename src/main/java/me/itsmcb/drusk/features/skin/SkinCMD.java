package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.features.skin.copy.CopySCmd;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SkinCMD extends DruskRootCommand {

    public SkinCMD(@NotNull DruskContext context) {
        super(context, "skin", "Set custom skin", "drusk.skin", true);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new CopySCmd(context),
                new SelectSCmd(context),
                new CachedSCmd(context),
                new ExportSCmd(context),
                new ResetSCmd(context)
        );
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        SelectSCmd.openPackMenu(context, player, null);
    }
}