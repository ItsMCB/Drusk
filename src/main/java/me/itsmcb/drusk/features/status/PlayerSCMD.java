package me.itsmcb.drusk.features.status;

import com.destroystokyo.paper.ClientOption;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskSenderSubCommand;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.framework.FlagParser;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelFlag;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelFlags;
import me.itsmcb.vexelcore.bukkit.api.utils.PluginUtils;
import me.itsmcb.vexelcore.common.api.utils.TimeUtils;
import net.coreprotect.CoreProtectAPI;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PlayerSCMD extends DruskSenderSubCommand {

    private final VexelArg<String> PLAYER_ARG;
    private final VexelFlags playerFlags;
    private final VexelArg<String> FLAGS_ARG;

    public PlayerSCMD(@NotNull DruskContext context) {
        super(context, "player", "View status of a player", "drusk.admin");
        this.PLAYER_ARG = VexelArg.builder("player", StringArgumentType.word(), String.class, "Target player name")
                .suggests(() -> VexelCoreBukkitAPI.getCacheManager().getAllPlayerUsernames())
                .build();
        this.playerFlags = VexelFlags.builder()
                .flag(VexelFlag.booleanFlag("full", "Include cached profile, client info, and CoreProtect data"))
                .build();
        this.FLAGS_ARG = playerFlags.asArg("flags", "Optional flags: --full");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG, FLAGS_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull CommandSender sender) {
        String targetName = requireArg(ctx, PLAYER_ARG);
        FlagParser flags = playerFlags.parse(optionalArg(ctx, FLAGS_ARG));
        boolean full = flags.hasFlag("full");

        // Resolve online or locally-cached players immediately; push uncached Mojang lookups off the main thread
        Player exactOnline = Bukkit.getPlayerExact(targetName);
        OfflinePlayer cachedOffline = exactOnline != null ? exactOnline : Bukkit.getOfflinePlayerIfCached(targetName);
        if (cachedOffline != null) {
            displayPlayerStatus(sender, cachedOffline, targetName, full);
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(context.getDrusk(), () -> {
            OfflinePlayer resolved = Bukkit.getOfflinePlayer(targetName);
            Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                if (sender instanceof Player p && !p.isOnline()) {
                    return;
                }
                displayPlayerStatus(sender, resolved, targetName, full);
            });
        });
    }

    private void displayPlayerStatus(@NotNull CommandSender sender,
                                     @NotNull OfflinePlayer selectedPlayer,
                                     @NotNull String targetName,
                                     boolean full) {
        // Offline data
        String resolvedName = selectedPlayer.getName() != null ? selectedPlayer.getName() : targetName;
        String playtime = TimeUtils.formatSecondsToTime(selectedPlayer.getStatistic(Statistic.TOTAL_WORLD_TIME) / 20);

        TextUtils.send(sender,
                "<dark_gray><st>     </st> <gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray>[ <dark_aqua>Player Status<op></dark_aqua> ]<gray><st>     </st></gray> <st>     </st> <gray><st>     </st></gray> <st>     </st></dark_gray>",
                Placeholder.parsed("op", selectedPlayer.isOp() ? " <gray>(<light_purple>Operator</light_purple>)</gray>" : ""));
        TextUtils.send(sender, "<dark_gray>╔ <dark_aqua><bold>Offline Player Data</bold></dark_aqua></dark_gray>");
        TextUtils.sendCopyable(sender, "Username", resolvedName);
        TextUtils.sendCopyable(sender, "UUID", selectedPlayer.getUniqueId().toString());
        TextUtils.sendCopyable(sender, "Server Playtime", playtime);

        if (full) {
            // VexelCore cached player data (async)
            VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(selectedPlayer.getUniqueId())
                    .thenAccept(cachedPlayer -> Bukkit.getScheduler().runTask(context.getPlugin(), () -> {
                        if (cachedPlayer == null || (sender instanceof Player p && !p.isOnline())) {
                            return;
                        }
                        TextUtils.send(sender, "<dark_gray>║</dark_gray>");
                        TextUtils.send(sender, "<dark_gray>╠ <dark_aqua><bold>Cached Player Data (VexelCore)</bold></dark_aqua></dark_gray>");
                        TextUtils.sendCopyable(sender, "Username", cachedPlayer.getUsername());
                        TextUtils.sendCopyable(sender, "UUID", cachedPlayer.getUUID().toString());
                        String skinValue = cachedPlayer.getPlayerSkinData().getTexture();
                        String skinSignature = cachedPlayer.getPlayerSkinData().getSignature();
                        TextUtils.sendHiddenCopyable(sender, "Skin Value", skinValue);
                        TextUtils.sendHiddenCopyable(sender, "Skin Signature", skinSignature);
                    }))
                    .exceptionally(ex -> null);
        }

        // Online data
        Player selectedOnlinePlayer = selectedPlayer.getPlayer();
        if (selectedOnlinePlayer == null) {
            return;
        }
        TextUtils.send(sender, "<dark_gray>║</dark_gray>");
        TextUtils.send(sender, "<dark_gray>╠ <dark_aqua><bold>Online Player Data</bold></dark_aqua></dark_gray>");
        String worldKey = selectedOnlinePlayer.getWorld().getKey().asString();
        TextUtils.send(sender,
                "<dark_gray>╠═ <gray>World: <click:run_command:'/world teleport " + worldKey + "'><hover:show_text:'<gray>Click to teleport</gray>'><dark_aqua><world></dark_aqua></hover></click></gray></dark_gray>",
                Placeholder.unparsed("world", selectedOnlinePlayer.getWorld().getName()));
        TextUtils.sendCopyable(sender, "Ping", String.valueOf(selectedOnlinePlayer.getPing()));
        if (selectedOnlinePlayer.getAddress() != null) {
            TextUtils.sendHiddenCopyable(sender, "IP Address", String.valueOf(selectedOnlinePlayer.getAddress().getAddress()));
        }

        if (full) {
            String brand = selectedOnlinePlayer.getClientBrandName() != null ? selectedOnlinePlayer.getClientBrandName() : "Unknown";
            TextUtils.sendCopyable(sender, "Client Brand", brand);
            TextUtils.sendCopyable(sender, "Client View Distance", String.valueOf(selectedOnlinePlayer.getViewDistance()));
            TextUtils.send(sender, "<dark_gray>╠═ <gray>Client Locale: <dark_aqua><locale> | <country></dark_aqua></gray></dark_gray>",
                    Placeholder.unparsed("locale", selectedOnlinePlayer.locale().getDisplayName()),
                    Placeholder.unparsed("country", selectedOnlinePlayer.locale().getCountry()));
            TextUtils.send(sender, "<dark_gray>╠═ <gray>Client Chat Visibility: <dark_aqua><vis></dark_aqua></gray></dark_gray>",
                    Placeholder.unparsed("vis", selectedOnlinePlayer.getClientOption(ClientOption.CHAT_VISIBILITY).name()));

            // CoreProtect data
            TextUtils.send(sender, "<dark_gray>║</dark_gray>");
            TextUtils.send(sender, "<dark_gray>╠ <dark_aqua><bold>CoreProtect Data</bold></dark_aqua></dark_gray>");
            CoreProtectAPI coreProtectAPI = PluginUtils.getCoreProtect();
            if (coreProtectAPI == null) { // Ensure we have access to the API
                TextUtils.send(sender, "<red>CoreProtect is not installed.</red>");
                return;
            }
            new BukkitRunnable() {
                @Override
                public void run() {
                    List<String[]> blocksBrokenLookup = coreProtectAPI.performLookup(2630000, Collections.singletonList(resolvedName), null, null, null, Arrays.asList(0), 0, null);
                    List<String[]> blocksPlacedLookup = coreProtectAPI.performLookup(2630000, Collections.singletonList(resolvedName), null, null, null, Arrays.asList(1), 0, null);
                    List<String[]> interactionLookup = coreProtectAPI.performLookup(2630000, Collections.singletonList(resolvedName), null, null, null, Arrays.asList(2), 0, null);

                    Bukkit.getScheduler().runTask(context.getPlugin(), () -> {
                        if (sender instanceof Player p && !p.isOnline()) {
                            return;
                        }
                        sendCoreProtectHeader(sender, "Blocks Broken", resolvedName);
                        sendCoreProtectLookupFormatted(coreProtectAPI, blocksBrokenLookup, sender);
                        sendCoreProtectHeader(sender, "Blocks Placed", resolvedName);
                        sendCoreProtectLookupFormatted(coreProtectAPI, blocksPlacedLookup, sender);
                        sendCoreProtectHeader(sender, "Interactions", resolvedName);
                        sendCoreProtectLookupFormatted(coreProtectAPI, interactionLookup, sender);
                    });
                }
            }.runTaskAsynchronously(context.getDrusk());
        }
    }

    private void sendCoreProtectHeader(@NotNull CommandSender sender, @NotNull String title, @NotNull String playerName) {
        TextUtils.send(sender,
                "<dark_gray>╠═ <gray><click:suggest_command:'/co lookup " + TextUtils.escapeSingleQuotes(playerName) + " time:1w '><hover:show_text:'View more logs'><title>:</hover></click></gray></dark_gray>",
                Placeholder.unparsed("title", title));
    }

    private void sendCoreProtectLookupFormatted(@NotNull CoreProtectAPI api, List<String[]> list, @NotNull CommandSender sender) {
        if (list == null) {
            return;
        }
        for (int i = 0; i < Math.min(list.size(), 3); i++) {
            CoreProtectAPI.ParseResult parseResult = api.parseResult(list.get(i));
            int x = parseResult.getX();
            int y = parseResult.getY();
            int z = parseResult.getZ();
            TextUtils.send(sender,
                    "<dark_gray>╠══ <blue><mat></blue> <gray>-</gray> <yellow><click:run_command:'/teleport " + x + " " + y + " " + z + "'><hover:show_text:'<gray>Click to teleport</gray>'>@ <coords></hover></click></yellow></dark_gray>",
                    Placeholder.unparsed("mat", parseResult.getType().name()),
                    Placeholder.unparsed("coords", x + " " + y + " " + z));
        }
    }
}