package me.itsmcb.drusk.features.weext;

import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class WERun {

    public static void runWECmd(@NotNull String cmd, @NotNull Player player) {
        Component ranCmd = TextUtils.mm("<gray>Running command: <dark_aqua>/<cmd></dark_aqua> </gray>",
                        Placeholder.unparsed("cmd", cmd))
                .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Click to copy command</gray>")))
                .clickEvent(ClickEvent.suggestCommand("/" + cmd));
        Component undo = TextUtils.mm("<dark_gray>[<red>//undo</red>]</dark_gray>")
                .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Click to run //undo</gray>")))
                .clickEvent(ClickEvent.runCommand("/undo"));
        player.sendMessage(Component.empty().append(ranCmd).append(undo));
        player.performCommand(cmd);
    }
}