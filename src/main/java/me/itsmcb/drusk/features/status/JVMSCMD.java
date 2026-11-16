package me.itsmcb.drusk.features.status;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.common.api.utils.TimeUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.lang.management.ManagementFactory;
import java.text.DecimalFormat;
import java.util.List;

public class JVMSCMD extends DruskSenderSubCommand {

    public JVMSCMD(@NotNull DruskContext context) {
        super(context, "jvm", "View status of the JVM", "drusk.admin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        TextUtils.send(sender, "<dark_gray><st>     </st> <gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray>[ <dark_aqua>JVM Status</dark_aqua> ]<gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray> <st>     </st></dark_gray>");

        // Memory
        double memoryUsed = ((Runtime.getRuntime().totalMemory() / 1048576f) - (Runtime.getRuntime().freeMemory() / 1048576f));
        double memoryTotal = (Runtime.getRuntime().totalMemory() / 1048576f);
        double memoryUsedPercent = ((memoryUsed / memoryTotal) * 100);
        DecimalFormat percentDecimalFormat = new DecimalFormat("#.##");

        TextUtils.send(sender, "<dark_gray>╠═ <gray>Uptime: <dark_aqua><uptime></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("uptime", TimeUtils.formatSecondsToTime((int) (ManagementFactory.getRuntimeMXBean().getUptime() / 1000))));
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Memory Usage: <dark_aqua><pct>%</dark_aqua> (<dark_aqua><used> mb</dark_aqua>/<dark_aqua><total> mb</dark_aqua>)</gray></dark_gray>",
                Placeholder.unparsed("pct", percentDecimalFormat.format(memoryUsedPercent)),
                Placeholder.unparsed("used", percentDecimalFormat.format(memoryUsed)),
                Placeholder.unparsed("total", percentDecimalFormat.format(memoryTotal)));
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Platform: <dark_aqua><arch></dark_aqua> (<dark_aqua><os></dark_aqua>)</gray></dark_gray>",
                Placeholder.unparsed("arch", System.getProperty("os.arch")),
                Placeholder.unparsed("os", System.getProperty("os.name")));

        // JVM
        String jvmName = ManagementFactory.getRuntimeMXBean().getVmName();
        String jvmVendor = ManagementFactory.getRuntimeMXBean().getVmVendor();
        String jvmVersion = ManagementFactory.getRuntimeMXBean().getVmVersion();
        String javaVersion = ManagementFactory.getRuntimeMXBean().getSpecVersion();
        TextUtils.send(sender, "<dark_gray>╠═ <gray>JVM: <dark_aqua><name></dark_aqua> - <dark_aqua><vendor></dark_aqua> - <dark_aqua><ver></dark_aqua> (Java <dark_aqua><java></dark_aqua>)</gray></dark_gray>",
                Placeholder.unparsed("name", jvmName),
                Placeholder.unparsed("vendor", jvmVendor),
                Placeholder.unparsed("ver", jvmVersion),
                Placeholder.unparsed("java", javaVersion));
        // Processors
        TextUtils.send(sender, "<dark_gray>╠═ <gray>CPU Processors: <dark_aqua><cpus></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("cpus", String.valueOf(Runtime.getRuntime().availableProcessors())));
        // Threads
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Active Threads: <dark_aqua><threads></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("threads", String.valueOf(ManagementFactory.getThreadMXBean().getThreadCount())));
        // Flags
        TextUtils.send(sender, "<dark_gray>╠═ <gray>Flags: <dark_aqua><flags></dark_aqua></gray></dark_gray>",
                Placeholder.unparsed("flags", String.join(", ", ManagementFactory.getRuntimeMXBean().getInputArguments())));
    }
}