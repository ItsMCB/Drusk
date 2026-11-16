package me.itsmcb.drusk.features.teleport;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;

public class TeleportRequestManager {

    private final Drusk instance;
    private final ArrayList<TeleportRequest> teleportRequests = new ArrayList<>();

    public TeleportRequestManager(Drusk instance) {
        this.instance = instance;
    }

    public void add(@NotNull TeleportRequest request) {
        this.teleportRequests.add(request);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (teleportRequests.remove(request) && request.getFrom().isOnline()) {
                    TextUtils.send(request.getFrom(),
                            "<gray>Teleport request to <light_purple><target></light_purple> expired.</gray>",
                            Placeholder.unparsed("target", request.getTo().getName()));
                }
            }
        }.runTaskLater(instance, 20L * 60 * 5); // Request expires in 5 mins
    }

    public void remove(@NotNull Player from, @NotNull Player to) {
        Optional<TeleportRequest> optional = teleportRequests.stream()
                .filter(req -> Objects.equals(req.getFrom().getUniqueId(), from.getUniqueId())
                        && Objects.equals(req.getTo().getUniqueId(), to.getUniqueId()))
                .findFirst();
        if (optional.isEmpty()) {
            instance.getLogger().warning("Could not find teleport request to remove.");
            return;
        }
        teleportRequests.remove(optional.get());
    }

    public void accept(@NotNull Player to, @NotNull Player from) {
        Optional<TeleportRequest> optional = teleportRequests.stream()
                .filter(req -> Objects.equals(req.getFrom().getUniqueId(), from.getUniqueId())
                        && Objects.equals(req.getTo().getUniqueId(), to.getUniqueId()))
                .findFirst();
        if (optional.isPresent()) {
            TeleportRequest request = optional.get();
            teleportRequests.remove(request);
            request.getFrom().teleportAsync(to.getLocation());
            TextUtils.send(request.getFrom(),
                    "<green><to></green> <gray>accepted teleport request from</gray> <light_purple><from></light_purple>",
                    Placeholder.unparsed("to", request.getTo().getName()),
                    Placeholder.unparsed("from", request.getFrom().getName()));
            TextUtils.send(request.getTo(),
                    "<green><to></green> <gray>accepted teleport request from</gray> <light_purple><from></light_purple>",
                    Placeholder.unparsed("to", request.getTo().getName()),
                    Placeholder.unparsed("from", request.getFrom().getName()));
        } else {
            TextUtils.send(to,
                    "<red>There aren't any requests to accept from <from>.</red>",
                    Placeholder.unparsed("from", from.getName()));
        }
    }

    public ArrayList<TeleportRequest> getTeleportRequests() {
        return teleportRequests;
    }
}