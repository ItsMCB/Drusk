package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import libs.dev.dejvokep.boostedyaml.block.implementation.Section;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.drusk.features.character.Character;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import me.itsmcb.vexelcore.common.api.HeadTexture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class SelectSCmd extends DruskPlayerSubCommand {

    public SelectSCmd(@NotNull DruskContext context) {
        super(context, "select", "Select a skin from a list", "drusk.skin");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of();
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        openPackMenu(context, player, null);
    }

    public static void openPackMenu(@NotNull DruskContext context,
                                    @NotNull Player player,
                                    @Nullable Consumer<Player> parentAction) {
        // Costume Data
        Section category = context.getCostumes().get().getSection("category");
        List<DruskCostume> demoCostumes = readCostumes(category, "demo");
        List<DruskCostume> materialCostumes = readCostumes(category, "materials");
        List<DruskCostume> skinPackDefault = readCostumes(category, "legacy_console_skin_pack_default");
        List<DruskCostume> skinPackOne = readCostumes(category, "legacy_console_skin_pack_one");
        List<DruskCostume> ourGiftToYou = readCostumes(category, "our_gift_to_you");
        List<DruskCostume> special = readCostumes(category, "special");
        List<DruskCostume> summerOfArcade = readCostumes(category, "legacy_console_summer_of_arcade");
        List<DruskCostume> skinPackTwo = readCostumes(category, "legacy_console_skin_pack_two");

        // Character Skins (unified with /char)
        List<Character> yourChars = context.getCharacterService().getCharactersByCreator(player.getUniqueId()).stream()
                .filter(Character::hasValidSkin)
                .toList();
        List<Character> communityChars = context.getCharacterService().getCommunityCharacters().stream()
                .filter(Character::hasValidSkin)
                .toList();

        // Main Menu Icons
        String amongUsCharacter = "ewogICJ0aW1lc3RhbXAiIDogMTY3OTgwNjU3NzgzNywKICAicHJvZmlsZUlkIiA6ICI3ODEwY2MzZWJmZjU0MmZjOTM4OTQ2YmZiODE3OWM2YSIsCiAgInByb2ZpbGVOYW1lIiA6ICJNdmFyYyIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS80NGIyNDY4NGQyZGFkZTBhMDYwMTdlNzI5M2M5ZTdlNjRhNTlhNmQ2YWU2M2ExMTA3MmMwNzhhMDUyYWFjM2Q2IiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0=";
        String ironOre = "ewogICJ0aW1lc3RhbXAiIDogMTY3OTIzMjYzMzU4MiwKICAicHJvZmlsZUlkIiA6ICJhYTk3N2E3ODk0NTE0ODdhOGZiOWVhYmI0NzcyYmNmMyIsCiAgInByb2ZpbGVOYW1lIiA6ICJiZXN0c3VuZyIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS82NzBjZGYwMzFjYzllMzc5MjcyMjhhMmU5NTMyNGEzNzViZThhZmU1ZTMwZTE5M2Y5NTIzMzI3MTk3YWI1Y2UwIgogICAgfQogIH0KfQ";
        String knightTemplar = "ewogICJ0aW1lc3RhbXAiIDogMTY3OTgyNDY2OTQ1OSwKICAicHJvZmlsZUlkIiA6ICI1ODkwNjAyNDYyMzE0ZGFjODM0NWQ3YjI4MmExZDI4ZiIsCiAgInByb2ZpbGVOYW1lIiA6ICJXeW5uY3JhZnRHYW1pbmciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYWIxMzExNGI2NjhiZDljMTU0Mjk0MTA4MWE3NGY3MjUwOWZlMmI4NjhhODY2MWU0YmJjYTY4OGViYzk3MmY4NCIKICAgIH0KICB9Cn0";
        String boxerSteve = "ewogICJ0aW1lc3RhbXAiIDogMTYyNjY0NDY4NDI3OCwKICAicHJvZmlsZUlkIiA6ICIyZjllYWI5OGNmZmE0ZWQ1YmU4ZTMwYTc2OTM2MmFkYiIsCiAgInByb2ZpbGVOYW1lIiA6ICJFeHBhbmREb25nNSIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9iMjI2Nzk3ZjNkNGU5MjAxMTllMWE4NzBmZTRhZjFmZTViYWIwMDUxMzQ2MzkwMDRjOTQ0Mjk3YjU4MGIwY2U2IgogICAgfQogIH0KfQ";
        String edmond = "ewogICJ0aW1lc3RhbXAiIDogMTYzNjM2MTU3NjAxMiwKICAicHJvZmlsZUlkIiA6ICJkODAwZDI4MDlmNTE0ZjkxODk4YTU4MWYzODE0Yzc5OSIsCiAgInByb2ZpbGVOYW1lIiA6ICJ0aGVCTFJ4eCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS80ZGZhZjc2YTdhODBhMzAyZTc3NWRlYmY5OWQ4YTM3ZGI4MjdiNTE3YzNkMWRlMGI5NDk3N2U0YzAxZDRjNGM0IgogICAgfQogIH0KfQ==";
        String gift = "ewogICJ0aW1lc3RhbXAiIDogMTY2NjcwMDQ4NDAwMCwKICAicHJvZmlsZUlkIiA6ICIwMzdlNzQwNGMyMjk0OTIxOTdkZjBlZWJmYWIyNTNjMiIsCiAgInByb2ZpbGVOYW1lIiA6ICJMX0FfWl9FX1JfIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzQwYzAwNzE2MjYxMzBlMmVkYjIyNGRkZWE1MjYwOWNjOTNjYWY0NzFlOTk1ODRhOGVjMjRmMTQ1MGQxYmE3MWYiCiAgICB9CiAgfQp9";
        String fidget = "ewogICJ0aW1lc3RhbXAiIDogMTU4OTUxNDExMzQ3OSwKICAicHJvZmlsZUlkIiA6ICI4MmM2MDZjNWM2NTI0Yjc5OGI5MWExMmQzYTYxNjk3NyIsCiAgInByb2ZpbGVOYW1lIiA6ICJOb3ROb3RvcmlvdXNOZW1vIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzE4Yjc5Njc2ZmMzYmI3Zjk3MjEwNTRkNTgwZGE4MzY5OTA0MzYwYWUzOTExYjIwMTRjYjgzZjg0ZmYwYTQwOCIKICAgIH0KICB9Cn0";
        String redKnight = "ewogICJ0aW1lc3RhbXAiIDogMTY4NzI3MTIyODkwMSwKICAicHJvZmlsZUlkIiA6ICJjYjYxY2U5ODc4ZWI0NDljODA5MzliNWYxNTkwMzE1MiIsCiAgInByb2ZpbGVOYW1lIiA6ICJWb2lkZWRUcmFzaDUxODUiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjQ5ZDZhNThlMmJkYWViOGQ2NjY3NmNlNzQ1NGQxNmMwYTdiYWFlYTViMjIzNmYxZDBiYjY2YWEyYWJkNzU3MCIKICAgIH0KICB9Cn0";

        VexelButtonDialog selectMenu = new VexelButtonDialog("&8Skin Packs")
                .addMessage("&7Select a skin pack to browse.")
                .setColumns(2);

        if (parentAction != null) {
            selectMenu.setParent(parentAction);
        }

        Consumer<Player> returnToPacks = p -> openPackMenu(context, p, parentAction);

        selectMenu.addButton(ChatUtils.makeHeadLabel(amongUsCharacter, "&aRandom"), "&7Browse random skins",
                p -> openSkinPack(context, p, "&8Random", demoCostumes, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(ironOre, "&aMaterials"), "&7Browse material skins",
                p -> openSkinPack(context, p, "&8Materials", materialCostumes, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(edmond, "&aSpecial"), "&7Browse special skins",
                p -> openSkinPack(context, p, "&8Special", special, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(boxerSteve, "&aDefault"), "&7Legacy Console\n&7Released July 13, 2012",
                p -> openSkinPack(context, p, "&8Default", skinPackDefault, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(fidget, "&aSummer of Arcade"), "&7Legacy Console",
                p -> openSkinPack(context, p, "&8Summer of Arcade", summerOfArcade, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(knightTemplar, "&aSkin Pack One"), "&7Legacy Console",
                p -> openSkinPack(context, p, "&8Skin Pack One", skinPackOne, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(redKnight, "&aSkin Pack Two"), "&7Legacy Console",
                p -> openSkinPack(context, p, "&8Skin Pack Two", skinPackTwo, returnToPacks));
        selectMenu.addButton(ChatUtils.makeHeadLabel(gift, "&aOur Gift to You"), "&7Bedrock Marketplace &8| &757Digital",
                p -> openSkinPack(context, p, "&8Our Gift to You", ourGiftToYou, returnToPacks));

        Component yourCharsIcon = !yourChars.isEmpty()
                ? ChatUtils.makeHeadLabel(yourChars.getFirst().getSkinValue(), "&aYour Characters &7(" + yourChars.size() + ")")
                : ChatUtils.makeLabel(Material.PLAYER_HEAD, "&aYour Characters &7(0)");
        selectMenu.addButton(
                yourCharsIcon,
                "&7Wear a skin from your saved characters\n&7(Keeps your current nickname)\n\n&3➤ &7Click to browse",
                p -> openCharacterSkinPack(
                        context,
                        p,
                        "&8Your Character Skins",
                        "&7You haven't saved any characters yet. Use &f/char &7to save your current skin!",
                        yourChars,
                        false,
                        returnToPacks
                )
        );

        selectMenu.addButton(
                ChatUtils.makeLabel(HeadTexture.CLASSIC_GLOBE, "&aCommunity Characters &7(" + communityChars.size() + ")"),
                "&7Wear a skin from community characters\n&7(Keeps your current nickname)\n\n&3➤ &7Click to browse",
                p -> openCharacterSkinPack(
                        context,
                        p,
                        "&8Community Character Skins",
                        "&7No community characters with skins have been published yet.",
                        communityChars,
                        true,
                        returnToPacks
                )
        );

        selectMenu.open(player);
    }

    private static void openCharacterSkinPack(@NotNull DruskContext context,
                                              @NotNull Player player,
                                              @NotNull String title,
                                              @NotNull String emptyMessage,
                                              @NotNull List<Character> characters,
                                              boolean includeCreator,
                                              @NotNull Consumer<Player> parentAction) {
        new VexelPaginatedDialog<>(context.getDrusk(), title, characters)
                .setEmptyMessage(emptyMessage)
                .setParent(parentAction)
                .setColumns(2)
                .setItemsPerPage(50)
                .setRenderer(character -> {
                    String texture = character.getSkinValue();
                    StringBuilder tooltip = new StringBuilder();
                    if (character.getDescription() != null && !character.getDescription().isBlank()) {
                        tooltip.append("&7").append(character.getDescription()).append("&r\n");
                    }
                    if (includeCreator) {
                        String creatorName = context.getCharacterService().resolveCreatorName(character);
                        tooltip.append("&7Creator: &3").append(creatorName).append("\n");
                    }
                    if (!tooltip.isEmpty()) {
                        tooltip.append("\n");
                    }
                    tooltip.append("&7Click to apply skin only (keeps nickname)");
                    return VexelPaginatedDialog.ButtonEntry.of(
                            ChatUtils.makeHeadLabel(texture, "&a" + character.getName()),
                            tooltip.toString(),
                            p -> context.getCharacterService().equipCharacterSkinOnly(p, character)
                    );
                })
                .open(player);
    }

    private static void openSkinPack(@NotNull DruskContext context,
                                     @NotNull Player player,
                                     @NotNull String title,
                                     @NotNull List<DruskCostume> costumes,
                                     @NotNull Consumer<Player> parentAction) {
        new VexelPaginatedDialog<>(context.getDrusk(), title, costumes)
                .setEmptyMessage("&7No skins found in this pack.")
                .setParent(parentAction)
                .setColumns(2)
                .setItemsPerPage(50)
                .setRenderer(costume -> {
                    String tooltip = (costume.hasDescription() ? costume.getDescription() + "\n\n" : "")
                            + "&7Click to apply skin";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            ChatUtils.makeHeadLabel(costume.getValue(), "&a" + costume.getName()),
                            tooltip,
                            p -> {
                                PlayerUtils.setSkin(p, costume.getValue(), costume.getSignature());
                                context.getCharacterService().saveActiveSkin(p.getUniqueId(), costume.getValue(), costume.getSignature());
                                TextUtils.send(p,
                                        "<gray>Now wearing skin <light_purple><name></light_purple></gray>",
                                        Placeholder.unparsed("name", costume.getName()));
                            }
                    );
                })
                .open(player);
    }

    private static List<DruskCostume> readCostumes(@Nullable Section category, @NotNull String route) {
        if (category == null) {
            return List.of();
        }
        List<?> raw = category.getList(route);
        List<DruskCostume> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        for (Object obj : raw) {
            if (obj instanceof DruskCostume costume) {
                result.add(costume);
            }
        }
        return result;
    }
}