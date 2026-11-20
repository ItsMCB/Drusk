package me.itsmcb.drusk.features.character;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.service.CharacterService;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.drusk.features.nickname.NicknameCmd;
import me.itsmcb.drusk.features.skin.SelectSCmd;
import me.itsmcb.drusk.features.skin.copy.HandScmd;
import me.itsmcb.drusk.features.skin.copy.OnlineSCmd;
import me.itsmcb.drusk.features.skin.copy.TargetSCmd;
import me.itsmcb.drusk.features.skin.copy.UsernameSCmd;
import me.itsmcb.vexelcore.bukkit.api.cache.CacheManagerV2;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import me.itsmcb.vexelcore.common.api.HeadTexture;
import me.itsmcb.vexelcore.common.api.utils.StringUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Paper Dialog UI flows for the /char system.
 */
public class CharacterDialogs {

    private static final DateTimeFormatter CREATED_AT_FORMATTER = DateTimeFormatter
            .ofPattern("MM/dd/yyyy h:mm a", Locale.US)
            .withZone(ZoneId.systemDefault());

    private final DruskContext context;

    public CharacterDialogs(@NotNull DruskContext context) {
        this.context = context;
    }

    public void openMainDialog(@NotNull Player player) {
        CharacterService characterService = context.getCharacterService();
        String currentNickname = context.getNicknameService().getNickname(player.getUniqueId());
        String currentSkinLabel = characterService.identifySkinLabel(player);
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);
        String currentTexture = textureAndSig[0] != null ? textureAndSig[0] : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        boolean canOpenSkinEditor = characterService.canUseSkinEditor(player);

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character Editor")
                .addMessage("&7Nickname: &3" + (currentNickname == null ? "None set" : currentNickname + "&r")
                        + "\n&7Current Skin: &3" + currentSkinLabel + "&r")
                .setColumns(2);

        // Nickname
        dialog.addButton(
                ChatUtils.makeLabel(Material.NAME_TAG, "&3Nickname"),
                "&7Change your display nickname\n\n&3ℹ &7Currently: &3"
                        + (currentNickname == null ? "None set" : currentNickname + "&r")
                        + "\n\n&3➤ &7Click to change",
                p -> NicknameCmd.openNicknameDialog(context, p, null, this::openMainDialog)
        );

        // Skin Editor (gated to drusk.skin / drusk.admin)
        if (canOpenSkinEditor) {
            dialog.addButton(
                    ChatUtils.makeHeadLabel(currentTexture, "&3Skin"),
                    "&7Change how your skin is displayed on this server\n\n&3ℹ &7Currently: &3" + currentSkinLabel
                            + "&r\n\n&3➤ &7Click to customize",
                    this::openSkinEditorDialog
            );
        }

        // Save Current Character
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.GREEN_PLUS, "&aSave Current Character"),
                "&7Save your current skin and nickname as a reusable character preset",
                p -> openSaveCharacterDialog(p, null)
        );

        // Your Characters
        int personalCount = characterService.getCharactersByCreator(player.getUniqueId()).size();
        dialog.addButton(
                ChatUtils.makeLabel(Material.PLAYER_HEAD, "&3Your Characters &7(" + personalCount + ")"),
                "&7Characters you've saved\n\n&3➤ &7Click to browse or search",
                this::openYourCharactersMenu
        );

        // Community Characters
        int communityCount = characterService.getCommunityCharacters().size();
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.CLASSIC_GLOBE, "&3Community Characters &7(" + communityCount + ")"),
                "&7Characters published by the community\n\n&3➤ &7Click to browse or search",
                this::openCommunityMenu
        );

        // Reset
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.RED_X, "&cReset"),
                "&7Remove customization of skin and display name\n\n&3➤ &7Click to reset",
                p -> {
                    characterService.resetCharacter(p);
                    openMainDialog(p);
                }
        );

        dialog.open(player);
    }

    public void openSkinEditorDialog(@NotNull Player player) {
        CharacterService characterService = context.getCharacterService();
        if (!characterService.canUseSkinEditor(player)) {
            TextUtils.send(player, "<red>You don't have permission to customize your skin.</red>");
            return;
        }
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);
        String currentTexture = textureAndSig[0] != null ? textureAndSig[0] : CacheManagerV2.DEFAULT_STEVE_TEXTURE;

        Component packsBtn = ChatUtils.makeHeadLabel(currentTexture, "&3Browse Skin Packs");

        VexelButtonDialog dialog = new VexelButtonDialog("&8Skin Editor")
                .addMessage("&7Currently wearing: &3" + characterService.identifySkinLabel(player) + "&r")
                .setColumns(2)
                .setParent(this::openMainDialog)
                .addButton(
                        packsBtn,
                        "&7Pick from built-in skin packs and character skins",
                        p -> SelectSCmd.openPackMenu(context, p, this::openSkinEditorDialog)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.NAME_TAG, "&3Copy by Username"),
                        "&7Enter a valid username to wear their skin",
                        p -> openCopyUsernameDialog(p, null)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.PLAYER_HEAD, "&3Copy Online Player"),
                        "&7Pick an online player whose skin to wear",
                        p -> OnlineSCmd.openOnlineMenu(context, p, this::openSkinEditorDialog)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.SPYGLASS, "&3Copy Crosshair Target"),
                        "&7Copy the skin of the player or NPC you're looking at",
                        p -> {
                            TargetSCmd.copyFromTarget(context, p);
                            openSkinEditorDialog(p);
                        }
                )
                .addButton(
                        ChatUtils.makeLabel(Material.PLAYER_HEAD, "&3Copy Held Head"),
                        "&7Copy the skin of the player head in your main hand",
                        p -> {
                            HandScmd.copyFromHand(context, p);
                            openSkinEditorDialog(p);
                        }
                )
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.RED_X, "&cReset Skin"),
                        "&7Restore your default Mojang skin",
                        p -> {
                            characterService.clearActiveSkin(p.getUniqueId());
                            PlayerUtils.setRealSkin(p, p, context.getDrusk());
                            TextUtils.send(p, "<green>Reset your skin.</green>");
                            openSkinEditorDialog(p);
                        }
                );

        dialog.open(player);
    }

    private void openCopyUsernameDialog(@NotNull Player player, @Nullable String errorMessage) {
        VexelInputDialog dialog = new VexelInputDialog("&8Copy Skin by Username")
                .addMessage("&7Please enter a valid Minecraft username (or UUID) to copy.")
                .setParent(this::openSkinEditorDialog);

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("username", TextUtils.mm("<dark_aqua>Username</dark_aqua>"))
                .maxLength(36)
                .width(200)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String raw = dialogCtx.getInputText("username");
            String input = raw == null ? "" : raw.trim();
            if (!CacheManagerV2.isValidUsernameFormat(input) && !StringUtils.isUUID(input)) {
                openCopyUsernameDialog(player, "&cInvalid username format! Must be 3-16 characters (or a valid UUID).");
                return;
            }
            UsernameSCmd.applySkinByUsername(context, player, input);
        });

        dialog.open(player);
    }

    private void openSaveCharacterDialog(@NotNull Player player, @Nullable String errorMessage) {
        String currentNick = context.getNicknameService().getNickname(player.getUniqueId());
        VexelInputDialog dialog = new VexelInputDialog("&8Save Current Character")
                .addMessage("&7Saves your current skin and name as a character preset.")
                .setParent(this::openMainDialog);

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("name", TextUtils.mm("<dark_aqua>Character Name</dark_aqua>"))
                .initial(currentNick != null ? currentNick : "")
                .maxLength(48)
                .width(220)
                .build());

        dialog.addInput(DialogInput.text("description", TextUtils.mm("<dark_aqua>Description (optional)</dark_aqua>"))
                .initial("")
                .maxLength(100)
                .width(220)
                .build());

        dialog.addInput(DialogInput.bool("publish", TextUtils.mm("<dark_aqua>Publish to Community?</dark_aqua>"))
                .initial(false)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String rawName = dialogCtx.getInputText("name");
            String rawDesc = dialogCtx.getInputText("description");
            boolean publish = dialogCtx.getInputBool("publish");

            context.getCharacterService().saveCurrentAsCharacter(
                    player,
                    rawName != null ? rawName : "",
                    rawDesc,
                    publish,
                    saved -> openYourCharacters(player),
                    err -> openSaveCharacterDialog(player, "&c" + err)
            );
        });

        dialog.open(player);
    }

    public void openYourCharacters(@NotNull Player player) {
        openYourCharactersBrowser(player, null, VisibilityFilter.ALL, TimeFilter.ANY, SortOrder.LATEST);
    }

    private void openYourCharactersMenu(@NotNull Player player) {
        List<Character> mine = context.getCharacterService().getCharactersByCreator(player.getUniqueId());
        if (mine.isEmpty()) {
            openYourCharacters(player);
            return;
        }
        new VexelButtonDialog("&8Your Characters")
                .addMessage("&7You currently have &3" + mine.size() + " &7saved character(s).")
                .setColumns(2)
                .setParent(this::openMainDialog)
                .addButton(
                        ChatUtils.makeLabel(Material.PLAYER_HEAD, "&3Browse All (" + mine.size() + ")"),
                        "&7Browse all your saved characters",
                        this::openYourCharacters
                )
                .addButton(
                        ChatUtils.makeLabel(Material.COMPASS, "&3Search / Filter"),
                        "&7Filter by keyword, visibility, date, or sort order",
                        this::openYourCharactersSearchDialog
                )
                .open(player);
    }

    private void openYourCharactersSearchDialog(@NotNull Player player) {
        new VexelInputDialog("&8Search Your Characters")
                .addMessage("&7Filter your saved characters. Leave search empty to browse all matches.")
                .setParent(this::openYourCharactersMenu)
                .addInput(DialogInput.text("query", TextUtils.mm("<dark_aqua>Search Query (optional)</dark_aqua>"))
                        .initial("")
                        .maxLength(36)
                        .width(220)
                        .build())
                .addInput(VisibilityFilter.buildInput())
                .addInput(TimeFilter.buildInput())
                .addInput(SortOrder.buildInput())
                .onConfirm(dialogCtx -> {
                    String query = dialogCtx.getInputText("query");
                    VisibilityFilter visibility = VisibilityFilter.fromId(dialogCtx.getInputText("visibility"));
                    TimeFilter timeFilter = TimeFilter.fromId(dialogCtx.getInputText("time"));
                    SortOrder sortOrder = SortOrder.fromId(dialogCtx.getInputText("sort"));
                    openYourCharactersBrowser(
                            player,
                            query != null && !query.isBlank() ? query.trim() : null,
                            visibility,
                            timeFilter,
                            sortOrder
                    );
                })
                .open(player);
    }

    private void openYourCharactersBrowser(@NotNull Player player,
                                           @Nullable String query,
                                           @NotNull VisibilityFilter visibility,
                                           @NotNull TimeFilter timeFilter,
                                           @NotNull SortOrder sortOrder) {
        List<Character> allMine = context.getCharacterService().getCharactersByCreator(player.getUniqueId());
        long now = System.currentTimeMillis();
        String lowerQuery = query != null ? query.toLowerCase(Locale.ROOT) : null;

        List<Character> filtered = allMine.stream()
                .filter(c -> lowerQuery == null || matchesQuery(c, lowerQuery, SearchScope.NAME_AND_DESC))
                .filter(c -> matchesVisibility(c, visibility))
                .filter(c -> matchesTimeFilter(c, timeFilter, now))
                .sorted(comparatorFor(sortOrder))
                .toList();

        String title = query != null ? "&8Your Characters » \"" + query + "\"" : "&8Your Characters";
        String emptyMsg = allMine.isEmpty()
                ? "&7You haven't saved any characters yet. Use &fSave Current Character &7in /char!"
                : "&7No saved characters matched your filter criteria.";

        new VexelPaginatedDialog<>(context.getDrusk(), title, filtered)
                .setEmptyMessage(emptyMsg)
                .setParent(allMine.isEmpty() ? this::openMainDialog : this::openYourCharactersMenu)
                .setColumns(2)
                .setItemsPerPage(50)
                .setRenderer(character -> {
                    String texture = character.hasValidSkin()
                            ? character.getSkinValue()
                            : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
                    Component label = ChatUtils.makeHeadLabel(texture, "&3" + character.getName());
                    String descLine = character.getDescription() != null ? "&7" + character.getDescription() + "&r\n" : "";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            label,
                            descLine + "&7Visibility: &3" + character.getCharacterType()
                                    + "\n&7Created: &3" + formatCreatedAt(character.getCreatedAt())
                                    + "\n\n&3➤ &7Click to manage or equip",
                            p -> openManageCharacterDialog(p, character,
                                    pp -> openYourCharactersBrowser(pp, query, visibility, timeFilter, sortOrder))
                    );
                })
                .open(player);
    }

    private void openManageCharacterDialog(@NotNull Player player,
                                           @NotNull Character character,
                                           @NotNull Consumer<Player> backAction) {
        CharacterService characterService = context.getCharacterService();
        String texture = character.hasValidSkin()
                ? character.getSkinValue()
                : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        boolean isPrivate = !character.isCommunity();

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character » " + character.getName() + "&r")
                .addMessage("&7Visibility: &3" + character.getCharacterType()
                        + "\n&7Created: &3" + formatCreatedAt(character.getCreatedAt())
                        + (character.getDescription() != null ? "\n&7Description: &f" + character.getDescription() + "&r" : ""))
                .setColumns(2)
                .setParent(backAction);

        Component equipLabel = ChatUtils.makeHeadLabel(texture, "&aEquip Character");
        dialog.addButton(equipLabel, "&7Apply this character's nickname and skin", p -> {
            if (characterService.equipCharacter(p, character)) {
                openMainDialog(p);
            }
        });

        if (characterService.canUseCharacterSkins(player) && character.hasValidSkin()) {
            dialog.addButton(
                    ChatUtils.makeLabel(Material.ARMOR_STAND, "&3Equip Skin Only"),
                    "&7Apply only this character's skin without changing your nickname",
                    p -> {
                        if (characterService.equipCharacterSkinOnly(p, character)) {
                            openMainDialog(p);
                        }
                    }
            );
        }

        dialog.addButton(
                ChatUtils.makeLabel(Material.NAME_TAG, "&3Edit Name & Description"),
                "&7Rename this character or change its description",
                p -> openEditCharacterDialog(p, character, backAction, null)
        );

        if (characterService.canUseCharacterSkins(player)) {
            dialog.addButton(
                    ChatUtils.makeLabel(HeadTexture.TOOL_RACK, "&3Update Skin to Current"),
                    "&7Replace this character's saved skin with the skin you are currently wearing",
                    p -> characterService.updateCharacterSkinToCurrent(
                            p,
                            character,
                            () -> openManageCharacterDialog(p, character, backAction),
                            err -> {
                                TextUtils.send(p, "<red><msg></red>", Placeholder.unparsed("msg", err));
                                openManageCharacterDialog(p, character, backAction);
                            }
                    )
            );
        }

        dialog.addButton(
                ChatUtils.makeLabel(
                        isPrivate ? HeadTexture.BLACKSTONE_BRICKS_LOCKED : HeadTexture.BLACKSTONE_BRICKS_UNLOCKED,
                        isPrivate ? "&3Currently Private" : "&3Currently Community"
                ),
                isPrivate ? "&7Click to publish to Community Characters" : "&7Click to make Private",
                p -> {
                    character.setCharacterType(isPrivate ? CharacterType.COMMUNITY : CharacterType.PRIVATE);
                    characterService.updateCharacter(character);
                    openManageCharacterDialog(p, character, backAction);
                }
        );

        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.RED_X, "&cDelete"),
                "&7Permanently delete this saved character",
                p -> openConfirmDeleteDialog(p, character, backAction)
        );

        dialog.open(player);
    }

    private void openEditCharacterDialog(@NotNull Player player,
                                         @NotNull Character character,
                                         @NotNull Consumer<Player> backAction,
                                         @Nullable String errorMessage) {
        VexelInputDialog dialog = new VexelInputDialog("&8Edit Character")
                .addMessage("&7Update character name and description.")
                .setParent(p -> openManageCharacterDialog(p, character, backAction));

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("name", TextUtils.mm("<dark_aqua>Character Name</dark_aqua>"))
                .initial(character.getName())
                .maxLength(48)
                .width(220)
                .build());

        dialog.addInput(DialogInput.text("description", TextUtils.mm("<dark_aqua>Description (optional)</dark_aqua>"))
                .initial(character.getDescription() != null ? character.getDescription() : "")
                .maxLength(100)
                .width(220)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String rawName = dialogCtx.getInputText("name");
            String sanitizedName = NicknameService.sanitizeForPermissions(player, rawName != null ? rawName : "");
            if (!NicknameService.isValidNickname(sanitizedName)) {
                openEditCharacterDialog(player, character, backAction, "&cCharacter name must be 1-25 visible characters!");
                return;
            }
            if (!player.hasPermission("drusk.admin") && NicknameService.isImpersonating(player, sanitizedName)) {
                openEditCharacterDialog(player, character, backAction, "&cYou cannot name a character after another player's username!");
                return;
            }
            String plainName = Character.computePlainName(sanitizedName);
            if (context.getCharacterService().hasDuplicateName(character.getCreator(), plainName, character.getId())) {
                openEditCharacterDialog(player, character, backAction, "&cYou already have a saved character named \"" + plainName + "\"!");
                return;
            }

            String rawDesc = dialogCtx.getInputText("description");
            character.setName(sanitizedName);
            character.setDescription(rawDesc);
            context.getCharacterService().updateCharacter(character);
            TextUtils.send(player, "<green>Updated character <dark_aqua><name></dark_aqua>!</green>",
                    Placeholder.unparsed("name", sanitizedName));
            openManageCharacterDialog(player, character, backAction);
        });

        dialog.open(player);
    }

    private void openConfirmDeleteDialog(@NotNull Player player,
                                         @NotNull Character character,
                                         @NotNull Consumer<Player> backAction) {
        new VexelButtonDialog("&cDelete Character?")
                .addMessage("&7Are you sure you want to permanently delete &3" + character.getName() + "&r&7?")
                .setColumns(2)
                .setParent(p -> openManageCharacterDialog(p, character, backAction))
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.RED_X, "&cConfirm Delete"),
                        "&7Permanently delete this character",
                        p -> {
                            context.getCharacterService().deleteCharacter(character.getId());
                            TextUtils.send(p, "<gray>Deleted character <dark_aqua><name></dark_aqua>.</gray>",
                                    Placeholder.unparsed("name", character.getName()));
                            backAction.accept(p);
                        }
                )
                .open(player);
    }

    private void openCommunityMenu(@NotNull Player player) {
        List<Character> community = context.getCharacterService().getCommunityCharacters();
        if (community.isEmpty()) {
            openCommunityBrowser(player, null, SearchScope.NAME_AND_DESC, TimeFilter.ANY, SortOrder.LATEST);
            return;
        }
        new VexelButtonDialog("&8Community Characters")
                .addMessage("&7There are currently &3" + community.size() + " &7community character(s).")
                .setColumns(2)
                .setParent(this::openMainDialog)
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.CLASSIC_GLOBE, "&3Browse All (" + community.size() + ")"),
                        "&7Browse all community-published characters",
                        p -> openCommunityBrowser(p, null, SearchScope.NAME_AND_DESC, TimeFilter.ANY, SortOrder.LATEST)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.COMPASS, "&3Search / Filter"),
                        "&7Filter by keyword, creator, date, or sort order",
                        this::openCommunitySearchDialog
                )
                .open(player);
    }

    private void openCommunitySearchDialog(@NotNull Player player) {
        new VexelInputDialog("&8Search Community Characters")
                .addMessage("&7Filter community characters. Leave search empty to browse all matches.")
                .setParent(this::openCommunityMenu)
                .addInput(DialogInput.text("query", TextUtils.mm("<dark_aqua>Search Query (optional)</dark_aqua>"))
                        .initial("")
                        .maxLength(36)
                        .width(220)
                        .build())
                .addInput(SearchScope.buildInput())
                .addInput(TimeFilter.buildInput())
                .addInput(SortOrder.buildInput())
                .onConfirm(dialogCtx -> {
                    String query = dialogCtx.getInputText("query");
                    SearchScope scope = SearchScope.fromId(dialogCtx.getInputText("scope"));
                    TimeFilter timeFilter = TimeFilter.fromId(dialogCtx.getInputText("time"));
                    SortOrder sortOrder = SortOrder.fromId(dialogCtx.getInputText("sort"));
                    openCommunityBrowser(
                            player,
                            query != null && !query.isBlank() ? query.trim() : null,
                            scope,
                            timeFilter,
                            sortOrder
                    );
                })
                .open(player);
    }

    private void openCommunityBrowser(@NotNull Player player,
                                      @Nullable String query,
                                      @NotNull SearchScope scope,
                                      @NotNull TimeFilter timeFilter,
                                      @NotNull SortOrder sortOrder) {
        CharacterService characterService = context.getCharacterService();
        List<Character> allCommunity = characterService.getCommunityCharacters();
        long now = System.currentTimeMillis();
        String lowerQuery = query != null ? query.toLowerCase(Locale.ROOT) : null;

        List<Character> filtered = allCommunity.stream()
                .filter(c -> lowerQuery == null || matchesQuery(c, lowerQuery, scope))
                .filter(c -> matchesTimeFilter(c, timeFilter, now))
                .sorted(comparatorFor(sortOrder))
                .toList();

        String title = query != null ? "&8Community » \"" + query + "\"" : "&8Community Characters";
        String emptyMsg;
        if (allCommunity.isEmpty()) {
            emptyMsg = "&7No community characters have been published yet.";
        } else if (query != null) {
            emptyMsg = "&7No community characters matched &f" + query + "&7.";
        } else {
            emptyMsg = "&7No community characters matched your filter criteria.";
        }

        new VexelPaginatedDialog<>(context.getDrusk(), title, filtered)
                .setEmptyMessage(emptyMsg)
                .setParent(allCommunity.isEmpty() ? this::openMainDialog : this::openCommunityMenu)
                .setColumns(2)
                .setItemsPerPage(50)
                .setRenderer(character -> {
                    String texture = character.hasValidSkin()
                            ? character.getSkinValue()
                            : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
                    String creatorName = characterService.resolveCreatorName(character);
                    Component label = ChatUtils.makeHeadLabel(texture, "&3" + character.getName());
                    String tooltip = (character.getDescription() != null ? "&7" + character.getDescription() + "&r\n" : "")
                            + "&7Creator: &3" + creatorName
                            + "\n&7Created: &3" + formatCreatedAt(character.getCreatedAt())
                            + "\n\n&3➤ &7Click to inspect";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            label,
                            tooltip,
                            p -> openCommunityDetailDialog(p, character, query, scope, timeFilter, sortOrder)
                    );
                })
                .open(player);
    }

    private void openCommunityDetailDialog(@NotNull Player player,
                                           @NotNull Character character,
                                           @Nullable String query,
                                           @NotNull SearchScope scope,
                                           @NotNull TimeFilter timeFilter,
                                           @NotNull SortOrder sortOrder) {
        CharacterService characterService = context.getCharacterService();
        String texture = character.hasValidSkin()
                ? character.getSkinValue()
                : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        String creatorName = characterService.resolveCreatorName(character);
        Consumer<Player> backToBrowser = p -> openCommunityBrowser(p, query, scope, timeFilter, sortOrder);

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character » " + character.getName() + "&r")
                .addMessage("&7Creator: &3" + creatorName
                        + "\n&7Created: &3" + formatCreatedAt(character.getCreatedAt())
                        + (character.getDescription() != null ? "\n&7Description: &f" + character.getDescription() + "&r" : ""))
                .setColumns(2)
                .setParent(backToBrowser);

        Component equipLabel = ChatUtils.makeHeadLabel(texture, "&aEquip Character");
        dialog.addButton(equipLabel, "&7Apply this character's nickname and skin", p -> {
            if (characterService.equipCharacter(p, character)) {
                openMainDialog(p);
            }
        });

        if (characterService.canUseCharacterSkins(player) && character.hasValidSkin()) {
            dialog.addButton(
                    ChatUtils.makeLabel(Material.ARMOR_STAND, "&3Equip Skin Only"),
                    "&7Apply only this character's skin without changing your nickname",
                    p -> {
                        if (characterService.equipCharacterSkinOnly(p, character)) {
                            openMainDialog(p);
                        }
                    }
            );
        }

        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.GREEN_ARROW_DOWN, "&3Save Copy to Yours"),
                "&7Save a personal copy to Your Characters",
                p -> {
                    characterService.saveCopyOfCharacter(p, character);
                    openCommunityDetailDialog(p, character, query, scope, timeFilter, sortOrder);
                }
        );

        if (player.getUniqueId().equals(character.getCreator()) || player.hasPermission("drusk.admin")) {
            dialog.addButton(
                    ChatUtils.makeLabel(HeadTexture.BLACKSTONE_BRICKS_UNLOCKED, "&eUnpublish"),
                    "&7Move this character back to Private",
                    p -> {
                        character.setCharacterType(CharacterType.PRIVATE);
                        characterService.updateCharacter(character);
                        TextUtils.send(p, "<yellow>Moved <dark_aqua><name></dark_aqua> to Private.</yellow>",
                                Placeholder.unparsed("name", character.getName()));
                        backToBrowser.accept(p);
                    }
            );
            dialog.addButton(
                    ChatUtils.makeLabel(HeadTexture.RED_X, "&cDelete"),
                    "&7Permanently delete this character",
                    p -> openConfirmDeleteDialog(p, character, backToBrowser)
            );
        }

        dialog.open(player);
    }

    private static @NotNull String formatCreatedAt(long createdAt) {
        if (createdAt <= 0) {
            return "Unknown";
        }
        return CREATED_AT_FORMATTER.format(Instant.ofEpochMilli(createdAt));
    }

    private boolean matchesQuery(@NotNull Character character,
                                 @NotNull String lowerQuery,
                                 @NotNull SearchScope scope) {
        boolean matchesName = character.getPlainName().toLowerCase(Locale.ROOT).contains(lowerQuery);
        boolean matchesDesc = character.getDescription() != null
                && ChatUtils.stripFormattingCodes(character.getDescription()).toLowerCase(Locale.ROOT).contains(lowerQuery);

        if (scope == SearchScope.NAME_AND_DESC) {
            return matchesName || matchesDesc;
        }
        String creatorName = context.getCharacterService().resolveCreatorName(character);
        boolean matchesCreator = creatorName.toLowerCase(Locale.ROOT).contains(lowerQuery);
        if (scope == SearchScope.CREATOR) {
            return matchesCreator;
        }
        return matchesName || matchesDesc || matchesCreator;
    }

    private static boolean matchesVisibility(@NotNull Character character, @NotNull VisibilityFilter visibility) {
        return switch (visibility) {
            case ALL -> true;
            case PRIVATE -> !character.isCommunity();
            case COMMUNITY -> character.isCommunity();
        };
    }

    private static boolean matchesTimeFilter(@NotNull Character character,
                                             @NotNull TimeFilter timeFilter,
                                             long nowMillis) {
        if (timeFilter == TimeFilter.ANY) {
            return true;
        }
        long cutoff = switch (timeFilter) {
            case ANY -> Long.MIN_VALUE;
            case LAST_24_HOURS -> nowMillis - TimeUnit.HOURS.toMillis(24);
            case LAST_7_DAYS -> nowMillis - TimeUnit.DAYS.toMillis(7);
            case LAST_30_DAYS -> nowMillis - TimeUnit.DAYS.toMillis(30);
        };
        return character.getCreatedAt() > 0 && character.getCreatedAt() >= cutoff;
    }

    private static @NotNull Comparator<Character> comparatorFor(@NotNull SortOrder sortOrder) {
        Comparator<Character> byName = Comparator.comparing(
                Character::getPlainName,
                String.CASE_INSENSITIVE_ORDER
        );
        return switch (sortOrder) {
            case LATEST -> Comparator.comparingLong(Character::getCreatedAt).reversed().thenComparing(byName);
            case OLDEST -> Comparator.comparingLong(Character::getCreatedAt).thenComparing(byName);
            case NAME_ASC -> byName.thenComparing(Comparator.comparingLong(Character::getCreatedAt).reversed());
            case NAME_DESC -> byName.reversed().thenComparing(Comparator.comparingLong(Character::getCreatedAt).reversed());
        };
    }

    private enum SortOrder {
        LATEST("latest", "Latest First"),
        OLDEST("oldest", "Oldest First"),
        NAME_ASC("name_asc", "Name (A-Z)"),
        NAME_DESC("name_desc", "Name (Z-A)");

        private final String id;
        private final String label;

        SortOrder(String id, String label) {
            this.id = id;
            this.label = label;
        }

        static @NotNull SortOrder fromId(@Nullable String id) {
            if (id != null) {
                for (SortOrder value : values()) {
                    if (value.id.equalsIgnoreCase(id)) {
                        return value;
                    }
                }
            }
            return LATEST;
        }

        static @NotNull DialogInput buildInput() {
            return DialogInput.singleOption(
                            "sort",
                            TextUtils.mm("<dark_aqua>Sort By</dark_aqua>"),
                            List.of(
                                    SingleOptionDialogInput.OptionEntry.create(LATEST.id, TextUtils.mm("<aqua>" + LATEST.label + "</aqua>"), true),
                                    SingleOptionDialogInput.OptionEntry.create(OLDEST.id, TextUtils.mm("<aqua>" + OLDEST.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(NAME_ASC.id, TextUtils.mm("<aqua>" + NAME_ASC.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(NAME_DESC.id, TextUtils.mm("<aqua>" + NAME_DESC.label + "</aqua>"), false)
                            ))
                    .width(220)
                    .build();
        }
    }

    private enum TimeFilter {
        ANY("any", "Any Time"),
        LAST_24_HOURS("24h", "Last 24 Hours"),
        LAST_7_DAYS("7d", "Last 7 Days"),
        LAST_30_DAYS("30d", "Last 30 Days");

        private final String id;
        private final String label;

        TimeFilter(String id, String label) {
            this.id = id;
            this.label = label;
        }

        static @NotNull TimeFilter fromId(@Nullable String id) {
            if (id != null) {
                for (TimeFilter value : values()) {
                    if (value.id.equalsIgnoreCase(id)) {
                        return value;
                    }
                }
            }
            return ANY;
        }

        static @NotNull DialogInput buildInput() {
            return DialogInput.singleOption(
                            "time",
                            TextUtils.mm("<dark_aqua>Created Within</dark_aqua>"),
                            List.of(
                                    SingleOptionDialogInput.OptionEntry.create(ANY.id, TextUtils.mm("<aqua>" + ANY.label + "</aqua>"), true),
                                    SingleOptionDialogInput.OptionEntry.create(LAST_24_HOURS.id, TextUtils.mm("<aqua>" + LAST_24_HOURS.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(LAST_7_DAYS.id, TextUtils.mm("<aqua>" + LAST_7_DAYS.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(LAST_30_DAYS.id, TextUtils.mm("<aqua>" + LAST_30_DAYS.label + "</aqua>"), false)
                            ))
                    .width(220)
                    .build();
        }
    }

    private enum SearchScope {
        NAME_AND_DESC("name_desc", "Name & Description"),
        ALL("all", "Name, Description & Creator"),
        CREATOR("creator", "Creator Only");

        private final String id;
        private final String label;

        SearchScope(String id, String label) {
            this.id = id;
            this.label = label;
        }

        static @NotNull SearchScope fromId(@Nullable String id) {
            if (id != null) {
                for (SearchScope value : values()) {
                    if (value.id.equalsIgnoreCase(id)) {
                        return value;
                    }
                }
            }
            return NAME_AND_DESC;
        }

        static @NotNull DialogInput buildInput() {
            return DialogInput.singleOption(
                            "scope",
                            TextUtils.mm("<dark_aqua>Search In</dark_aqua>"),
                            List.of(
                                    SingleOptionDialogInput.OptionEntry.create(NAME_AND_DESC.id, TextUtils.mm("<aqua>" + NAME_AND_DESC.label + "</aqua>"), true),
                                    SingleOptionDialogInput.OptionEntry.create(ALL.id, TextUtils.mm("<aqua>" + ALL.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(CREATOR.id, TextUtils.mm("<aqua>" + CREATOR.label + "</aqua>"), false)
                            ))
                    .width(220)
                    .build();
        }
    }

    private enum VisibilityFilter {
        ALL("all", "All Visibility"),
        PRIVATE("private", "Private Only"),
        COMMUNITY("community", "Community Only");

        private final String id;
        private final String label;

        VisibilityFilter(String id, String label) {
            this.id = id;
            this.label = label;
        }

        static @NotNull VisibilityFilter fromId(@Nullable String id) {
            if (id != null) {
                for (VisibilityFilter value : values()) {
                    if (value.id.equalsIgnoreCase(id)) {
                        return value;
                    }
                }
            }
            return ALL;
        }

        static @NotNull DialogInput buildInput() {
            return DialogInput.singleOption(
                            "visibility",
                            TextUtils.mm("<dark_aqua>Visibility</dark_aqua>"),
                            List.of(
                                    SingleOptionDialogInput.OptionEntry.create(ALL.id, TextUtils.mm("<aqua>" + ALL.label + "</aqua>"), true),
                                    SingleOptionDialogInput.OptionEntry.create(PRIVATE.id, TextUtils.mm("<aqua>" + PRIVATE.label + "</aqua>"), false),
                                    SingleOptionDialogInput.OptionEntry.create(COMMUNITY.id, TextUtils.mm("<aqua>" + COMMUNITY.label + "</aqua>"), false)
                            ))
                    .width(220)
                    .build();
        }
    }
}