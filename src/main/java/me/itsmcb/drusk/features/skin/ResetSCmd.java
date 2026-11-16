package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ResetSCmd extends DruskPlayerSubCommand {

    public ResetSCmd(@NotNull DruskContext context) {
        super(context, "reset", "Resets skin to default.", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        context.getCharacterService().clearActiveSkin(player.getUniqueId());
        PlayerUtils.setRealSkin(player, player, context.getDrusk());
        TextUtils.send(player, "<green>Reset your skin.</green>");
    }
}