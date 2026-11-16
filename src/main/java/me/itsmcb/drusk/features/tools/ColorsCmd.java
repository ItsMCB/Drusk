package me.itsmcb.drusk.features.tools;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ColorsCmd extends DruskRootCommand {

    private final VexelArg<String> INPUT_ARG;

    public ColorsCmd(@NotNull DruskContext context) {
        super(context, "colors", "View color and formatting codes", "drusk.colors", false);
        this.INPUT_ARG = VexelArg.builder("text", StringArgumentType.greedyString(), String.class, "Optional text to format and split")
                .optional()
                .build();
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new ColorViewSCmd(context),
                new GetTranslationSCmd(context)
        );
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(INPUT_ARG);
    }

    @Override
    protected void executeAsSender(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull CommandSender sender,
                                   @NotNull VexelCommandPath path) {
        String input = optionalArg(ctx, INPUT_ARG);
        if (input == null) {
            sender.sendMessage(ColorViewSCmd.getColorExamplesMsg());
            return;
        }
        ChatUtils.splitText(input).forEach(sender::sendMessage);
    }
}