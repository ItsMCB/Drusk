package me.itsmcb.drusk.features.weext;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class WCmd extends DruskRootCommand {

    public WCmd(@NotNull DruskContext context) {
        super(context, "w", "Give yourself the WorldEdit wand", "", true);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        player.performCommand("/wand");
    }
}