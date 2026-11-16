package me.itsmcb.drusk.features.character;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.drusk.features.nickname.NicknameCmd;
import me.itsmcb.drusk.features.skin.SelectSCmd;
import me.itsmcb.drusk.features.skin.copy.HandScmd;
import me.itsmcb.drusk.features.skin.copy.OnlineSCmd;
import me.itsmcb.drusk.features.skin.copy.TargetSCmd;
import me.itsmcb.drusk.features.skin.copy.UsernameSCmd;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.cache.CacheManagerV2;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelNoticeDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import me.itsmcb.vexelcore.common.api.HeadTexture;
import me.itsmcb.vexelcore.common.api.utils.StringUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class CharacterCmd extends DruskRootCommand {

    public CharacterCmd(@NotNull DruskContext context) {
        super(context, "char", "Create, use, and share characters", "drusk.character", true);
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(
                new CharSaveSCmd(context),
                new CharApplySCmd(context),
                new CharResetSCmd(context)
        );
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        openMainDialog(player);
    }

    public void openMainDialog(@NotNull Player player) {
        String currentNickname = context.getNicknameService().getNickname(player.getUniqueId());
        String currentSkinLabel = context.getCharacterService().identifySkinLabel(player);
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);
        String currentTexture = textureAndSig[0] != null ? textureAndSig[0] : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        boolean canChangeSkin = context.getCharacterService().canUseSkins(player);

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character Editor")
                .addMessage("&7Nickname: &3" + (currentNickname == null ? "None set" : currentNickname)
                        + "\n&7Current Skin: &3" + currentSkinLabel)
                .setColumns(2);

        // Nickname
        dialog.addButton(
                ChatUtils.makeLabel(Material.NAME_TAG, "&3Nickname"),
                "&7Change your display nickname\n\n&3ℹ &7Currently: &3" + (currentNickname == null ? "None set" : currentNickname) + "\n\n&3➤ &7Click to change",
                p -> NicknameCmd.openNicknameDialog(context, p, null, this::openMainDialog)
        );

        // Skin (permission-gated)
        if (canChangeSkin) {
            dialog.addButton(
                    ChatUtils.makeHeadLabel(currentTexture, "&3Skin"),
                    "&7Change how your skin is displayed on this server\n\n&3ℹ &7Currently: &3" + currentSkinLabel + "\n\n&3➤ &7Click to customize",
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
        int personalCount = context.getCharacterService().getCharactersByCreator(player.getUniqueId()).size();
        dialog.addButton(
                ChatUtils.makeLabel(Material.PLAYER_HEAD, "&3Your Characters &7(" + personalCount + ")"),
                "&7Characters you've saved\n\n&3➤ &7Click to manage",
                this::openYourCharacters
        );

        // Community Characters
        int communityCount = context.getCharacterService().getCommunityCharacters().size();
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
                    resetCharacter(context, p);
                    openMainDialog(p);
                }
        );

        dialog.open(player);
    }

    public void openSkinEditorDialog(@NotNull Player player) {
        if (!context.getCharacterService().canUseSkins(player)) {
            TextUtils.send(player, "<red>You don't have permission to customize your skin.</red>");
            return;
        }
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);
        String currentTexture = textureAndSig[0] != null ? textureAndSig[0] : CacheManagerV2.DEFAULT_STEVE_TEXTURE;

        Component packsBtn = ChatUtils.makeHeadLabel(currentTexture, "&3Browse Skin Packs");

        VexelButtonDialog dialog = new VexelButtonDialog("&8Skin Editor")
                .addMessage("&7Currently wearing: &3" + context.getCharacterService().identifySkinLabel(player))
                .setColumns(2)
                .setParent(this::openMainDialog)
                .addButton(
                        packsBtn,
                        "&7Pick from built-in skin packs and saved costumes",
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
                            context.getCharacterService().clearActiveSkin(p.getUniqueId());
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
            String sanitizedName = NicknameService.sanitizeForPermissions(player, rawName != null ? rawName : "");
            if (!NicknameService.isValidNickname(sanitizedName)) {
                openSaveCharacterDialog(player, "&cCharacter name must be 1-25 visible characters!");
                return;
            }
            String rawDesc = dialogCtx.getInputText("description");
            String desc = (rawDesc != null && !rawDesc.isBlank()) ? rawDesc.trim() : null;
            boolean publish = dialogCtx.getInputBool("publish");

            saveCurrentAsCharacter(context, player, sanitizedName, desc, publish, () -> openYourCharacters(player));
        });

        dialog.open(player);
    }

    public static void saveCurrentAsCharacter(@NotNull DruskContext context,
                                              @NotNull Player player,
                                              @NotNull String name,
                                              @Nullable String description,
                                              boolean publish,
                                              @Nullable Runnable onComplete) {
        String[] textureAndSig = PlayerUtils.getValueAndSignature(player);
        CharacterType type = publish ? CharacterType.COMMUNITY : CharacterType.PRIVATE;

        if (textureAndSig[0] != null && textureAndSig[1] != null) {
            CharacterSkin skin = new CharacterSkin(name, textureAndSig[0], textureAndSig[1], player.getUniqueId().toString());
            Character character = new Character(java.util.UUID.randomUUID(), name, description, skin, type, player.getUniqueId(), System.currentTimeMillis());
            context.getCharacterService().addCharacter(character);
            TextUtils.send(player,
                    "<green>Saved character <dark_aqua><name></dark_aqua> (<visibility>)!</green>",
                    Placeholder.unparsed("name", name),
                    Placeholder.unparsed("visibility", type.toString()));
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        // Fallback to CacheManagerV2 if profile properties aren't currently populated
        VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(player.getUniqueId())
                .thenAccept(cp -> Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    String tex = cp.getPlayerSkinData().getTexture();
                    String sig = cp.getPlayerSkinData().getSignature();
                    CharacterSkin skin = new CharacterSkin(name, tex, sig, player.getUniqueId().toString());
                    Character character = new Character(java.util.UUID.randomUUID(), name, description, skin, type, player.getUniqueId(), System.currentTimeMillis());
                    context.getCharacterService().addCharacter(character);
                    TextUtils.send(player,
                            "<green>Saved character <dark_aqua><name></dark_aqua> (<visibility>)!</green>",
                            Placeholder.unparsed("name", name),
                            Placeholder.unparsed("visibility", type.toString()));
                    if (onComplete != null) {
                        onComplete.run();
                    }
                }))
                .exceptionally(ex -> {
                    Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                        if (player.isOnline()) {
                            TextUtils.send(player, "<red>Could not capture skin textures for this character.</red>");
                        }
                    });
                    return null;
                });
    }

    public void openYourCharacters(@NotNull Player player) {
        List<Character> mine = context.getCharacterService().getCharactersByCreator(player.getUniqueId());
        new VexelPaginatedDialog<>(context.getDrusk(), "&8Your Characters", mine)
                .setEmptyMessage("&7You haven't saved any characters yet. Use &fSave Current Character &7in /char!")
                .setParent(this::openMainDialog)
                .setColumns(2)
                .setItemsPerPage(12)
                .setRenderer(character -> {
                    String texture = character.getCharacterSkin() != null && character.getCharacterSkin().getValue() != null
                            ? character.getCharacterSkin().getValue()
                            : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
                    Component label = ChatUtils.makeHeadLabel(texture, "&3" + character.getName());
                    String descLine = character.getDescription() != null ? "&7" + character.getDescription() + "\n" : "";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            label,
                            descLine + "&7Visibility: &3" + character.getCharacterType() + "\n\n&3➤ &7Click to manage or equip",
                            p -> openManageCharacterDialog(p, character, this::openYourCharacters)
                    );
                })
                .open(player);
    }

    private void openManageCharacterDialog(@NotNull Player player,
                                           @NotNull Character character,
                                           @NotNull Consumer<Player> backAction) {
        String texture = character.getCharacterSkin() != null && character.getCharacterSkin().getValue() != null
                ? character.getCharacterSkin().getValue()
                : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        boolean isPrivate = character.getCharacterType() != CharacterType.COMMUNITY;

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character » " + character.getName())
                .addMessage("&7Visibility: &3" + character.getCharacterType()
                        + (character.getDescription() != null ? "\n&7Description: &f" + character.getDescription() : ""))
                .setColumns(2)
                .setParent(backAction);

        Component equipLabel = ChatUtils.makeHeadLabel(texture, "&aEquip Character");
        dialog.addButton(equipLabel, "&7Apply this character's nickname and skin", p -> {
            equipCharacter(context, p, character);
            openMainDialog(p);
        });

        dialog.addButton(
                ChatUtils.makeLabel(Material.NAME_TAG, "&3Edit Name & Description"),
                "&7Rename this character or change its description",
                p -> openEditCharacterDialog(p, character, backAction, null)
        );

        if (context.getCharacterService().canUseSkins(player)) {
            dialog.addButton(
                    ChatUtils.makeLabel(HeadTexture.TOOL_RACK, "&3Update Skin to Current"),
                    "&7Replace this character's saved skin with the skin you are currently wearing",
                    p -> {
                        String[] vs = PlayerUtils.getValueAndSignature(p);
                        if (vs[0] == null || vs[1] == null) {
                            TextUtils.send(p, "<red>Could not capture your current skin texture.</red>");
                            return;
                        }
                        character.setCharacterSkin(new CharacterSkin(character.getName(), vs[0], vs[1], p.getUniqueId().toString()));
                        context.getCharacterService().updateCharacter(character);
                        TextUtils.send(p, "<green>Updated saved skin for <dark_aqua><name></dark_aqua>!</green>",
                                Placeholder.unparsed("name", character.getName()));
                        openManageCharacterDialog(p, character, backAction);
                    }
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
                    context.getCharacterService().updateCharacter(character);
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
                .initial(character.getName() != null ? character.getName() : "")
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
            String rawDesc = dialogCtx.getInputText("description");
            character.setName(sanitizedName);
            character.setDescription(rawDesc != null && !rawDesc.isBlank() ? rawDesc.trim() : null);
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
                .addMessage("&7Are you sure you want to permanently delete &3" + character.getName() + "&7?")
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
            new VexelNoticeDialog()
                    .setLabel("&8Community Characters")
                    .setMessage("&7No community characters have been published yet.")
                    .show(player);
            return;
        }
        new VexelButtonDialog("&8Community Characters")
                .addMessage("&7There are currently &3" + community.size() + " &7community character(s).")
                .setColumns(2)
                .setParent(this::openMainDialog)
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.CLASSIC_GLOBE, "&3Browse All (" + community.size() + ")"),
                        "&7Browse all community-published characters",
                        p -> openCommunityBrowser(p, null, false)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.COMPASS, "&3Search / Filter"),
                        "&7Search by character name, description, or creator",
                        this::openCommunitySearchDialog
                )
                .open(player);
    }

    private void openCommunitySearchDialog(@NotNull Player player) {
        new VexelInputDialog("&8Search Community Characters")
                .addMessage("&7Enter a keyword to search character names and descriptions.")
                .setParent(this::openCommunityMenu)
                .addInput(DialogInput.text("query", TextUtils.mm("<dark_aqua>Search Query</dark_aqua>"))
                        .initial("")
                        .maxLength(36)
                        .width(220)
                        .build())
                .addInput(DialogInput.bool("includeCreator", TextUtils.mm("<dark_aqua>Also match creator username?</dark_aqua>"))
                        .initial(false)
                        .build())
                .onConfirm(dialogCtx -> {
                    String query = dialogCtx.getInputText("query");
                    boolean includeCreator = dialogCtx.getInputBool("includeCreator");
                    openCommunityBrowser(player, query != null && !query.isBlank() ? query.trim() : null, includeCreator);
                })
                .open(player);
    }

    private void openCommunityBrowser(@NotNull Player player, @Nullable String query, boolean includeCreator) {
        List<Character> community = context.getCharacterService().getCommunityCharacters();
        if (query != null) {
            String lower = query.toLowerCase(Locale.ROOT);
            community = community.stream().filter(c -> {
                if (c.getName() != null && ChatUtils.stripFormattingCodes(c.getName()).toLowerCase(Locale.ROOT).contains(lower)) {
                    return true;
                }
                if (c.getDescription() != null && ChatUtils.stripFormattingCodes(c.getDescription()).toLowerCase(Locale.ROOT).contains(lower)) {
                    return true;
                }
                if (includeCreator) {
                    String creatorName = Bukkit.getOfflinePlayer(c.getCreator()).getName();
                    return creatorName != null && creatorName.toLowerCase(Locale.ROOT).contains(lower);
                }
                return false;
            }).toList();
        }

        String title = query != null ? "&8Community » \"" + query + "\"" : "&8Community Characters";
        String emptyMsg = query != null
                ? "&7No community characters matched &f" + query + "&7."
                : "&7No community characters have been published yet.";

        new VexelPaginatedDialog<>(context.getDrusk(), title, community)
                .setEmptyMessage(emptyMsg)
                .setParent(this::openCommunityMenu)
                .setColumns(2)
                .setItemsPerPage(12)
                .setRenderer(character -> {
                    String texture = character.getCharacterSkin() != null && character.getCharacterSkin().getValue() != null
                            ? character.getCharacterSkin().getValue()
                            : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
                    String creatorName = Bukkit.getOfflinePlayer(character.getCreator()).getName();
                    Component label = ChatUtils.makeHeadLabel(texture, "&3" + character.getName());
                    String tooltip = (character.getDescription() != null ? "&7" + character.getDescription() + "\n" : "")
                            + "&7Creator: &3" + (creatorName != null ? creatorName : "Unknown")
                            + "\n\n&3➤ &7Click to inspect";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            label,
                            tooltip,
                            p -> openCommunityDetailDialog(p, character, query, includeCreator)
                    );
                })
                .open(player);
    }

    private void openCommunityDetailDialog(@NotNull Player player,
                                           @NotNull Character character,
                                           @Nullable String query,
                                           boolean includeCreator) {
        String texture = character.getCharacterSkin() != null && character.getCharacterSkin().getValue() != null
                ? character.getCharacterSkin().getValue()
                : CacheManagerV2.DEFAULT_STEVE_TEXTURE;
        String creatorName = Bukkit.getOfflinePlayer(character.getCreator()).getName();
        Consumer<Player> backToBrowser = p -> openCommunityBrowser(p, query, includeCreator);

        VexelButtonDialog dialog = new VexelButtonDialog("&8Character » " + character.getName())
                .addMessage("&7Creator: &3" + (creatorName != null ? creatorName : "Unknown")
                        + (character.getDescription() != null ? "\n&7Description: &f" + character.getDescription() : ""))
                .setColumns(2)
                .setParent(backToBrowser);

        Component equipLabel = ChatUtils.makeHeadLabel(texture, "&aEquip Character");
        dialog.addButton(equipLabel, "&7Apply this character's nickname and skin", p -> {
            equipCharacter(context, p, character);
            openMainDialog(p);
        });

        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.GREEN_ARROW_DOWN, "&3Save Copy to Yours"),
                "&7Save a personal copy to Your Characters",
                p -> {
                    CharacterSkin srcSkin = character.getCharacterSkin();
                    CharacterSkin copiedSkin = srcSkin != null
                            ? new CharacterSkin(srcSkin.getName(), srcSkin.getValue(), srcSkin.getSignature(), p.getUniqueId().toString())
                            : null;
                    Character copy = new Character(java.util.UUID.randomUUID(), character.getName(), character.getDescription(), copiedSkin, CharacterType.PRIVATE, p.getUniqueId(), System.currentTimeMillis());
                    context.getCharacterService().addCharacter(copy);
                    TextUtils.send(p, "<green>Saved a copy of <dark_aqua><name></dark_aqua> to Your Characters!</green>",
                            Placeholder.unparsed("name", character.getName()));
                }
        );

        if (player.getUniqueId().equals(character.getCreator()) || player.hasPermission("drusk.admin")) {
            dialog.addButton(
                    ChatUtils.makeLabel(HeadTexture.BLACKSTONE_BRICKS_UNLOCKED, "&eUnpublish"),
                    "&7Move this character back to Private",
                    p -> {
                        character.setCharacterType(CharacterType.PRIVATE);
                        context.getCharacterService().updateCharacter(character);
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

    public static void equipCharacter(@NotNull DruskContext context,
                                      @NotNull Player player,
                                      @NotNull Character character) {
        if (character.getCharacterSkin() != null
                && context.getCharacterService().canUseSkins(player)
                && character.getCharacterSkin().getValue() != null
                && character.getCharacterSkin().getSignature() != null) {
            String value = character.getCharacterSkin().getValue();
            String sig = character.getCharacterSkin().getSignature();
            PlayerUtils.setSkin(player, value, sig);
            context.getCharacterService().saveActiveSkin(player.getUniqueId(), value, sig);
        }
        if (character.getName() != null) {
            NicknameCmd.applyNickname(context, player, player, character.getName());
        }
        TextUtils.send(player, "<green>Equipped character <dark_aqua><name></dark_aqua>!</green>",
                Placeholder.unparsed("name", character.getName() != null ? character.getName() : "Unknown"));
    }

    public static void resetCharacter(@NotNull DruskContext context, @NotNull Player player) {
        NicknameCmd.applyNickname(context, player, player, "reset");
        context.getCharacterService().clearActiveSkin(player.getUniqueId());
        PlayerUtils.setRealSkin(player, player, context.getDrusk());
        TextUtils.send(player, "<green>Reset your character customization.</green>");
    }
}