package me.itsmcb.drusk.features.creative;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskAPI;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class WhatToBuildCmd extends DruskRootCommand {

    public WhatToBuildCmd(@NotNull DruskContext context) {
        super(context, "whattobuild", "Generate a random build idea.", "drusk.whattobuild", true);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        TextUtils.send(player,
                "<gray>Here are three randomly generated build ideas:</gray>"
                        + "\n<gray>- <light_purple><s1></light_purple> style <light_purple><t1></light_purple></gray>"
                        + "\n<gray>- <light_purple><s2></light_purple> style <light_purple><t2></light_purple></gray>"
                        + "\n<gray>- <light_purple><s3></light_purple> style <light_purple><t3></light_purple></gray>",
                Placeholder.unparsed("s1", DruskAPI.randomBuildStyle()),
                Placeholder.unparsed("t1", DruskAPI.randomBuildThing()),
                Placeholder.unparsed("s2", DruskAPI.randomBuildStyle()),
                Placeholder.unparsed("t2", DruskAPI.randomBuildThing()),
                Placeholder.unparsed("s3", DruskAPI.randomBuildStyle()),
                Placeholder.unparsed("t3", DruskAPI.randomBuildThing())
        );
    }
}