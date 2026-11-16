package me.itsmcb.drusk.features.skin.copy;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TargetSCmd extends DruskPlayerSubCommand {

    public TargetSCmd(@NotNull DruskContext context) {
        super(context, "target", "Copy skin from player or NPC targeted in your crosshair", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        copyFromTarget(context, player);
    }

    public static boolean copyFromTarget(@NotNull DruskContext context, @NotNull Player player) {
        Entity targetEntity = player.getTargetEntity(7);
        if (targetEntity == null) {
            TextUtils.send(player, "<red>No target entity found.</red>");
            return false;
        }
        if (targetEntity instanceof Player target) {
            PlayerUtils.copy(target, player);
            String[] vs = PlayerUtils.getValueAndSignature(target);
            context.getCharacterService().saveActiveSkin(player.getUniqueId(), vs[0], vs[1]);
            TextUtils.send(player, "<green>Copied target skin!</green>");
            return true;
        }
        TextUtils.send(player, "<red>Your crosshair must be targeted on another player or NPC!</red>");
        return false;
    }
}