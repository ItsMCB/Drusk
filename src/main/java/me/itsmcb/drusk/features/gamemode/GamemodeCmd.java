package me.itsmcb.drusk.features.gamemode;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class GamemodeCmd extends DruskRootCommand {

    public GamemodeCmd(@NotNull DruskContext context) {
        super(context, "gamemode", "Manage game mode of self and others.", "drusk.gamemode", true);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new CreativeCmd(context),
                new SurvivalCmd(context),
                new AdventureCmd(context),
                new SpectatorCmd(context)
        );
    }

    public static void setGameMode(@NotNull Player playerTrying, @NotNull GameMode gameMode, @NotNull Player playerAffected) {
        TextUtils.send(playerTrying,
                "<gray>Set gamemode of <green><player></green> to <green><mode></green>.</gray>",
                Placeholder.unparsed("player", playerAffected.getName()),
                Placeholder.unparsed("mode", gameMode.name())
        );
        playerAffected.setGameMode(gameMode);
    }
}