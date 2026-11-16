package me.itsmcb.drusk.features.teleport.tpto;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TpToAcceptCmd extends DruskPlayerSubCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public TpToAcceptCmd(@NotNull DruskContext context) {
        super(context, "accept", "Accept another player's teleport request", "drusk.tpto");
        this.PLAYER_ARG = VexelArg.player("player", "Player whose request you want to accept");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = requireArg(ctx, PLAYER_ARG);
        List<Player> resolved = resolver.resolve(ctx.getSource());
        if (resolved.isEmpty()) {
            TextUtils.send(player, "<red>Please provide a valid online player username to accept once they've sent you a request.</red>");
            return;
        }
        Player accepted = resolved.getFirst();
        context.getTeleportRequestManager().accept(player, accepted);
    }
}