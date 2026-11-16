package me.itsmcb.drusk.features.character;

import me.itsmcb.drusk.Drusk;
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
        instance.getContext().getNicknameService().applyDisplayName(player);

        if (!instance.getMainConfig().get().getBoolean("character.persist-skin-on-relog", true)) {
            return;
        }
        instance.getContext().getCharacterService().getActiveSkin(player.getUniqueId()).ifPresent(skin ->
                Bukkit.getScheduler().runTaskLater(instance, () -> {
                    if (player.isOnline() && skin.getValue() != null && skin.getSignature() != null) {
                        PlayerUtils.setSkin(player, skin.getValue(), skin.getSignature());
                    }
                }, 2L));
    }
}