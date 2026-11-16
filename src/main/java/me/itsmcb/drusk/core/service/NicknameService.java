package me.itsmcb.drusk.core.service;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.features.nickname.Nickname;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NicknameService {

    public static final String SAVE_ROUTE = "nicknames";

    private final Drusk instance;

    public NicknameService(@NotNull Drusk instance) {
        this.instance = instance;
    }

    public static boolean isValidNickname(@Nullable String input) {
        if (input == null || input.isBlank()) {
            return false;
        }
        String visible = ChatUtils.stripFormattingCodes(input).trim();
        return !visible.isEmpty() && visible.length() < 26; // 1-25 visible characters
    }

    public static @NotNull String sanitizeForPermissions(@NotNull Player actor, @NotNull String rawInput) {
        String trimmed = rawInput.trim();
        if (actor.hasPermission("drusk.character.color") || actor.hasPermission("drusk.admin")) {
            return trimmed;
        }
        return ChatUtils.stripFormattingCodes(trimmed).trim();
    }

    public static boolean isImpersonating(@NotNull Player target, @NotNull String sanitizedNickname) {
        String stripped = ChatUtils.stripFormattingCodes(sanitizedNickname).trim();
        if (stripped.equalsIgnoreCase(target.getName())) {
            return false;
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.getUniqueId().equals(target.getUniqueId())
                    && online.getName().equalsIgnoreCase(stripped)) {
                return true;
            }
        }
        for (String cachedName : VexelCoreBukkitAPI.getCacheManager().getAllPlayerUsernames()) {
            if (!cachedName.equalsIgnoreCase(target.getName())
                    && cachedName.equalsIgnoreCase(stripped)) {
                return true;
            }
        }
        return false;
    }

    public @NotNull Map<UUID, String> getNicknames() {
        List<?> raw = instance.getCharacters().get().getList(SAVE_ROUTE);
        Map<UUID, String> nicknamesMap = new HashMap<>();
        if (raw == null) {
            return nicknamesMap;
        }
        for (Object obj : raw) {
            if (obj instanceof Nickname nn && nn.getPlayer() != null && nn.getName() != null) {
                nicknamesMap.put(nn.getPlayer(), nn.getName());
            }
        }
        return nicknamesMap;
    }

    public @Nullable String getNickname(@NotNull UUID uuid) {
        return getNicknames().get(uuid);
    }

    public void setNickname(@NotNull UUID uuid, @Nullable String nickname) {
        Map<UUID, String> nicknames = getNicknames();
        nicknames.remove(uuid);
        if (nickname != null && !nickname.equalsIgnoreCase("reset") && !nickname.isBlank()) {
            nicknames.put(uuid, nickname);
        }
        List<Nickname> nicksToSave = new ArrayList<>();
        nicknames.forEach((u, s) -> nicksToSave.add(new Nickname(u, s)));
        instance.getCharacters().get().set(SAVE_ROUTE, nicksToSave);
        instance.getCharacters().save();

        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline()) {
            applyDisplayName(online);
        }
    }

    public void applyDisplayName(@NotNull Player player) {
        if (!instance.getMainConfig().get().getBoolean("character.apply-display-name", true)) {
            return;
        }
        String nick = getNickname(player.getUniqueId());
        if (nick == null || nick.isBlank()) {
            player.displayName(Component.text(player.getName()));
            return;
        }
        player.displayName(new BukkitMsgBuilder(nick).get());
    }
}