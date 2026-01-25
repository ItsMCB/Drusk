package me.itsmcb.drusk.features.tools;

import me.itsmcb.vexelcore.bukkit.api.command.CustomCommand;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;

public class GetTranslationSCmd extends CustomCommand {
    public GetTranslationSCmd() {
        super("gettranslation", "Retrieve any globally registered translation by key", "drusk.colors");
    }

    @Override
    public void executeAsAnyCommandSender(CommandSender sender, String[] args) {
        if (args.length == 0) {
            return;
        }
        String key = args[0];
        sender.sendMessage(Component.translatable(key));
    }
}
