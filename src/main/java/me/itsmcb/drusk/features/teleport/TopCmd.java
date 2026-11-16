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
import me.itsmcb.vexelcore.bukkit.api.utils.LocationUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TopCmd extends DruskRootCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public TopCmd(@NotNull DruskContext context) {
        super(context, "top", "Teleport to the top", "drusk.top", true);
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
        if (resolver == null) {
            player.teleportAsync(LocationUtils.getHighestSafeLocation(player.getLocation()));
            TextUtils.send(player, "<gray>Teleported <dark_aqua>yourself</dark_aqua> to the highest relative location.</gray>");
            return;
        }
        if (player.hasPermission("drusk.top.others")) {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty() || !resolved.getFirst().isOnline()) {
                TextUtils.send(player, "<red>Player isn't online!</red>");
                return;
            }
            Player selected = resolved.getFirst();
            selected.teleportAsync(LocationUtils.getHighestSafeLocation(selected.getLocation()));
            TextUtils.send(player,
                    "<gray>Teleported <dark_aqua><player></dark_aqua> to their highest relative location.</gray>",
                    Placeholder.unparsed("player", selected.getName()));
        } else {
            player.teleportAsync(LocationUtils.getHighestSafeLocation(player.getLocation()));
            TextUtils.send(player, "<gray>Teleported <dark_aqua>yourself</dark_aqua> to the highest relative location.</gray>");
        }
    }

    public static boolean isSafeBlock(Location loc) {
        return LocationUtils.isSafeSolidBlock(loc);
    }
}