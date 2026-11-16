package me.itsmcb.drusk.features.teleport;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.core.service.BackService;
import me.itsmcb.drusk.hooks.VoyageHook;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class BackCmd extends DruskRootCommand {

    public BackCmd(@NotNull DruskContext context) {
        super(context, "back", "Go back to a previous location", "drusk.back", true);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        Optional<BackService.BackLocation> lastOpt = context.getBackService().getLastLocation(player.getUniqueId());
        if (lastOpt.isEmpty()) {
            TextUtils.send(player, "<gray>You haven't teleported recently so there's nowhere to teleport you back to.</gray>");
            return;
        }

        BackService.BackLocation backLoc = lastOpt.get();
        World loadedWorld = context.getBackService().findLoadedWorld(backLoc.worldKey());
        if (loadedWorld != null) {
            player.teleportAsync(backLoc.toLocation(loadedWorld));
            return;
        }

        if (VoyageHook.isAvailable()) {
            TextUtils.send(player, "<gray>Loading previous dimension...</gray>");
            VoyageHook.loadWorld(backLoc.worldKey()).thenAccept(worldOpt -> {
                Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    if (worldOpt.isEmpty()) {
                        TextUtils.send(player, "<red>Uh oh! The world you were about to teleport to can't be found. Was it deleted?</red>");
                        return;
                    }
                    player.teleportAsync(backLoc.toLocation(worldOpt.get()));
                });
            }).exceptionally(ex -> {
                Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                    if (player.isOnline()) {
                        TextUtils.send(player, "<red>Uh oh! The world you were about to teleport to couldn't be loaded.</red>");
                    }
                });
                return null;
            });
            return;
        }

        TextUtils.send(player, "<red>Uh oh! The world you were about to teleport to can't be found. Was it deleted?</red>");
    }
}