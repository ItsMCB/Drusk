package me.itsmcb.drusk.core.service;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class NicknameService {

    private final Drusk instance;
    private final CharacterService characterService;

    public NicknameService(@NotNull Drusk instance, @NotNull CharacterService characterService) {
        this.instance = instance;
        this.characterService = characterService;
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

    public @Nullable String getNickname(@NotNull UUID uuid) {
        return characterService.getPlayerProfile(uuid)
                .map(CharacterService.PlayerProfile::nickname)
                .orElse(null);
    }

    public void setNickname(@NotNull UUID uuid, @Nullable String nickname) {
        setNickname(uuid, nickname, null);
    }

    public void setNickname(@NotNull UUID uuid, @Nullable String nickname, @Nullable UUID activeCharacterId) {
        String cleanNick = (nickname != null && !nickname.isBlank()) ? nickname : null;
        characterService.setProfileNickname(uuid, cleanNick, activeCharacterId);

        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline()) {
            applyDisplayName(online);
        }
    }

    public void clearNickname(@NotNull UUID uuid) {
        setNickname(uuid, null, null);
    }

    public void applyDisplayName(@NotNull Player player) {
        if (!instance.getMainConfig().get().getBoolean("character.apply-display-name", true)) {
            player.displayName(Component.text(player.getName()));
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