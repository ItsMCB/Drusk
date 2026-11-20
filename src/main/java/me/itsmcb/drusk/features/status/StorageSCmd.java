package me.itsmcb.drusk.features.status;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.common.api.text.Icon;
import me.itsmcb.vexelcore.common.api.utils.FileUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.List;

public class StorageSCmd extends DruskSenderSubCommand {

    public StorageSCmd(@NotNull DruskContext context) {
        super(context, "storage", "View the disk utilization of the server", "drusk.admin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        File pluginsFolder = Bukkit.getServer().getPluginsFolder();
        File serverFolder = pluginsFolder.getAbsoluteFile().getParentFile().getAbsoluteFile();
        String rootPath = serverFolder.getAbsolutePath();
        String escapedPath = TextUtils.escapeSingleQuotes(rootPath);

        // Compute recursive disk sizes off the main thread 
        Bukkit.getScheduler().runTaskAsynchronously(context.getDrusk(), () -> {
            String rootSize = FileUtils.getRecursiveFileSizeFormatted(serverFolder);
            String pluginsSize = FileUtils.getRecursiveFileSizeFormatted(pluginsFolder);
            String availSize = FileUtils.getRecursiveFileSizeFormatted(FileUtils.getDiskAvailableBytes());
            String totalSize = FileUtils.getRecursiveFileSizeFormatted(FileUtils.getDiskTotalBytes());

            Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                if (sender instanceof Player p && !p.isOnline()) {
                    return;
                }
                TextUtils.send(sender,
                        "<hover:show_text:'<gray>Path: <dark_aqua><path></dark_aqua></gray>'><dark_gray><st>     </st> <gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray>[ <dark_aqua>Storage</dark_aqua> ]<gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray> <st>     </st></dark_gray></hover>",
                        Placeholder.unparsed("path", rootPath));
                TextUtils.send(sender, "<dark_gray>╔ <dark_aqua><bold>Server Folder</bold></dark_aqua></dark_gray>");
                TextUtils.send(sender,
                        "<dark_gray>╠═ <gray>Root: <click:copy_to_clipboard:'" + escapedPath + "'><hover:show_text:'<blue>" + Icon.TRIANGLE_POINTING_RIGHT + "</blue> <gray>Click to copy path\n<path></gray>'><dark_aqua><size></dark_aqua></hover></click></gray></dark_gray>",
                        Placeholder.unparsed("path", rootPath),
                        Placeholder.unparsed("size", rootSize));
                TextUtils.send(sender, "<dark_gray>╠═ <gray>Plugins: <dark_aqua><size></dark_aqua></gray></dark_gray>",
                        Placeholder.unparsed("size", pluginsSize));
                TextUtils.send(sender, "<dark_gray>║</dark_gray>");
                TextUtils.send(sender, "<dark_gray>╠ <dark_aqua><bold>System</bold></dark_aqua></dark_gray>");
                TextUtils.send(sender, "<dark_gray>╠═ <gray>Available Disk Space: <dark_aqua><size></dark_aqua></gray></dark_gray>",
                        Placeholder.unparsed("size", availSize));
                TextUtils.send(sender, "<dark_gray>╠═ <gray>Total Disk Space: <dark_aqua><size></dark_aqua></gray></dark_gray>",
                        Placeholder.unparsed("size", totalSize));
            });
        });
    }
}