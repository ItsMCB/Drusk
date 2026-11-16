package me.itsmcb.drusk.features.teleport;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.DirectionUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class TpmCmd extends DruskRootCommand {

    private final VexelArg<String> DIRECTION_ARG;

    public TpmCmd(@NotNull DruskContext context) {
        super(context, "tpm", "Teleport to middle of current block", "drusk.tp.m", true);
        this.DIRECTION_ARG = VexelArg.builder("direction", StringArgumentType.word(), String.class, "Compass, relative (left/right/back/forward), or numeric yaw")
                .optional()
                .suggests(DirectionUtils.getRelativeAndCompassCompletions())
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(DIRECTION_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        Location current = player.getLocation();

        // Center coordinates
        double x = current.getBlockX() + 0.5;
        double z = current.getBlockZ() + 0.5;

        String dirInput = optionalArg(ctx, DIRECTION_ARG);
        Optional<Float> yawOpt = dirInput != null
                ? DirectionUtils.resolveYawWithError(dirInput, player, current.getYaw())
                : Optional.of(current.getYaw());

        if (yawOpt.isEmpty()) return;

        teleportPlayer(
                player,
                current.getWorld(),
                x,
                current.getY(),
                z,
                DirectionUtils.toNpcYaw(yawOpt.get()),
                0.0f
        );
    }

    /**
     * Teleports player to specified location.
     */
    private void teleportPlayer(
            Player player,
            World world,
            double x,
            double y,
            double z,
            float yaw,
            float pitch
    ) {
        Location targetLocation = new Location(world, x, y, z, yaw, pitch);

        player.teleportAsync(targetLocation, PlayerTeleportEvent.TeleportCause.COMMAND)
                .thenAccept(success -> {
                    if (Boolean.TRUE.equals(success)) {
                        sendSuccessMessage(player, world, x, y, z, yaw);
                    } else {
                        TextUtils.send(player, "<red>Teleportation failed! Please try again.</red>");
                    }
                });
    }

    /**
     * Sends success message to player.
     */
    private void sendSuccessMessage(
            Player player,
            World world,
            double x,
            double y,
            double z,
            float yaw
    ) {
        String directionName = DirectionUtils.getDirectionLabel(yaw);
        String arrow = DirectionUtils.getDirectionArrow(yaw);

        TextUtils.send(player,
                "<gray>Teleported to <light_purple><world></light_purple> at <light_purple><coords></light_purple> facing <light_purple><dir></light_purple> <arrow></gray>",
                Placeholder.unparsed("world", world.getName()),
                Placeholder.unparsed("coords", String.format("%.1f, %.1f, %.1f", x, y, z)),
                Placeholder.unparsed("dir", directionName),
                Placeholder.unparsed("arrow", arrow)
        );
    }
}