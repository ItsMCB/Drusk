package me.itsmcb.drusk.features.spawn;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.command.CustomCommand;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.common.api.command.CMDHelper;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpawnPreviewSCmd extends CustomCommand {

    private Drusk instance;

    public SpawnPreviewSCmd(@NotNull Drusk instance) {
        super("preview","Preview the spawn location","drusk.spawn.set");
        this.instance = instance;
    }

    @Override
    public void executeAsPlayer(Player player, String[] args) {
        Location location = player.getLocation();
        CMDHelper cmdHelper = new CMDHelper(args);
        // Check if firstjoin or regular
        if (cmdHelper.argEquals(0,"firstjoin")) {
            Location loc = (Location) instance.getMainConfig().get().get("spawn.first-join-location", location);
            player.teleport(loc);
        } else {
            // Regular
            player.getWorld().setSpawnLocation(location);
            Location loc = (Location) instance.getMainConfig().get().get("spawn.location", location);
            player.teleport(loc);
        }
    }

    @Override
    public List<String> getAdditionalCompletions(CommandSender sender) {
        return List.of("firstjoin","regular");
    }
}
