package me.itsmcb.drusk.features.tools;

import de.oliver.fancynpcs.api.FancyNpcsPlugin;
import de.oliver.fancynpcs.api.Npc;
import de.oliver.fancynpcs.api.NpcData;
import me.itsmcb.vexelcore.bukkit.api.command.CustomCommand;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.DirectionUtils;
import me.itsmcb.vexelcore.common.api.command.CMDHelper;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

public class CreateCenteredNPCToolCMD extends CustomCommand {

    public CreateCenteredNPCToolCMD() {
        super("create-centered-npc", "Create NPCs with directional support", "drusk.admin");
    }

    @Override
    public void executeAsPlayer(Player player, String[] args) {
        CMDHelper cmdHelper = new CMDHelper(args);

        if (!cmdHelper.argExists(0)) {
            new BukkitMsgBuilder("&cMust provide NPC id").send(player);
            return;
        }

        String npcID = args[0];
        Location npcLocation = player.getLocation()
                .toCenterLocation()
                .subtract(0, 0.5, 0);

        // Resolve yaw input (direction, relative, or numeric)
        Optional<Float> yawOpt = args.length > 1
                ? resolveYaw(args[1], player, npcLocation.getYaw())
                : Optional.of(npcLocation.getYaw());

        if (yawOpt.isEmpty()) return;

        npcLocation.setYaw(DirectionUtils.toNpcYaw(yawOpt.get()));
        npcLocation.setPitch(0);

        boolean success = createNPC(player, npcLocation, npcID);

        if (success) {
            sendSuccessMessage(player, npcLocation);
        } else {
            new BukkitMsgBuilder("&cFailed to create NPC! Please try again.")
                    .send(player);
        }
    }

    /**
     * Resolves yaw input from:
     * - Compass directions (north, southeast, etc.)
     * - Relative directions (left, right, back, forward)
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
            // Not numeric, fall through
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
     * Creates the NPC at the specified location.
     */
    private boolean createNPC(Player player, Location location, String npcID) {
        try {
            NpcData data = new NpcData(npcID, player.getUniqueId(), location);
            data.setDisplayName("<empty>");
            data.setSkin("rextex3000");

            Npc npc = FancyNpcsPlugin.get()
                    .getNpcAdapter()
                    .apply(data);

            FancyNpcsPlugin.get().getNpcManager().registerNpc(npc);
            npc.create();
            npc.spawnForAll();
            FancyNpcsPlugin.get().getNpcManager().saveNpcs(true);

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Sends success message to player.
     */
    private void sendSuccessMessage(Player player, Location location) {
        float yaw = location.getYaw();

        String directionName = DirectionUtils.getDirectionLabel(yaw);
        String arrow = getDirectionArrow(yaw);

        new BukkitMsgBuilder(
                "&aNPC created at &d" + location.getWorld().getName() +
                        "&a at &d" + String.format("%.1f, %.1f, %.1f",
                        location.getX(), location.getY(), location.getZ()) +
                        "&a facing &d" + directionName + " &7" + arrow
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
    public List<String> getCompletions(CommandSender sender) {
        return List.of("<npc id>");
    }

    @Override
    public List<String> getContextCompletions(CommandSender sender, String[] args) {
        if (args.length == 2) {
            return List.of(
                    "north", "south", "east", "west",
                    "left", "right", "back", "forward",
                    "0", "90", "180", "270"
            );
        }
        return List.of();
    }
}
