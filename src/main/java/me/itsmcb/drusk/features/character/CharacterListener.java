package me.itsmcb.drusk.features.character;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.drusk.core.service.CharacterService;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class CharacterListener implements Listener {

    private final Drusk instance;

    public CharacterListener(Drusk instance) {
        this.instance = instance;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        CharacterService characterService = instance.getContext().getCharacterService();

        // Keep cached creator usernames up to date if the player changed their Mojang name
        characterService.syncCreatorName(player.getUniqueId(), player.getName());
        instance.getContext().getNicknameService().applyDisplayName(player);

        if (!instance.getMainConfig().get().getBoolean("character.persist-skin-on-relog", true)) {
            return;
        }
        if (!characterService.canUseCharacterSkins(player)) {
            return;
        }

        characterService.getPlayerProfile(player.getUniqueId())
                .filter(CharacterService.PlayerProfile::hasActiveSkin)
                .ifPresent(profile -> Bukkit.getScheduler().runTaskLater(instance, () -> {
                    if (player.isOnline() && profile.activeSkinValue() != null && profile.activeSkinSignature() != null) {
                        PlayerUtils.setSkin(player, profile.activeSkinValue(), profile.activeSkinSignature());
                    }
                }, 2L));
    }
}