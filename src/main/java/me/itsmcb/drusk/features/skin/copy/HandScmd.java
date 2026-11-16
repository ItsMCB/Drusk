package me.itsmcb.drusk.features.skin.copy;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class HandScmd extends DruskPlayerSubCommand {

    public HandScmd(@NotNull DruskContext context) {
        super(context, "hand", "Copy skin of head in your main hand", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        copyFromHand(context, player);
    }

    public static boolean copyFromHand(@NotNull DruskContext context, @NotNull Player player) {
        ItemStack mainHandItem = player.getInventory().getItemInMainHand();
        if (mainHandItem.getType() != Material.PLAYER_HEAD) {
            TextUtils.send(player, "<red>There isn't a player head in your hand!</red>");
            return false;
        }
        SkullMeta skullMeta = (SkullMeta) mainHandItem.getItemMeta();
        if (skullMeta == null || skullMeta.getPlayerProfile() == null) {
            TextUtils.send(player, "<red>There isn't a player profile attached to this head!</red>");
            return false;
        }
        for (var profileProperty : skullMeta.getPlayerProfile().getProperties()) {
            if (!profileProperty.getName().equals("textures")) {
                continue;
            }
            if (profileProperty.getSignature() == null) {
                TextUtils.send(player, "<red>This head has a texture but not a signature. The latter is required in order for this head to be applied as a skin.</red>");
                return false;
            }
            PlayerUtils.setSkin(player, profileProperty.getValue(), profileProperty.getSignature());
            context.getCharacterService().saveActiveSkin(player.getUniqueId(), profileProperty.getValue(), profileProperty.getSignature());
            TextUtils.send(player, "<green>Copied skin of head!</green>");
            return true;
        }
        TextUtils.send(player, "<red>There isn't a texture attached to this head!</red>");
        return false;
    }
}