package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.drusk.core.service.SkinCatalogService;
import me.itsmcb.drusk.core.service.SkinCatalogService.PluginCollection;
import me.itsmcb.drusk.core.service.SkinCatalogService.PluginSkin;
import me.itsmcb.drusk.features.character.Character;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import me.itsmcb.vexelcore.common.api.HeadTexture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class SelectSCmd extends DruskPlayerSubCommand {

    public SelectSCmd(@NotNull DruskContext context) {
        super(context, "select", "Select a skin from the catalog", "drusk.skin");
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
        SkinCatalogService catalog = context.getSkinCatalogService();
        List<PluginCollection> roots = catalog.getRootCollections();

        List<Character> yourChars = context.getCharacterService().getCharactersByCreator(player.getUniqueId()).stream()
                .filter(Character::hasValidSkin)
                .toList();
        List<Character> communityChars = context.getCharacterService().getCommunityCharacters().stream()
                .filter(Character::hasValidSkin)
                .toList();

        int totalSkins = catalog.getCatalog().safeSkins().size();
        VexelButtonDialog selectMenu = new VexelButtonDialog("&8Skin Packs")
                .addMessage(totalSkins > 0
                        ? "&7Browse &3" + totalSkins + " &7catalog skins or search by name/creator."
                        : "&cSkin catalog is still syncing. Try again in a moment or run /drusk reload.")
                .setColumns(2);

        if (parentAction != null) {
            selectMenu.setParent(parentAction);
        }

        Consumer<Player> returnToRoot = p -> openPackMenu(context, p, parentAction);

        // Search all catalog skins
        if (totalSkins > 0) {
            selectMenu.addButton(
                    ChatUtils.makeLabel(Material.COMPASS, "&3Search Skins"),
                    "&7Search all catalog skins by name, creator, edition, or tag",
                    p -> openSearchDialog(context, p, returnToRoot)
            );
        }

        // Dynamic root collections from API
        for (PluginCollection root : roots) {
            String coverTex = catalog.resolveCoverTexture(root);
            Component label = coverTex != null
                    ? ChatUtils.makeHeadLabel(coverTex, "&a" + root.name())
                    : ChatUtils.makeLabel(Material.PLAYER_HEAD, "&a" + root.name());

            selectMenu.addButton(
                    label,
                    buildCollectionTooltip(catalog, root),
                    p -> openCollection(context, p, root, returnToRoot)
            );
        }

        // Character Skins (unified with /char)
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
                        returnToRoot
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
                        returnToRoot
                )
        );

        selectMenu.open(player);
    }

    private static void openCollection(@NotNull DruskContext context,
                                       @NotNull Player player,
                                       @NotNull PluginCollection collection,
                                       @NotNull Consumer<Player> parentAction) {
        SkinCatalogService catalog = context.getSkinCatalogService();
        List<PluginCollection> children = catalog.getChildCollections(collection);
        List<PluginSkin> skins = catalog.getSkinsInCollection(collection);
        String header = buildCollectionHeader(catalog, collection);

        // Leaf collection -> open paginated skin list directly with pack metadata header
        if (children.isEmpty()) {
            openSkinList(context, player, "&8" + collection.name(), header, skins, parentAction);
            return;
        }

        // Category / parent collection -> show full metadata header + child packs
        VexelButtonDialog menu = new VexelButtonDialog("&8" + collection.name())
                .addMessage(header)
                .setColumns(2)
                .setParent(parentAction);

        Consumer<Player> returnHere = p -> openCollection(context, p, collection, parentAction);

        if (!skins.isEmpty()) {
            menu.addButton(
                    ChatUtils.makeLabel(Material.BOOK, "&3All Skins &7(" + skins.size() + ")"),
                    "&7Browse all skins directly in " + collection.name(),
                    p -> openSkinList(context, p, "&8" + collection.name(), header, skins, returnHere)
            );
        }

        for (PluginCollection child : children) {
            String coverTex = catalog.resolveCoverTexture(child);
            Component label = coverTex != null
                    ? ChatUtils.makeHeadLabel(coverTex, "&a" + child.name())
                    : ChatUtils.makeLabel(Material.PLAYER_HEAD, "&a" + child.name());

            menu.addButton(
                    label,
                    buildCollectionTooltip(catalog, child),
                    p -> openCollection(context, p, child, returnHere)
            );
        }

        menu.open(player);
    }

    private static void openSearchDialog(@NotNull DruskContext context,
                                         @NotNull Player player,
                                         @NotNull Consumer<Player> parentAction) {
        new VexelInputDialog("&8Search Skin Catalog")
                .addMessage("&7Search by skin name, creator, character, edition, or tag.")
                .setParent(parentAction)
                .addInput(DialogInput.text("query", TextUtils.mm("<dark_aqua>Search Query</dark_aqua>"))
                        .initial("")
                        .maxLength(40)
                        .width(220)
                        .build())
                .onConfirm(dialogCtx -> {
                    String raw = dialogCtx.getInputText("query");
                    String query = raw != null ? raw.trim() : "";
                    if (query.isEmpty()) {
                        parentAction.accept(player);
                        return;
                    }
                    List<PluginSkin> results = context.getSkinCatalogService().searchSkins(query);
                    String header = "&7Found &3" + results.size() + " &7skin(s) matching &f\"" + query + "\"&7.";
                    openSkinList(
                            context,
                            player,
                            "&8Search » \"" + query + "\"",
                            header,
                            results,
                            p -> openSearchDialog(context, p, parentAction)
                    );
                })
                .open(player);
    }

    private static void openSkinList(@NotNull DruskContext context,
                                     @NotNull Player player,
                                     @NotNull String title,
                                     @Nullable String headerMessage,
                                     @NotNull List<PluginSkin> skins,
                                     @NotNull Consumer<Player> parentAction) {
        VexelPaginatedDialog<PluginSkin> dialog = new VexelPaginatedDialog<>(context.getDrusk(), title, skins)
                .setEmptyMessage("&7No skins found.")
                .setParent(parentAction)
                .setColumns(2)
                .setItemsPerPage(50)
                .setRenderer(skin -> {
                    boolean hasVariants = !skin.safeVariants().isEmpty();
                    String suffix = hasVariants ? " &7(+" + skin.safeVariants().size() + ")" : "";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            ChatUtils.makeHeadLabel(skin.value(), "&a" + skin.name() + suffix),
                            buildSkinTooltip(skin, hasVariants),
                            p -> {
                                if (hasVariants) {
                                    openVariantPicker(context, p, skin,
                                            pp -> openSkinList(context, pp, title, headerMessage, skins, parentAction));
                                } else {
                                    applyCatalogSkin(context, p, skin);
                                }
                            }
                    );
                });

        if (headerMessage != null && !headerMessage.isBlank()) {
            dialog.addMessage(headerMessage);
        }

        dialog.open(player);
    }

    private static void openVariantPicker(@NotNull DruskContext context,
                                          @NotNull Player player,
                                          @NotNull PluginSkin baseSkin,
                                          @NotNull Consumer<Player> parentAction) {
        SkinCatalogService catalog = context.getSkinCatalogService();
        List<PluginSkin> family = new ArrayList<>();
        family.add(baseSkin);
        for (String vid : baseSkin.safeVariants()) {
            catalog.getSkin(vid).filter(PluginSkin::isActive).filter(PluginSkin::hasValidSignature).ifPresent(family::add);
        }

        VexelButtonDialog dialog = new VexelButtonDialog("&8Variants » " + baseSkin.name())
                .addMessage("&7Select which variant of &3" + baseSkin.name() + " &7to wear.")
                .setColumns(2)
                .setParent(parentAction);

        for (PluginSkin variant : family) {
            String variantTitle = variant.variantLabel() != null
                    ? variant.variantLabel()
                    : (Objects.equals(variant.id(), baseSkin.id()) ? "Default" : variant.name());

            dialog.addButton(
                    ChatUtils.makeHeadLabel(variant.value(), "&a" + variantTitle),
                    buildSkinTooltip(variant, false),
                    p -> applyCatalogSkin(context, p, variant)
            );
        }

        dialog.open(player);
    }

    private static void applyCatalogSkin(@NotNull DruskContext context,
                                         @NotNull Player player,
                                         @NotNull PluginSkin skin) {
        if (!skin.hasValidSignature()) {
            TextUtils.send(player, "<red>This skin does not have a valid Mojang signature.</red>");
            return;
        }
        PlayerUtils.setSkin(player, skin.value(), skin.signature());
        context.getCharacterService().saveActiveSkin(player.getUniqueId(), skin.value(), skin.signature());

        Component msg = TextUtils.mm(
                "<gray>Now wearing skin <light_purple><name></light_purple></gray>",
                Placeholder.unparsed("name", skin.name())
        );

        if (skin.creditSummary() != null && !skin.creditSummary().isBlank()) {
            msg = msg.append(TextUtils.mm(" <dark_gray>(" + skin.creditSummary() + ")</dark_gray>"));
        }

        if (skin.originUrl() != null && !skin.originUrl().isBlank()) {
            Component sourceLink = TextUtils.mm(" <dark_aqua>[Source ↗]</dark_aqua>")
                    .hoverEvent(HoverEvent.showText(TextUtils.mm("<gray>Open original skin page</gray>")))
                    .clickEvent(ClickEvent.openUrl(skin.originUrl()));
            msg = msg.append(sourceLink);
        }

        player.sendMessage(msg);
    }

    private static @NotNull String buildCollectionHeader(@NotNull SkinCatalogService catalog,
                                                         @NotNull PluginCollection col) {
        StringBuilder sb = new StringBuilder();
        if (col.description() != null && !col.description().isBlank()) {
            sb.append("&7").append(col.description()).append("\n");
        }

        List<String> metaParts = new ArrayList<>();
        if (col.creditSummary() != null && !col.creditSummary().isBlank()) {
            metaParts.add("&3" + col.creditSummary());
        }
        if (col.edition() != null && !col.edition().isBlank()) {
            metaParts.add("&7Edition: &f" + formatEdition(col.edition()));
        }
        if (col.releaseDate() != null && !col.releaseDate().isBlank()) {
            metaParts.add("&7Released: &f" + col.releaseDate());
        }

        int childCount = col.safeChildren().size();
        int skinCount = catalog.getSkinsInCollection(col).size();
        if (childCount > 0) {
            metaParts.add("&3" + childCount + " &7" + (childCount == 1 ? "pack" : "packs"));
        }
        if (skinCount > 0) {
            metaParts.add("&3" + skinCount + " &7" + (skinCount == 1 ? "skin" : "skins"));
        }

        if (!metaParts.isEmpty()) {
            sb.append(String.join(" &8| ", metaParts));
        }

        if (sb.isEmpty()) {
            return "&7Browse skins in &3" + col.name() + "&7.";
        }
        return sb.toString();
    }

    private static @NotNull String buildCollectionTooltip(@NotNull SkinCatalogService catalog,
                                                          @NotNull PluginCollection col) {
        StringBuilder sb = new StringBuilder();
        if (col.description() != null && !col.description().isBlank()) {
            sb.append("&7").append(col.description()).append("\n");
        }
        if (col.creditSummary() != null && !col.creditSummary().isBlank()) {
            sb.append("&3").append(col.creditSummary()).append("\n");
        }
        if (col.edition() != null && !col.edition().isBlank()) {
            sb.append("&7Edition: &f").append(formatEdition(col.edition())).append("\n");
        }
        if (col.releaseDate() != null && !col.releaseDate().isBlank()) {
            sb.append("&7Released: &f").append(col.releaseDate()).append("\n");
        }
        int childCount = col.safeChildren().size();
        int skinCount = catalog.getSkinsInCollection(col).size();
        if (childCount > 0) {
            sb.append("&7Packs: &3").append(childCount);
            if (skinCount > 0) sb.append(" &8| &7Skins: &3").append(skinCount);
            sb.append("\n");
        } else {
            sb.append("&7Skins: &3").append(skinCount).append("\n");
        }
        sb.append("\n&3➤ &7Click to browse");
        return sb.toString();
    }

    private static @NotNull String buildSkinTooltip(@NotNull PluginSkin skin, boolean hasVariants) {
        StringBuilder sb = new StringBuilder();
        if (skin.creditSummary() != null && !skin.creditSummary().isBlank()) {
            sb.append("&3").append(skin.creditSummary()).append("\n");
        }
        if (skin.model() != null && !skin.model().isBlank()) {
            sb.append("&7Model: &f").append(skin.model()).append("\n");
        }
        if (skin.edition() != null && !skin.edition().isBlank()) {
            sb.append("&7Edition: &f").append(formatEdition(skin.edition())).append("\n");
        }
        if (!sb.isEmpty()) {
            sb.append("\n");
        }
        sb.append(hasVariants ? "&3➤ &7Click to choose variant" : "&3➤ &7Click to apply skin");
        return sb.toString();
    }

    private static @NotNull String formatEdition(@NotNull String raw) {
        String[] words = raw.replace('_', ' ').split(" ");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (words[i].isEmpty()) continue;
            if (i > 0) out.append(' ');
            out.append(java.lang.Character.toUpperCase(words[i].charAt(0)));
        }
        return out.toString();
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
}