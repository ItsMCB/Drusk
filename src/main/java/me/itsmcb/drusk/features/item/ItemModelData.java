package me.itsmcb.drusk.features.item;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemModelData extends DruskPlayerSubCommand {

    private final VexelArg<Integer> MODEL_DATA_ARG;

    public ItemModelData(@NotNull DruskContext context) {
        super(context, "modeldata", "Set item model data", "drusk.item.edit");
        this.MODEL_DATA_ARG = VexelArg.builder("value", IntegerArgumentType.integer(), Integer.class, "Integer model data value")
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(MODEL_DATA_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        int mdata = requireArg(ctx, MODEL_DATA_ARG);
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            TextUtils.send(player, "<gray>Please put an item in your hand.</gray>");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        CustomModelDataComponent cmdComp = meta.getCustomModelDataComponent();
        cmdComp.setFloats(List.of((float) mdata));
        meta.setCustomModelDataComponent(cmdComp);
        item.setItemMeta(meta);
        TextUtils.send(player,
                "<gray>Set custom model data of <light_purple><item></light_purple> to <light_purple><data></light_purple>.</gray>",
                Placeholder.unparsed("item", item.getType().name()),
                Placeholder.unparsed("data", String.valueOf(mdata))
        );
    }
}