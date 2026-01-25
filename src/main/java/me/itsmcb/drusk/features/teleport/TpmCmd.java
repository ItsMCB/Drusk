package me.itsmcb.drusk.features.teleport;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.command.CustomCommand;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.DirectionUtils;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.List;
import java.util.Optional;

public class TpmCmd extends CustomCommand {

    private final Drusk instance;

    public TpmCmd(Drusk instance) {
        super("tpm", "Teleport to middle of current block", "drusk.tp.m");
        this.instance = instance;
    }

    @Override
    public void executeAsPlayer(Player player, String[] args) {
        Location current = player.getLocation();

        // Center coordinates
        double x = current.getBlockX() + 0.5;
        double z = current.getBlockZ() + 0.5;

        Optional<Float> yawOpt = args.length > 0
                ? resolveYaw(args[0], player, current.getYaw())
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
     * Resolves yaw input from:
     * - Compass directions
     * - Relative directions
     * - Numeric yaw values
     */
    private Optional<Float> resolveYaw(String input, Player player, float baseYaw) {
        String lower = input.toLowerCase();

        // Relative directions
        switch (lower) {
            case "forward":
            case "f":
                return Optional.of(baseYaw);
            case "back":
            case "b":
                return Optional.of(baseYaw + 180.0f);
            case "left":
            case "l":
                return Optional.of(baseYaw - 90.0f);
            case "right":
            case "r":
                return Optional.of(baseYaw + 90.0f);
        }

        // Numeric yaw
        try {
            return Optional.of(Float.parseFloat(input));
        } catch (NumberFormatException ignored) {
            // Fall through
        }

        // Compass direction
        Optional<Float> yaw = DirectionUtils.parseYaw(input);
        if (yaw.isEmpty()) {
            sendInvalidDirectionMessage(player);
        }

        return yaw;
    }

    private void sendInvalidDirectionMessage(Player player) {
        new BukkitMsgBuilder(
                "&cInvalid direction! Use compass directions, relative directions " +
                        "&7(left/right/back)&c, or a numeric yaw."
        ).send(player);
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

        boolean success = player.teleport(
                targetLocation,
                PlayerTeleportEvent.TeleportCause.COMMAND
        );

        if (success) {
            sendSuccessMessage(player, world, x, y, z, yaw);
        } else {
            new BukkitMsgBuilder("&cTeleportation failed! Please try again.")
                    .send(player);
        }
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
        String arrow = getDirectionArrow(yaw);

        new BukkitMsgBuilder(
                "&7Teleported to &d" + world.getName() +
                        "&7 at &d" + String.format("%.1f, %.1f, %.1f", x, y, z) +
                        "&7 facing &d" + directionName + " &7" + arrow
        ).send(player);
    }

    /**
     * Converts yaw into a compass arrow.
     */
    private String getDirectionArrow(float yaw) {
        return switch (DirectionUtils.getClosestDirection(yaw)) {
            case NORTH -> "⬆";
            case NORTHEAST -> "⬈";
            case EAST -> "➡";
            case SOUTHEAST -> "⬊";
            case SOUTH -> "⬇";
            case SOUTHWEST -> "⬋";
            case WEST -> "⬅";
            case NORTHWEST -> "⬉";
        };
    }

    @Override
    public List<String> getAdditionalCompletions(CommandSender sender) {
        return List.of(
                "north", "south", "east", "west",
                "left", "right", "back", "forward",
                "0", "90", "180", "270"
        );
    }
}
