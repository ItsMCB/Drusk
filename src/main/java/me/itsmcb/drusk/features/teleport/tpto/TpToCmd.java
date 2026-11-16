package me.itsmcb.drusk.features.teleport.tpto;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.features.teleport.TeleportRequest;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TpToCmd extends DruskRootCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;
    private final VexelArg<String> REASON_ARG;

    public TpToCmd(@NotNull DruskContext context) {
        super(context, "tpto", "Teleport player to another", "drusk.tpto", true);
        this.PLAYER_ARG = VexelArg.player("player", "Target online player");
        this.REASON_ARG = VexelArg.greedyString("reason", "Optional teleport request reason").asOptional();
    }

    @Override
    protected boolean hasAutoHelp() {
        return false;
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(new TpToAcceptCmd(context));
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG, REASON_ARG);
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
        if (player.hasPermission("drusk.admin")) {
            player.teleportAsync(targetPlayer.getLocation());
            TextUtils.send(player,
                    "<green>Admin teleported to <yellow><target></yellow></green>",
                    Placeholder.unparsed("target", targetPlayer.getName()));
            return;
        }

        String reason = optionalArg(ctx, REASON_ARG);
        TextUtils.send(player,
                "<gray>Teleport request sent to <light_purple><target></light_purple></gray>",
                Placeholder.unparsed("target", targetPlayer.getName()));

        var requestMsg = TextUtils.mm(
                        "<light_purple><bold>(!)</bold> <from></light_purple> <gray>requested to teleport to you. You have 5 minutes to accept. Click or type <light_purple>/tpto accept <from></light_purple></gray>",
                        Placeholder.unparsed("from", player.getName()))
                .clickEvent(ClickEvent.runCommand("/tpto accept " + player.getName()))
                .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Click to accept</gray>")));
        targetPlayer.sendMessage(requestMsg);

        context.getTeleportRequestManager().add(new TeleportRequest(player, targetPlayer, reason));
    }
}