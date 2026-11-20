package me.itsmcb.drusk.features.specialevents;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;

public class SpecialEventsListener implements Listener {

    private final Drusk instance;

    public SpecialEventsListener(Drusk instance) {
        this.instance = instance;
    }

    @EventHandler
    public void Join(PlayerJoinEvent event) {
        Player ep = event.getPlayer();
        boolean isFirstJoin = !ep.hasPlayedBefore();

        // Keep cached firework creator usernames up to date if the player changed their Mojang name
        instance.getContext().getFireworkService().syncCreatorName(ep.getUniqueId(), ep.getName());

        // Spawn teleport runs whenever spawn.enabled is true, independent of join messages/titles
        if (instance.getMainConfig().get().getBoolean("spawn.enabled", false)) {
            boolean shouldTeleport = isFirstJoin
                    ? instance.getMainConfig().get().getBoolean("events.join.spawn-teleport.on-first-join", true)
                    : instance.getMainConfig().get().getBoolean("events.join.spawn-teleport.on-join", true);
            if (shouldTeleport) {
                // Delay slightly so Voyage's async login profile restore does not overwrite the spawn teleport
                Bukkit.getScheduler().runTaskLater(instance, () -> {
                    if (ep.isOnline()) {
                        instance.getContext().getSpawnService().teleportToSpawn(ep, isFirstJoin, true, false, null);
                    }
                }, 5L);
            }
        }

        if (!instance.getMainConfig().get().getBoolean("events.join.enabled")) {
            return;
        }
        BukkitMsgBuilder msg;
        String text = instance.getMainConfig().get().getString("events.join.message");
        if (isFirstJoin) {
            text = instance.getMainConfig().get().getString("events.join.first-join-message");
            msg = new BukkitMsgBuilder(ChatUtils.applyPlaceholders(ep, text))
                    .hover("&7Click to send first join welcome message")
                    .clickEvent(ClickEvent.Action.RUN_COMMAND, "/say Welcome, " + ep.getName());
        } else {
            msg = new BukkitMsgBuilder(ChatUtils.applyPlaceholders(ep, text))
                    .hover("&7Click to send welcome back message")
                    .clickEvent(ClickEvent.Action.RUN_COMMAND, "/say wb " + ep.getName());
        }
        event.joinMessage(null);
        if (text != null && !text.isBlank()) {
            msg.sendAllExcept(ep);
            msg.hover("&7Click to say \"hi\"").clickEvent(ClickEvent.Action.RUN_COMMAND, "/say hi").sendOnly(ep);
        }

        // Title and sound
        String rawTitle = instance.getMainConfig().get().getString("events.join.title.title-message");
        String rawSubtitle = instance.getMainConfig().get().getString("events.join.title.subtitle-message");
        if ((rawTitle != null && !rawTitle.isBlank()) || (rawSubtitle != null && !rawSubtitle.isBlank())) {
            TextComponent titleMessage = new BukkitMsgBuilder(rawTitle == null ? "" : rawTitle).get();
            TextComponent subtitleMessage = new BukkitMsgBuilder(rawSubtitle == null ? "" : rawSubtitle).get();
            Duration fadeIn = Duration.ofSeconds(instance.getMainConfig().get().getInt("events.join.title.fade-in"));
            Duration stay = Duration.ofSeconds(instance.getMainConfig().get().getInt("events.join.title.stay"));
            Duration fadeOut = Duration.ofSeconds(instance.getMainConfig().get().getInt("events.join.title.fade-out"));
            Title title = Title.title(titleMessage, subtitleMessage, Title.Times.times(fadeIn, stay, fadeOut));
            ep.showTitle(title);
        }

        // Play sound
        // TODO make configurable
        Sound sound = Sound.sound(Key.key("block.note_block.bit"), Sound.Source.MASTER, 1f, 1f);
        ep.playSound(sound);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (ep.isOnline()) {
                    Sound endSound = Sound.sound(Key.key("block.note_block.bit"), Sound.Source.MASTER, 1f, 0.1f);
                    ep.playSound(endSound);
                }
            }
        }.runTaskLater(instance, 20L);
    }

    @EventHandler
    public void Leave(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        TextComponent message = getMessage("leave", "message", player);
        if (message != null) {
            event.quitMessage(message);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void Death(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        if (instance.getMainConfig().get().getBoolean("events.death.enabled")) {
            String message = instance.getMainConfig().get().getString("events.death.message");
            if (message == null || message.isBlank()) {
                return;
            }
            event.deathMessage(new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, message)).get());
        }
    }

    private TextComponent getMessage(String type, String msg, Player player) {
        // Check if component is enabled
        if (instance.getMainConfig().get().getBoolean("events." + type + ".enabled")) {
            // Return message
            String message = instance.getMainConfig().get().getString("events." + type + "." + msg);
            if (message == null || message.isBlank()) {
                return null;
            }
            return new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, message)).get();
        }
        // Return null if there is no new message to get
        return null;
    }
}