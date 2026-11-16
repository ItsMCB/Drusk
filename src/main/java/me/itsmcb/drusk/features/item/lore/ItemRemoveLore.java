package me.itsmcb.drusk.features.item.lore;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ItemRemoveLore extends DruskPlayerSubCommand {

    private final VexelArg<Integer> LINE_ARG;

    public ItemRemoveLore(@NotNull DruskContext context) {
        super(context, "remove", "Remove item lore by line", "drusk.item.edit");
        this.LINE_ARG = VexelArg.builder("line", IntegerArgumentType.integer(1), Integer.class, "Positive line number (1+)")
                .suggestsContextual(ctx -> {
                    if (ctx.getSource().getExecutor() instanceof Player player) {
                        ItemMeta meta = player.getInventory().getItemInMainHand().getItemMeta();
                        if (meta != null && meta.lore() != null) {
                            List<String> lines = new ArrayList<>();
                            for (int i = 0; i < meta.lore().size(); i++) {
                                lines.add(String.valueOf(i + 1));
                            }
                            return lines;
                        }
                    }
                    return List.of();
                })
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(LINE_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            TextUtils.send(player, "<gray>Please put an item in your hand.</gray>");
            return;
        }
        int line = requireArg(ctx, LINE_ARG) - 1; // User input 1, so line=0
        ItemMeta meta = item.getItemMeta();
        ArrayList<Component> components = meta.hasLore() && meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        if (components.size() <= line) {
            TextUtils.send(player,
                    "<red>Line doesn't exist. Current size is: <size></red>",
                    Placeholder.unparsed("size", String.valueOf(components.size()))
            );
            return;
        }
        components.remove(line);
        meta.lore(components);
        item.setItemMeta(meta);
        TextUtils.send(player,
                "<gray>Removed lore line from <light_purple><item></light_purple>.</gray>",
                Placeholder.unparsed("item", item.getType().name())
        );
    }
}