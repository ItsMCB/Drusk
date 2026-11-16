package me.itsmcb.drusk.features.item;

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
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemInfoScmd extends DruskPlayerSubCommand {

    public ItemInfoScmd(@NotNull DruskContext context) {
        super(context, "info", "Inspect the item in your main hand", "drusk.item.edit");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            TextUtils.send(player, "<gray>Please put an item in your hand.</gray>");
            return;
        }
        TextUtils.send(player, "<dark_gray>--=== <light_purple><bold>Item Information</bold></light_purple> ===--</dark_gray>");
        TextUtils.send(player, "<gray>Type: <light_purple><type></light_purple></gray>",
                Placeholder.unparsed("type", item.getType().key().asString()));
        ItemMeta itemMeta = item.getItemMeta();
        if (itemMeta == null) {
            return;
        }
        if (itemMeta.hasDisplayName() && itemMeta.displayName() != null) {
            player.sendMessage(TextUtils.mm("<gray>Display Name: <light_purple>").append(itemMeta.displayName()));
        }
        if (itemMeta.hasLore() && itemMeta.lore() != null) {
            TextUtils.send(player, "<gray>Lore:</gray>");
            itemMeta.lore().forEach(component -> player.sendMessage(Component.text("  ").append(component)));
        }
        if (itemMeta.hasCustomModelDataComponent()) {
            CustomModelDataComponent cmdComp = itemMeta.getCustomModelDataComponent();
            TextUtils.send(player, "<gray>Custom Model Data: <light_purple>floats=<floats> flags=<flags> strings=<strings></light_purple></gray>",
                    Placeholder.unparsed("floats", cmdComp.getFloats().toString()),
                    Placeholder.unparsed("flags", cmdComp.getFlags().toString()),
                    Placeholder.unparsed("strings", cmdComp.getStrings().toString()));
        }
        if (!itemMeta.getPersistentDataContainer().getKeys().isEmpty()) {
            TextUtils.send(player, "<gray>Persistent Data Container Keys:</gray>");
            itemMeta.getPersistentDataContainer().getKeys().forEach(key ->
                    TextUtils.send(player, "<dark_gray>- <gray>Key: <light_purple><key></light_purple></gray>",
                            Placeholder.unparsed("key", key.asString())));
        }
        if (!itemMeta.getItemFlags().isEmpty()) {
            TextUtils.send(player, "<gray>Item Flags:</gray>");
            itemMeta.getItemFlags().forEach(flag ->
                    TextUtils.send(player, "<dark_gray>- <light_purple><flag></light_purple>",
                            Placeholder.unparsed("flag", flag.name())));
        }
        if (itemMeta.getAttributeModifiers() != null && !itemMeta.getAttributeModifiers().isEmpty()) {
            TextUtils.send(player, "<gray>Attribute Modifiers:</gray>");
            itemMeta.getAttributeModifiers().asMap().forEach((attr, modifiers) -> {
                TextUtils.send(player, "<gray>Namespace: <light_purple><ns></light_purple> | Key: <light_purple><key></light_purple></gray>",
                        Placeholder.unparsed("ns", attr.key().namespace()),
                        Placeholder.unparsed("key", attr.key().value()));
                modifiers.forEach(mod ->
                        TextUtils.send(player, "<dark_gray>  - <gray>Key: <light_purple><mod></light_purple> | Amount: <light_purple><amt></light_purple> | Op: <light_purple><op></light_purple></gray>",
                                Placeholder.unparsed("mod", mod.getKey().asString()),
                                Placeholder.unparsed("amt", String.valueOf(mod.getAmount())),
                                Placeholder.unparsed("op", mod.getOperation().name())));
            });
        }
    }
}