package me.itsmcb.drusk.features.tab;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.BukkitFeature;
import me.itsmcb.vexelcore.bukkit.VexelCoreRunnable;
import me.itsmcb.vexelcore.bukkit.VexelCoreRunnableInfo;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public class TabFeat extends BukkitFeature {

    private final Drusk instance;

    public TabFeat(Drusk instance) {
        super("tab", "Tab list", "tab", instance);
        this.instance = instance;
    }

    @Override
    public List<VexelCoreRunnableInfo> runnables() {
        String rawName = instance.getMainConfig().get().getString("tab.name");
        String name = rawName == null ? "%player_name%" : rawName;
        String top = format(instance.getMainConfig().get().getStringList("tab.top"));
        String bottom = format(instance.getMainConfig().get().getStringList("tab.bottom"));
        VexelCoreRunnable runnable = new VexelCoreRunnable() {
            @Override
            public void run() {
                if (!instance.isEnabled()) {
                    return;
                }
                // Run playerListName & PAPI expansion evaluation on the primary server thread
                Bukkit.getScheduler().runTask(instance, () -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        Component header = new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, top)).get();
                        Component footer = new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, bottom)).get();
                        player.sendPlayerListHeaderAndFooter(header, footer);
                        Component newName = new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, name)).get();
                        player.playerListName(newName);
                    }
                });
            }
        };
        return List.of(new VexelCoreRunnableInfo(runnable, VexelCoreRunnableInfo.RunnableType.REPEAT_ASYNC, 0, 20));
    }

    @Override
    public void disableTriggers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            player.playerListName(null);
        }
    }

    private String format(List<String> strings) {
        if (strings == null || strings.isEmpty()) {
            return "";
        }
        return String.join("\n", strings);
    }
}