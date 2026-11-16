package me.itsmcb.drusk.features.status;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.common.api.vendor.MinecraftSoftwareVendor;
import me.itsmcb.vexelcore.common.api.vendor.MinecraftSoftwareVendorUtil;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ServerSCMD extends DruskSenderSubCommand {

    public ServerSCMD(@NotNull DruskContext context) {
        super(context, "server", "View status of the server", "drusk.admin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        Server server = context.getDrusk().getServer();
        TextUtils.send(sender, "<dark_gray><st>     </st> <gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray>[ <dark_aqua>Server Status</dark_aqua> ]<gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray> <st>     </st></dark_gray>");
        TextUtils.sendCopyable(sender, "IP", server.getIp());
        TextUtils.sendCopyable(sender, "Port", String.valueOf(server.getPort()));
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Slots: <dark_aqua><online></dark_aqua>/<dark_aqua><max></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("online", String.valueOf(server.getOnlinePlayers().size())),
                Placeholder.unparsed("max", String.valueOf(server.getMaxPlayers())));
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Nether: <dark_aqua><val></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("val", server.getAllowNether() ? "Enabled" : "Disabled"));
        TextUtils.send(sender, "<dark_gray>╠═ <gray>The End: <dark_aqua><val></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("val", server.getAllowEnd() ? "Enabled" : "Disabled"));
        TextUtils.sendCopyable(sender, "Version", server.getVersion());
        TextUtils.sendCopyable(sender, "View Distance", String.valueOf(server.getViewDistance()));
        TextUtils.sendCopyable(sender, "Default Game Mode", server.getDefaultGameMode().name());
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Whitelist: <dark_aqua><val></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("val", server.isWhitelistEnforced() ? "Enabled" : "Disabled"));
        server.getWhitelistedPlayers().forEach(wlp -> {
            if (wlp.getName() != null) {
                TextUtils.send(sender,
                        "<dark_gray>╠══ <click:copy_to_clipboard:'" + TextUtils.escapeSingleQuotes(wlp.getName()) + "'><hover:show_text:'<gray>Click to copy</gray>'><dark_aqua><name></dark_aqua></hover></click></dark_gray>",
                        Placeholder.unparsed("name", wlp.getName()));
            }
        });

        // Send vendor information
        TextUtils.send(sender, "<dark_gray>║</dark_gray>");
        TextUtils.send(sender, "<dark_gray>╠ <dark_aqua><bold>Vendor Information</bold></dark_aqua></dark_gray>");
        if (MinecraftSoftwareVendorUtil.vendorExists(server.getName())) {
            MinecraftSoftwareVendor vendor = MinecraftSoftwareVendorUtil.getVendorInformation(MinecraftSoftwareVendorUtil.getVendor(server.getName()));
            TextUtils.send(sender, "<dark_gray>╠═ <gray>Name: <dark_aqua><name></dark_aqua></gray></dark_gray>",
                    Placeholder.unparsed("name", server.getName()));
            TextUtils.sendUrl(sender, "Website", vendor.getWebsite(), "Click to open website");
            TextUtils.sendUrl(sender, "Documentation", vendor.getDocumentation(), "Click to open documentation website");
            TextUtils.sendUrl(sender, "Builds (Downloads)", vendor.getBuilds(), "Click to open builds website");
            TextUtils.sendUrl(sender, "Discord (Support)", vendor.getDiscord(), "Click to open Discord");
            TextUtils.sendUrl(sender, "Source", vendor.getSource(), "Click to open source code");
            TextUtils.sendUrl(sender, "Report Issue", vendor.getIssues(), "Click to open issue tracker");
        } else {
            TextUtils.send(sender, "<dark_gray>╠═ <gray>Type: <dark_aqua><name></dark_aqua></gray></dark_gray>",
                    Placeholder.unparsed("name", server.getName()));
        }
    }
}