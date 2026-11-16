package me.itsmcb.drusk.features.gamemode;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class AdventureCmd extends DruskPlayerSubCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public AdventureCmd(@NotNull DruskContext context) {
        super(context, "adventure", "Switch game mode to adventure.", "drusk.gamemode.self.adventure");
        this.PLAYER_ARG = VexelArg.optionalPlayer("player", "Target player (optional)");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = optionalArg(ctx, PLAYER_ARG);
        if (resolver != null && player.hasPermission("drusk.gamemode.other.adventure")) {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                TextUtils.send(player, "<red>Player isn't online!</red>");
                return;
            }
            GamemodeCmd.setGameMode(player, GameMode.ADVENTURE, resolved.getFirst());
            return;
        }
        GamemodeCmd.setGameMode(player, GameMode.ADVENTURE, player);
    }
}