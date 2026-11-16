package me.itsmcb.drusk.features.teleport;

import me.itsmcb.drusk.Drusk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

public class BackListener implements Listener {

    private final Drusk instance;

    public BackListener(Drusk instance) {
        this.instance = instance;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void teleportEvent(PlayerTeleportEvent e) {
        instance.getContext().getBackService().recordLocation(e.getPlayer().getUniqueId(), e.getFrom());
    }
}