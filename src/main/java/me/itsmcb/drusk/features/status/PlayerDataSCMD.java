package me.itsmcb.drusk.features.status;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.WorldUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PlayerDataSCMD extends DruskSenderSubCommand {

    private final VexelArg<String> ACTION_ARG;
    private final VexelArg<String> WORLD_ARG;

    public PlayerDataSCMD(@NotNull DruskContext context) {
        super(context, "playerdata", "Manage playerdata", "drusk.admin");
        this.ACTION_ARG = VexelArg.choice("action", "Action to perform (delete)", List.of("delete"));
        this.WORLD_ARG = VexelArg.builder("world", StringArgumentType.string(), String.class, "Loaded world name or key")
                .suggests(() -> Bukkit.getWorlds().stream().map(w -> w.getKey().asString()).toList())
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(ACTION_ARG, WORLD_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        String action = requireArg(ctx, ACTION_ARG);
        String worldInput = requireArg(ctx, WORLD_ARG);

        if (!action.equalsIgnoreCase("delete")) {
            TextUtils.send(sender, "<red>Unknown action. Use 'delete'.</red>");
            return;
        }

        NamespacedKey worldKey = NamespacedKey.fromString(worldInput);
        World world = worldKey != null ? Bukkit.getWorld(worldKey) : Bukkit.getWorld(worldInput);
        if (world == null) {
            world = Bukkit.getWorld(worldInput);
        }
        if (world == null) {
            TextUtils.send(sender, "<red>World must be loaded!</red>");
            return;
        }

        TextUtils.send(sender,
                "<red>Deleting player data for world <yellow><world></yellow> and shutting down....</red>",
                Placeholder.unparsed("world", world.getName()));
        for (Player onlinePlayer : context.getDrusk().getServer().getOnlinePlayers()) {
            onlinePlayer.kick(TextUtils.mm("<red>Kicking players to remove data...</red>"));
        }
        WorldUtils.deletePlayerData(world);
        context.getDrusk().getServer().shutdown();
    }
}