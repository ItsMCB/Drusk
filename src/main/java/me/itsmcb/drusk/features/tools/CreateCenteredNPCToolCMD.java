package me.itsmcb.drusk.features.tools;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.oliver.fancynpcs.api.FancyNpcsPlugin;
import de.oliver.fancynpcs.api.Npc;
import de.oliver.fancynpcs.api.NpcData;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.DirectionUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PluginUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class CreateCenteredNPCToolCMD extends DruskRootCommand {

    private final VexelArg<String> ID_ARG;
    private final VexelArg<String> DIRECTION_ARG;

    public CreateCenteredNPCToolCMD(@NotNull DruskContext context) {
        super(context, "create-centered-npc", "Create NPCs with directional support", "drusk.admin", true);
        this.ID_ARG = VexelArg.word("id", "NPC ID");
        this.DIRECTION_ARG = VexelArg.builder("direction", StringArgumentType.word(), String.class, "Compass, relative, or numeric yaw")
                .optional()
                .suggests(DirectionUtils.getRelativeAndCompassCompletions())
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(ID_ARG, DIRECTION_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        if (!PluginUtils.pluginIsLoaded("FancyNpcs")) {
            TextUtils.send(player, "<red>FancyNpcs plugin is not installed!</red>");
            return;
        }

        String npcID = requireArg(ctx, ID_ARG);
        Location npcLocation = player.getLocation()
                .toCenterLocation()
                .subtract(0, 0.5, 0);

        String dirInput = optionalArg(ctx, DIRECTION_ARG);
        // Resolve yaw input (direction, relative, or numeric)
        Optional<Float> yawOpt = dirInput != null
                ? DirectionUtils.resolveYawWithError(dirInput, player, npcLocation.getYaw())
                : Optional.of(npcLocation.getYaw());

        if (yawOpt.isEmpty()) return;

        npcLocation.setYaw(DirectionUtils.toNpcYaw(yawOpt.get()));
        npcLocation.setPitch(0);

        boolean success = createNPC(player, npcLocation, npcID);

        if (success) {
            sendSuccessMessage(player, npcLocation);
        } else {
            TextUtils.send(player, "<red>Failed to create NPC! Please try again.</red>");
        }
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
        String arrow = DirectionUtils.getDirectionArrow(yaw);

        TextUtils.send(player,
                "<green>NPC created at <light_purple><world></light_purple> at <light_purple><coords></light_purple> facing <light_purple><dir></light_purple> <gray><arrow></gray></green>",
                Placeholder.unparsed("world", location.getWorld().getName()),
                Placeholder.unparsed("coords", String.format("%.1f, %.1f, %.1f",
                        location.getX(), location.getY(), location.getZ())),
                Placeholder.unparsed("dir", directionName),
                Placeholder.unparsed("arrow", arrow)
        );
    }
}