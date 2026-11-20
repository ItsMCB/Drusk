package me.itsmcb.drusk.features.character;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CharacterCmd extends DruskRootCommand {

    private final CharacterDialogs dialogs;

    public CharacterCmd(@NotNull DruskContext context) {
        super(context, "char", "Create, use, and share characters", "drusk.character", true);
        this.dialogs = new CharacterDialogs(context);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new CharSaveSCmd(context),
                new CharApplySCmd(context),
                new CharResetSCmd(context)
        );
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        dialogs.openMainDialog(player);
    }
}