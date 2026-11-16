package me.itsmcb.drusk.features.item;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemRename extends DruskPlayerSubCommand {

    private final VexelArg<String> NAME_ARG;

    public ItemRename(@NotNull DruskContext context) {
        super(context, "rename", "Set item name", "drusk.item.edit");
        this.NAME_ARG = VexelArg.greedyString("name", "New item display name (supports & color codes)");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NAME_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            TextUtils.send(player, "<gray>Please put an item in your hand.</gray>");
            return;
        }
        String newName = requireArg(ctx, NAME_ARG);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text().decoration(TextDecoration.ITALIC, false).append(new BukkitMsgBuilder(newName).get()).build());
        item.setItemMeta(meta);
        TextUtils.send(player,
                "<gray>Set name of <light_purple><item></light_purple> to <light_purple><name></light_purple>.</gray>",
                Placeholder.unparsed("item", item.getType().name()),
                Placeholder.unparsed("name", newName)
        );
    }
}