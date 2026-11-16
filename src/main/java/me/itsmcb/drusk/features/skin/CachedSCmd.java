package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.cache.CachedPlayerV2;
import me.itsmcb.vexelcore.bukkit.api.cache.exceptions.DataRequestFailure;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CachedSCmd extends DruskPlayerSubCommand {

    public CachedSCmd(@NotNull DruskContext context) {
        super(context, "cached", "Select a cached skin", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        Bukkit.getScheduler().runTaskAsynchronously(context.getDrusk(), () -> {
            List<CachedPlayerV2> players;
            try {
                players = VexelCoreBukkitAPI.getCacheManager().getAllPlayers();
            } catch (DataRequestFailure e) {
                Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                    if (player.isOnline()) {
                        TextUtils.send(player, "<red>Failed to load cached skins: <error></red>",
                                Placeholder.unparsed("error", e.getMessage() != null ? e.getMessage() : "unknown error"));
                    }
                });
                return;
            }

            Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                if (!player.isOnline()) {
                    return;
                }
                new VexelPaginatedDialog<>(context.getDrusk(), "&8Select Cached Skin to Wear", players)
                        .setEmptyMessage("&7No cached player skins found.")
                        .setColumns(2)
                        .setItemsPerPage(12)
                        .setRenderer(cached -> VexelPaginatedDialog.ButtonEntry.of(
                                ChatUtils.makeLabel(cached, "&d" + cached.getUsername()),
                                "&7Click to copy skin",
                                p -> {
                                    String tex = cached.getPlayerSkinData().getTexture();
                                    String sig = cached.getPlayerSkinData().getSignature();
                                    PlayerUtils.setSkin(p, tex, sig);
                                    context.getCharacterService().saveActiveSkin(p.getUniqueId(), tex, sig);
                                    TextUtils.send(p, "<gray>Applied cached skin of <light_purple><name></light_purple></gray>",
                                            Placeholder.unparsed("name", cached.getUsername()));
                                }
                        ))
                        .open(player);
            });
        });
    }
}