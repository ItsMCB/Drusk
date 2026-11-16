package me.itsmcb.drusk.features.tools;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class GetTranslationSCmd extends DruskSenderSubCommand {

    private final VexelArg<String> KEY_ARG;

    public GetTranslationSCmd(@NotNull DruskContext context) {
        super(context, "gettranslation", "Retrieve any globally registered translation by key", "drusk.colors");
        this.KEY_ARG = VexelArg.builder("key", StringArgumentType.greedyString(), String.class, "Translation key")
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(KEY_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        String key = requireArg(ctx, KEY_ARG);
        sender.sendMessage(Component.translatable(key));
    }
}