package me.itsmcb.drusk.features.hooked.bungeecord.connect;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ConnectCMD extends DruskRootCommand {

    private final VexelArg<String> SERVER_ARG;

    public ConnectCMD(@NotNull DruskContext context) {
        super(context, "connect", "Create a proxy transfer request through this backend server", "", true);
        this.SERVER_ARG = VexelArg.builder("serverName", StringArgumentType.word(), String.class, "The ID of the backend server to connect to")
                .suggests(VexelCoreBukkitAPI::getProxyServerNamesCache)
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(SERVER_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        String serverName = requireArg(ctx, SERVER_ARG);

        VexelCoreBukkitAPI.refreshProxyServerNameCache();
        Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(context.getDrusk(), () -> {
            if (!player.isOnline()) {
                return;
            }
            // Check to see if desired server is present
            if (VexelCoreBukkitAPI.getProxyServerNamesCache().stream().anyMatch(server -> server.equals(serverName))) {
                // Present, send player
                TextUtils.send(player,
                        "<dark_aqua>Connecting to <aqua><server></aqua></dark_aqua>",
                        Placeholder.unparsed("server", serverName)
                );
                VexelCoreBukkitAPI.connectPlayerToServer(player, serverName);
            } else {
                TextUtils.send(player, "<red>That server doesn't exist. Maybe check the spelling?</red>");
            }
        }, 6L);
    }
}