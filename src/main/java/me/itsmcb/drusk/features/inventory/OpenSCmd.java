package me.itsmcb.drusk.features.inventory;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class OpenSCmd extends DruskPlayerSubCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public OpenSCmd(@NotNull DruskContext context) {
        super(context, "open", "View and manipulate inventory of another player", "drusk.admin");
        this.PLAYER_ARG = VexelArg.player("username", "The player whose inventory will be opened");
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
            TextUtils.send(player, "<red>That player is offline!</red>");
            return;
        }
        Player target = resolved.getFirst();
        if (target.equals(player)) {
            TextUtils.send(player, "<red>Open your inventory normally, nerd.</red>");
            return;
        }
        player.openInventory(target.getInventory());
        TextUtils.send(player,
                "<gray>Inventory of <green><player></green> opened.</gray>",
                Placeholder.unparsed("player", target.getName())
        );
    }
}