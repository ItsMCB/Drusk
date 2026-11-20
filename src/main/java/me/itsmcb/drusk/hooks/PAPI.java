package me.itsmcb.drusk.hooks;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.itsmcb.drusk.Drusk;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PAPI extends PlaceholderExpansion {

    private final Drusk instance;

    public PAPI(Drusk instance) {
        this.instance = instance;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "drusk";
    }

    @Override
    public @NotNull String getAuthor() {
        return instance.getPluginMeta().getAuthors().toString();
    }

    @Override
    public @NotNull String getVersion() {
        return instance.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return null;
        }
        if (params.equalsIgnoreCase("nickname_or_playername")) {
            String nick = instance.getContext().getNicknameService().getNickname(player.getUniqueId());
            return nick == null ? player.getName() : "~" + nick + "&r";
        }
        if (params.equalsIgnoreCase("nickname_or_playername_context")) {
            String nick = instance.getContext().getNicknameService().getNickname(player.getUniqueId());
            return nick == null ? player.getName() : "~" + nick + "&r (" + player.getName() + ")";
        }
        return null;
    }
}