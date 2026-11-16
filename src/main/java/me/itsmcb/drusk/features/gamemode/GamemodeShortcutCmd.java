package me.itsmcb.drusk.features.gamemode;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class GamemodeShortcutCmd extends DruskRootCommand {

    private final String otherPermission;
    private final GameMode gameMode;
    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public GamemodeShortcutCmd(@NotNull DruskContext context,
                               @NotNull String name,
                               @NotNull String description,
                               @NotNull String selfPermission,
                               @NotNull String otherPermission,
                               @NotNull GameMode gameMode) {
        super(context, name, description, selfPermission, true);
        this.otherPermission = otherPermission;
        this.gameMode = gameMode;
        this.PLAYER_ARG = VexelArg.optionalPlayer("player", "Target player (optional)");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = optionalArg(ctx, PLAYER_ARG);
        if (resolver != null && player.hasPermission(otherPermission)) {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                TextUtils.send(player, "<red>Player isn't online!</red>");
                return;
            }
            GamemodeCmd.setGameMode(player, gameMode, resolved.getFirst());
            return;
        }
        GamemodeCmd.setGameMode(player, gameMode, player);
    }
}