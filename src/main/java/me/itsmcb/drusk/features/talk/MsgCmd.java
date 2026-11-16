package me.itsmcb.drusk.features.talk;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.experience.SFX;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MsgCmd extends DruskRootCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;
    private final VexelArg<String> MESSAGE_ARG;

    public MsgCmd(@NotNull DruskContext context) {
        super(context, "msg", "Message other players", "drusk.msg", true, "messaging");
        this.PLAYER_ARG = VexelArg.player("player", "Online recipient");
        this.MESSAGE_ARG = VexelArg.greedyString("message", "Message to send");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG, MESSAGE_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = requireArg(ctx, PLAYER_ARG);
        List<Player> resolved = resolver.resolve(ctx.getSource());
        if (resolved.isEmpty() || !resolved.getFirst().isOnline()) {
            TextUtils.send(player, "<red>That player isn't online.</red>");
            return;
        }

        Player targetPlayer = resolved.getFirst();
        // Cancel message if target player is sender
        if (player.equals(targetPlayer)) {
            TextUtils.send(player, "<gray>Why are you trying to send yourself a private message?</gray>");
            return;
        }

        String message = requireArg(ctx, MESSAGE_ARG);
        // Cancel message if it has no length
        if (message.isBlank()) {
            TextUtils.send(player, "<red>Message must have at least one character.</red>");
            return;
        }

        Component baseMsg = TextUtils.mm(
                "<light_purple><bold><from></bold></light_purple> <dark_gray>-></dark_gray> <light_purple><bold><to></bold></light_purple><dark_gray>:</dark_gray> <gray><msg></gray>",
                Placeholder.unparsed("from", player.getName()),
                Placeholder.unparsed("to", targetPlayer.getName()),
                Placeholder.unparsed("msg", message)
        );

        // Send message to target
        Component targetMsg = baseMsg
                .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Click to message <name></gray>", Placeholder.unparsed("name", player.getName()))))
                .clickEvent(ClickEvent.suggestCommand("/msg " + player.getName() + " "));
        targetPlayer.sendMessage(targetMsg);
        targetPlayer.playSound(SFX.POP.getSound());

        // Send message back to sender
        Component senderMsg = baseMsg
                .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Click to message <name></gray>", Placeholder.unparsed("name", targetPlayer.getName()))))
                .clickEvent(ClickEvent.suggestCommand("/msg " + targetPlayer.getName() + " "));
        player.sendMessage(senderMsg);

        // Send staff message for moderation purposes
        Bukkit.getOnlinePlayers().stream()
                .filter(onlinePlayer -> onlinePlayer.hasPermission("drusk.mod")
                        && !onlinePlayer.equals(targetPlayer)
                        && !onlinePlayer.equals(player))
                .forEach(onlinePlayer -> onlinePlayer.sendMessage(baseMsg));
    }
}