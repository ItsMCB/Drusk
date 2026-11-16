package me.itsmcb.drusk.features.weext;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PosCmd extends DruskRootCommand {

    private final int pos;

    public PosCmd(@NotNull DruskContext context, int pos) {
        super(context, String.valueOf(pos), "Set WorldEdit position " + pos, "", true);
        this.pos = pos;
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        player.performCommand("/pos" + pos);
    }
}