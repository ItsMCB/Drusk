package me.itsmcb.drusk.features.spawn;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.FlagParser;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelFlag;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelFlags;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpawnSetSCmd extends DruskPlayerSubCommand {

    private final VexelFlags spawnFlags;
    private final VexelArg<String> OPTIONS_ARG;

    public SpawnSetSCmd(@NotNull DruskContext context) {
        super(context, "set", "Set the spawn location", "drusk.spawn.set", "spawn");
        this.spawnFlags = VexelFlags.builder()
                .flag(VexelFlag.booleanFlag("center", "Snap coordinates to center of block"))
                .build();
        this.OPTIONS_ARG = VexelArg.builder("options", StringArgumentType.greedyString(), String.class, "Optional: [firstjoin|regular] [--center]")
                .optional()
                .suggests(List.of("firstjoin", "regular", "--center"))
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(OPTIONS_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        Location location = player.getLocation().clone();
        FlagParser flags = spawnFlags.parse(optionalArg(ctx, OPTIONS_ARG));

        if (flags.hasFlag("center")) {
            location.setX(location.getBlockX() + 0.5);
            location.setZ(location.getBlockZ() + 0.5);
        }

        boolean isFirstJoin = !flags.getPositionalArgs().isEmpty()
                && flags.getPositionalArgs().getFirst().equalsIgnoreCase("firstjoin");

        // Check if firstjoin or regular
        if (isFirstJoin) {
            context.getSpawnService().setSpawn(true, location);
            TextUtils.send(player, "<yellow>Set first join spawn.</yellow>");
        } else {
            context.getSpawnService().setSpawn(false, location);
            TextUtils.send(player, "<yellow>Set world spawn!</yellow>");
        }
    }
}