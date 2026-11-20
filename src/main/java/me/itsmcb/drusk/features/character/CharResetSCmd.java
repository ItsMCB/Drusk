package me.itsmcb.drusk.features.character;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CharResetSCmd extends DruskPlayerSubCommand {

    public CharResetSCmd(@NotNull DruskContext context) {
        super(context, "reset", "Reset your nickname and skin customization", "drusk.character");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        context.getCharacterService().resetCharacter(player);
    }
}