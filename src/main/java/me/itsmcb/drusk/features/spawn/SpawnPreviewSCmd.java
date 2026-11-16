package me.itsmcb.drusk.features.spawn;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpawnPreviewSCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> TYPE_ARG;

    public SpawnPreviewSCmd(@NotNull DruskContext context) {
        super(context, "preview", "Preview the spawn location", "drusk.spawn.set", "spawn");
        this.TYPE_ARG = VexelArg.builder("type", StringArgumentType.word(), String.class, "Spawn type: 'firstjoin' or 'regular'")
                .optional()
                .suggests(List.of("firstjoin", "regular"))
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(TYPE_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String type = optionalArg(ctx, TYPE_ARG);
        boolean isFirstJoin = "firstjoin".equalsIgnoreCase(type);
        context.getSpawnService().teleportToSpawn(player, isFirstJoin, false, true, null);
    }
}