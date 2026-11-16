package me.itsmcb.drusk.features.drusk;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ReloadSCmd extends DruskSenderSubCommand {

    public ReloadSCmd(@NotNull DruskContext context) {
        super(context, "reload", "Reload configurations", "drusk.admin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        context.getDrusk().resetManagers();
        TextUtils.send(sender, "<green>Reload successful.</green>");
    }
}