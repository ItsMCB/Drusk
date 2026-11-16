package me.itsmcb.drusk.features.talk;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SayCmd extends DruskRootCommand {

    private final VexelArg<String> MESSAGE_ARG;

    public SayCmd(@NotNull DruskContext context) {
        super(context, "say", "Command for saying something", "", true, "messaging");
        this.MESSAGE_ARG = VexelArg.greedyString("message", "Message to send in chat");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(MESSAGE_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        String message = requireArg(ctx, MESSAGE_ARG);
        player.chat(message);
    }
}