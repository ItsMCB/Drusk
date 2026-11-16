package me.itsmcb.drusk.features.skin.copy;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class OnlineSCmd extends DruskPlayerSubCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public OnlineSCmd(@NotNull DruskContext context) {
        super(context, "online", "Copy a skin from another online player", "drusk.skin");
        this.PLAYER_ARG = VexelArg.optionalPlayer("player", "Online player to copy (optional)");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = optionalArg(ctx, PLAYER_ARG);
        if (resolver != null) {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                TextUtils.send(player, "<red>Player is offline!</red>");
                return;
            }
            Player target = resolved.getFirst();
            PlayerUtils.copy(target, player);
            String[] vs = PlayerUtils.getValueAndSignature(target);
            context.getCharacterService().saveActiveSkin(player.getUniqueId(), vs[0], vs[1]);
            TextUtils.send(player,
                    "<green>Copied skin of <light_purple><player></light_purple>!</green>",
                    Placeholder.unparsed("player", target.getName()));
            return;
        }
        openOnlineMenu(context, player, null);
    }

    public static void openOnlineMenu(@NotNull DruskContext context,
                                      @NotNull Player player,
                                      @Nullable Consumer<Player> parentAction) {
        List<Player> others = Bukkit.getOnlinePlayers().stream()
                .map(p -> (Player) p)
                .filter(onlinePlayer -> !onlinePlayer.getUniqueId().equals(player.getUniqueId()))
                .toList();

        if (others.isEmpty() && parentAction == null) {
            TextUtils.send(player, "<red>There aren't any other players online to copy.</red>");
            return;
        }

        new VexelPaginatedDialog<>(context.getDrusk(), "&7Select Player to Copy", others)
                .setEmptyMessage("&7There aren't any other players online to copy.")
                .setParent(parentAction)
                .setColumns(2)
                .setItemsPerPage(12)
                .setAsyncRenderer(onlinePlayer -> VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(onlinePlayer.getUniqueId())
                        .thenApply(cached -> {
                            String texture = cached.getPlayerSkinData().getTexture();
                            String signature = cached.getPlayerSkinData().getSignature();
                            return VexelPaginatedDialog.ButtonEntry.of(
                                    ChatUtils.makeLabel(cached, "&d" + cached.getUsername()),
                                    "&7Click to wear",
                                    p -> {
                                        if (onlinePlayer.isOnline()) {
                                            PlayerUtils.copy(onlinePlayer, p);
                                            String[] vs = PlayerUtils.getValueAndSignature(onlinePlayer);
                                            context.getCharacterService().saveActiveSkin(p.getUniqueId(), vs[0], vs[1]);
                                        } else {
                                            PlayerUtils.setSkin(p, texture, signature);
                                            context.getCharacterService().saveActiveSkin(p.getUniqueId(), texture, signature);
                                        }
                                        TextUtils.send(p,
                                                "<green>Copied skin of <light_purple><player></light_purple>!</green>",
                                                Placeholder.unparsed("player", cached.getUsername()));
                                    }
                            );
                        }))
                .open(player);
    }
}