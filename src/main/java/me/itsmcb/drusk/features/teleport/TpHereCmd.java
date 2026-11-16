package me.itsmcb.drusk.features.teleport;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TpHereCmd extends DruskRootCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public TpHereCmd(@NotNull DruskContext context) {
        super(context, "tphere", "Teleport another player to you", "drusk.tphere", true);
        this.PLAYER_ARG = VexelArg.player("player", "Target online player");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = requireArg(ctx, PLAYER_ARG);
        List<Player> resolved = resolver.resolve(ctx.getSource());
        if (resolved.isEmpty()) {
            TextUtils.send(player, "<red>That player is offline!</red>");
            return;
        }
        Player targetPlayer = resolved.getFirst();
        targetPlayer.teleportAsync(player.getLocation());
        TextUtils.send(player,
                "<green>Teleported <yellow><target></yellow> to you.</green>",
                Placeholder.unparsed("target", targetPlayer.getName()));
    }
}