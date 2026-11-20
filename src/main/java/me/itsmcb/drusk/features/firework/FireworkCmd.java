package me.itsmcb.drusk.features.firework;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import me.itsmcb.vexelcore.common.api.HeadTexture;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class FireworkCmd extends DruskRootCommand {

    private static final DateTimeFormatter CREATED_AT_FORMATTER = DateTimeFormatter
            .ofPattern("MM/dd/yyyy h:mm a", Locale.US)
            .withZone(ZoneId.systemDefault());

    public FireworkCmd(@NotNull DruskContext context) {
        super(context, "fw", "Create, modify, save, and share fireworks", "drusk.firework", true);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        openMainDialog(player);
    }

    public void openMainDialog(@NotNull Player player) {
        VexelButtonDialog creator = new VexelButtonDialog("&8Libre Galaxy Fireworks")
                .addMessage("&7Create, modify, save, and share custom fireworks.")
                .setColumns(2)
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.GREEN_PLUS, "&3Create New"),
                        "&7Create a firework from scratch\n\n&3➤ &7Click to open editor",
                        p -> openRocketEditor(p, new ItemStack(Material.FIREWORK_ROCKET))
                )
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.TOOL_RACK, "&3Modify Hand"),
                        "&7Edit the rocket in your main hand\n\n&3➤ &7Click to open editor",
                        p -> {
                            ItemStack mainHand = p.getInventory().getItemInMainHand().clone();
                            if (!mainHand.getType().equals(Material.FIREWORK_ROCKET)) {
                                TextUtils.send(p, "<red>You must hold a rocket in your hand to use this feature!</red>");
                                return;
                            }
                            openRocketEditor(p, mainHand);
                        }
                )
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.GREEN_HEART, "&3Personal Saves"),
                        "&7Fireworks you've created and saved\n\n&3➤ &7Click to view",
                        p -> openSavesDialog(p, p.getUniqueId())
                )
                .addButton(
                        ChatUtils.makeLabel(HeadTexture.CLASSIC_GLOBE, "&3Public Saves"),
                        "&7Fireworks made by others\n\n&3➤ &7Click to view",
                        p -> openSavesDialog(p, null)
                );

        creator.open(player);
    }

    private String fireworkName(@NotNull CustomFirework cf) {
        return "&3" + ((cf.getName() == null) ? "Unnamed Firework" : cf.getName() + "&r");
    }

    private static @NotNull String formatCreatedAt(long createdAt) {
        if (createdAt <= 0) {
            return "Unknown";
        }
        return CREATED_AT_FORMATTER.format(Instant.ofEpochMilli(createdAt));
    }

    public void openSavesDialog(@NotNull Player player, @Nullable UUID filter) {
        List<CustomFirework> fireworks = filter != null
                ? context.getFireworkService().getAllSavedFireworksFrom(filter)
                : context.getFireworkService().getAllPublicFireworks();

        String title = "&8" + ((filter == null) ? "Public" : "Your") + " Saves";
        String emptyMsg = (filter == null)
                ? "&7No public fireworks have been shared yet."
                : "&7You haven't saved any fireworks yet.";

        new VexelPaginatedDialog<>(context.getDrusk(), title, fireworks)
                .setEmptyMessage(emptyMsg)
                .setParent(this::openMainDialog)
                .setColumns(2)
                .setItemsPerPage(12)
                .setRenderer(fw -> {
                    String creatorLine = filter == null
                            ? "&7Creator: &3" + context.getFireworkService().resolveCreatorName(fw) + "\n"
                            : "&7Visibility: &3" + (fw.isPrivate() ? "Private" : "Public") + "\n";
                    String tooltip = creatorLine
                            + "&7Created: &3" + formatCreatedAt(fw.getCreatedAt())
                            + "\n\n&7Click to view or obtain";
                    return VexelPaginatedDialog.ButtonEntry.of(
                            ChatUtils.makeLabel(Material.FIREWORK_ROCKET, fireworkName(fw)),
                            tooltip,
                            p -> openEditSaveDialog(p, fw, filter)
                    );
                })
                .open(player);
    }

    public void openEditSaveDialog(@NotNull Player player,
                                   @NotNull CustomFirework customFirework,
                                   @Nullable UUID returnFilter) {
        boolean isCreator = player.getUniqueId().equals(customFirework.getCreator());
        boolean isAdmin = player.hasPermission("drusk.admin");

        VexelButtonDialog saveEditor = new VexelButtonDialog("&8Saved Firework")
                .addMessage("&7Firework: " + fireworkName(customFirework)
                        + "\n&7Creator: &3" + context.getFireworkService().resolveCreatorName(customFirework)
                        + "\n&7Created: &3" + formatCreatedAt(customFirework.getCreatedAt()))
                .setColumns(2)
                .setParent(p -> openSavesDialog(p, returnFilter))
                .addButton(
                        ChatUtils.makeLabel(Material.FIREWORK_ROCKET, "&aObtain Copy"),
                        "&7Add a copy to your inventory\n\n&3➤ &7Click to obtain",
                        p -> {
                            p.getInventory().addItem(customFirework.getItem());
                            TextUtils.send(p, "<green>Added firework copy to your inventory!</green>");
                        }
                );

        if (isCreator) {
            // Rename
            saveEditor.addButton(
                    ChatUtils.makeLabel(Material.NAME_TAG, "&3Name"),
                    "&7Rename this saved firework",
                    p -> openNameDialog(p, customFirework, returnFilter, null)
            );

            // Sharing toggle
            if (customFirework.isPrivate()) {
                saveEditor.addButton(
                        ChatUtils.makeLabel(HeadTexture.BLACKSTONE_BRICKS_LOCKED, "&3Currently Private"),
                        "&7Click to make public",
                        p -> {
                            customFirework.setIsPrivate(false);
                            context.getFireworkService().updateSavedFirework(customFirework);
                            openEditSaveDialog(p, customFirework, returnFilter);
                        }
                );
            } else {
                saveEditor.addButton(
                        ChatUtils.makeLabel(HeadTexture.BLACKSTONE_BRICKS_UNLOCKED, "&3Currently Public"),
                        "&7Click to make private",
                        p -> {
                            customFirework.setIsPrivate(true);
                            context.getFireworkService().updateSavedFirework(customFirework);
                            openEditSaveDialog(p, customFirework, returnFilter);
                        }
                );
            }
        } else if (isAdmin && !customFirework.isPrivate()) {
            saveEditor.addButton(
                    ChatUtils.makeLabel(HeadTexture.BLACKSTONE_BRICKS_UNLOCKED, "&eUnpublish"),
                    "&7Move this firework back to Private",
                    p -> {
                        customFirework.setIsPrivate(true);
                        context.getFireworkService().updateSavedFirework(customFirework);
                        TextUtils.send(p, "<yellow>Moved saved firework to Private.</yellow>");
                        openSavesDialog(p, returnFilter);
                    }
            );
        }

        if (isCreator || isAdmin) {
            // Delete
            saveEditor.addButton(
                    ChatUtils.makeLabel(HeadTexture.RED_X, "&cDelete"),
                    "&7Permanently delete this saved firework",
                    p -> {
                        context.getFireworkService().deleteSavedFirework(customFirework.getId());
                        TextUtils.send(p, "<gray>Deleted saved firework.</gray>");
                        openSavesDialog(p, returnFilter);
                    }
            );
        }

        saveEditor.open(player);
    }

    private void openNameDialog(@NotNull Player player,
                                @NotNull CustomFirework customFirework,
                                @Nullable UUID returnFilter,
                                @Nullable String errorMessage) {
        VexelInputDialog dialog = new VexelInputDialog("&8Rename Firework")
                .addMessage("&7Please enter a name for your firework (max 34 characters).")
                .setParent(p -> openEditSaveDialog(p, customFirework, returnFilter));

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("name", TextUtils.mm("<dark_aqua>Firework Name</dark_aqua>"))
                .initial(customFirework.getName() != null ? customFirework.getName() : "")
                .maxLength(34)
                .width(220)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String raw = dialogCtx.getInputText("name");
            String input = raw == null ? "" : raw.trim();
            if (input.isEmpty() || input.length() >= 35) {
                openNameDialog(player, customFirework, returnFilter, "&cName must be between 1 and 34 characters!");
                return;
            }
            customFirework.setName(input);
            context.getFireworkService().updateSavedFirework(customFirework);
            openEditSaveDialog(player, customFirework, returnFilter);
        });

        dialog.open(player);
    }

    public void openRocketEditor(@NotNull Player player, @NotNull ItemStack firework) {
        FireworkMeta fwm = (FireworkMeta) firework.getItemMeta();
        firework.setAmount(64);

        VexelButtonDialog editor = new VexelButtonDialog("&8Rocket Editor")
                .addMessage("&7Configure rocket flight power and explosion effects.")
                .setColumns(2)
                .setParent(this::openMainDialog);

        // Obtain
        editor.addButton(
                ChatUtils.makeLabel(HeadTexture.FIREWORK_ROCKET, "&aCreate"),
                "&7Add a copy of current firework state to your inventory\n\n&3➤ &7Click to obtain",
                p -> {
                    p.getInventory().addItem(firework.clone());
                    TextUtils.send(p, "<green>Added firework stack to your inventory!</green>");
                }
        );

        // Save
        editor.addButton(
                ChatUtils.makeLabel(HeadTexture.GREEN_ARROW_DOWN, "&3Save"),
                "&7Saves current firework state for later access and sharing\n\n&3➤ &7Click to save",
                p -> {
                    if (context.getFireworkService().hasReachedSaveLimit(p)) {
                        TextUtils.send(p, "<red>You can't create more than <max> saved fireworks at this time.</red>",
                                Placeholder.unparsed("max", String.valueOf(context.getFireworkService().getMaxSavedPerPlayer())));
                        return;
                    }
                    CustomFirework saved = context.getFireworkService().saveNewFirework(p, firework);
                    TextUtils.send(p, "<green>Saved firework to Personal Saves!</green>");
                    openEditSaveDialog(p, saved, p.getUniqueId());
                }
        );

        // Power
        editor.addButton(
                ChatUtils.makeLabel(Material.GUNPOWDER, "&3Power &7(" + fwm.getPower() + ")"),
                "&7Sets the approximate power of the firework.\n&7Each level of power is half a second of flight time.\n\n&3ℹ &7Currently: &3" + fwm.getPower() + "\n\n&3➤ &7Click to configure power level",
                p -> openPowerDialog(p, firework)
        );

        // Effects
        List<FireworkEffect> effects = fwm.getEffects();
        for (int i = 0; i < effects.size(); i++) {
            int finalI = i;
            FireworkEffect effect = effects.get(i);
            StringBuilder tooltip = new StringBuilder()
                    .append("&8╠═ &7Type: &3").append(effect.getType().name()).append("\n")
                    .append("&8╠═ &7Flicker: &3").append(effect.hasFlicker()).append("\n")
                    .append("&8╠═ &7Trail: &3").append(effect.hasTrail()).append("\n")
                    .append("&8╠═ &7Colors\n");
            effect.getColors().forEach(color -> {
                String hex = TextColor.color(color.getRed(), color.getGreen(), color.getBlue()).asHexString();
                tooltip.append("&8╠══ &3").append(hex).append("\n");
            });
            tooltip.append("&8╠═ &7Fade Colors\n");
            effect.getFadeColors().forEach(color -> {
                String hex = TextColor.color(color.getRed(), color.getGreen(), color.getBlue()).asHexString();
                tooltip.append("&8╠══ &3").append(hex).append("\n");
            });
            tooltip.append("\n&3➤ &7Click to edit");

            editor.addButton(
                    ChatUtils.makeLabel(Material.FIREWORK_STAR, "&3Effect #" + (i + 1)),
                    tooltip.toString(),
                    p -> openEffectEditor(p, firework, finalI, EffectDraft.fromEffect(effect))
            );
        }

        // New effect
        if (effects.size() <= 10) {
            editor.addButton(
                    ChatUtils.makeLabel(HeadTexture.GREEN_PLUS, "&aNew Effect"),
                    "&7Add another effect\n\n&3➤ &7Click to open new effect editor",
                    p -> openEffectEditor(p, firework, null, new EffectDraft())
            );
        }

        editor.open(player);
    }

    private void openPowerDialog(@NotNull Player player, @NotNull ItemStack rocket) {
        FireworkMeta fwm = (FireworkMeta) rocket.getItemMeta();
        int initialPower = Math.clamp(fwm.getPower(), 0, 10);

        new VexelInputDialog("&8Rocket Editor » Power")
                .addMessage("&7Sets the approximate power of the firework. Each level is half a second of flight time (0-10).")
                .setParent(p -> openRocketEditor(p, rocket))
                .addInput(DialogInput.numberRange("power", TextUtils.mm("<dark_aqua>Power Level</dark_aqua>"), 0.0f, 10.0f)
                        .step(1.0f)
                        .initial((float) initialPower)
                        .width(220)
                        .build())
                .onConfirm(dialogCtx -> {
                    int power = Math.clamp(dialogCtx.getInputInt("power", initialPower), 0, 10);
                    fwm.setPower(power);
                    rocket.setItemMeta(fwm);
                    openRocketEditor(player, rocket);
                })
                .open(player);
    }

    private void openEffectEditor(@NotNull Player player,
                                  @NotNull ItemStack firework,
                                  @Nullable Integer effectId,
                                  @NotNull EffectDraft draft) {
        VexelButtonDialog dialog = new VexelButtonDialog("&8Rocket Editor » Effect")
                .addMessage("&7Configure explosion shape, colors, flicker, and trail.")
                .setColumns(2)
                .setParent(p -> openRocketEditor(p, firework));

        // Type
        dialog.addButton(
                ChatUtils.makeLabel(Material.FIREWORK_STAR, "&3Type: &f" + draft.type.name()),
                "&7The shape of the explosion\n\n&3ℹ &7Currently: &3" + draft.type.name() + "\n\n&3➤ &7Click to configure",
                p -> openTypeDialog(p, firework, effectId, draft)
        );

        // Initial color
        StringBuilder colorTooltip = new StringBuilder("&7The colors of the initial particles of\n&7the explosion, randomly selected from\n\n");
        if (!draft.colors.isEmpty()) {
            colorTooltip.append("&3ℹ &7Currently\n");
            draft.colors.forEach(c -> colorTooltip.append("&8╠══ &3")
                    .append(TextColor.color(c.getRed(), c.getGreen(), c.getBlue()).asHexString())
                    .append("\n"));
            colorTooltip.append("\n");
        }
        colorTooltip.append("&3➤ &7Click to add color");
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.PAINT_BUCKET_RAINBOW, "&3Initial Color &7(" + draft.colors.size() + ")"),
                colorTooltip.toString(),
                p -> openColorDialog(p, firework, effectId, draft, true)
        );

        // Fade color
        StringBuilder fadeTooltip = new StringBuilder("&7The colors of the fading particles of\n&7the explosion, randomly selected from\n\n");
        if (!draft.fadeColors.isEmpty()) {
            fadeTooltip.append("&3ℹ &7Currently\n");
            draft.fadeColors.forEach(c -> fadeTooltip.append("&8╠══ &3")
                    .append(TextColor.color(c.getRed(), c.getGreen(), c.getBlue()).asHexString())
                    .append("\n"));
            fadeTooltip.append("\n");
        }
        fadeTooltip.append("&3➤ &7Click to add fade color");
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.PAINT_BUCKET_RAINBOW, "&3Fade Color &7(" + draft.fadeColors.size() + ")"),
                fadeTooltip.toString(),
                p -> openColorDialog(p, firework, effectId, draft, false)
        );

        // Flicker
        dialog.addButton(
                ChatUtils.makeLabel(Material.GLOWSTONE_DUST, "&3Flicker: &f" + draft.flicker),
                "&7Whether or not the explosion has a twinkle effect\n\n&3➤ &7Click to toggle",
                p -> {
                    draft.flicker = !draft.flicker;
                    openEffectEditor(p, firework, effectId, draft);
                }
        );

        // Trail
        dialog.addButton(
                ChatUtils.makeLabel(Material.LEVER, "&3Trail: &f" + draft.trail),
                "&7Whether or not the explosion has a trail effect\n\n&3➤ &7Click to toggle",
                p -> {
                    draft.trail = !draft.trail;
                    openEffectEditor(p, firework, effectId, draft);
                }
        );

        // Remove
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.RED_X, "&cRemove"),
                "&7Remove this effect",
                p -> {
                    FireworkMeta fwm = (FireworkMeta) firework.getItemMeta();
                    if (effectId != null && effectId >= 0 && effectId < fwm.getEffectsSize()) {
                        fwm.removeEffect(effectId);
                    }
                    firework.setItemMeta(fwm);
                    openRocketEditor(p, firework);
                }
        );

        // Done
        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.GREEN_CHECK_MARK, "&aDone"),
                "&7Save effect and go back to the rocket editor",
                p -> {
                    if (draft.colors.isEmpty()) {
                        TextUtils.send(p, "<yellow>No initial color was selected, defaulting to white.</yellow>");
                        draft.colors.add(Color.WHITE);
                    }
                    FireworkMeta fwm = (FireworkMeta) firework.getItemMeta();
                    if (effectId != null && effectId >= 0 && effectId < fwm.getEffectsSize()) {
                        fwm.removeEffect(effectId);
                    }
                    fwm.addEffect(draft.build());
                    firework.setItemMeta(fwm);
                    openRocketEditor(p, firework);
                }
        );

        dialog.open(player);
    }

    private void openTypeDialog(@NotNull Player player,
                                @NotNull ItemStack firework,
                                @Nullable Integer effectId,
                                @NotNull EffectDraft draft) {
        VexelButtonDialog dialog = new VexelButtonDialog("&8Rocket Editor » Type")
                .addMessage("&7Select explosion shape:")
                .setColumns(2)
                .setParent(p -> openEffectEditor(p, firework, effectId, draft));

        addTypeButton(dialog, "Ball", FireworkEffect.Type.BALL, firework, effectId, draft);
        addTypeButton(dialog, "Large Ball", FireworkEffect.Type.BALL_LARGE, firework, effectId, draft);
        addTypeButton(dialog, "Star", FireworkEffect.Type.STAR, firework, effectId, draft);
        addTypeButton(dialog, "Burst", FireworkEffect.Type.BURST, firework, effectId, draft);
        addTypeButton(dialog, "Creeper", FireworkEffect.Type.CREEPER, firework, effectId, draft);

        dialog.open(player);
    }

    private void addTypeButton(@NotNull VexelButtonDialog dialog,
                               @NotNull String label,
                               @NotNull FireworkEffect.Type type,
                               @NotNull ItemStack firework,
                               @Nullable Integer effectId,
                               @NotNull EffectDraft draft) {
        dialog.addButton(
                ChatUtils.makeLabel(Material.FIREWORK_STAR, "&3" + label),
                "&7Set explosion type to " + label,
                p -> {
                    draft.type = type;
                    openEffectEditor(p, firework, effectId, draft);
                }
        );
    }

    private void openColorDialog(@NotNull Player player,
                                 @NotNull ItemStack firework,
                                 @Nullable Integer effectId,
                                 @NotNull EffectDraft draft,
                                 boolean isRegularColor) {
        VexelButtonDialog dialog = new VexelButtonDialog("&8Rocket Editor » " + (isRegularColor ? "Initial" : "Fade") + " Color")
                .addMessage("&7Pick a preset dye color or enter a custom hex code.")
                .setColumns(3)
                .setParent(p -> openEffectEditor(p, firework, effectId, draft));

        for (DyeColor dye : DyeColor.values()) {
            Material dyeMat = Material.valueOf(dye.name() + "_DYE");
            dialog.addButton(
                    ChatUtils.makeLabel(dyeMat, "&3" + dye.name()),
                    "&7Add " + dye.name() + " color",
                    p -> {
                        if (isRegularColor) {
                            draft.colors.add(dye.getColor());
                        } else {
                            draft.fadeColors.add(dye.getColor());
                        }
                        openEffectEditor(p, firework, effectId, draft);
                    }
            );
        }

        dialog.addButton(
                ChatUtils.makeLabel(Material.NAME_TAG, "&dCustom Hex Color"),
                "&7Enter a hex color code (ex. #ff00fb)",
                p -> openHexColorDialog(p, firework, effectId, draft, isRegularColor, null)
        );

        dialog.addButton(
                ChatUtils.makeLabel(HeadTexture.RED_X, "&cClear Colors"),
                "&7Clear all selected " + (isRegularColor ? "initial" : "fade") + " colors",
                p -> {
                    if (isRegularColor) {
                        draft.colors.clear();
                    } else {
                        draft.fadeColors.clear();
                    }
                    openEffectEditor(p, firework, effectId, draft);
                }
        );

        dialog.open(player);
    }

    private void openHexColorDialog(@NotNull Player player,
                                    @NotNull ItemStack firework,
                                    @Nullable Integer effectId,
                                    @NotNull EffectDraft draft,
                                    boolean isRegularColor,
                                    @Nullable String errorMessage) {
        VexelInputDialog dialog = new VexelInputDialog("&8Custom Hex Color")
                .addMessage("&7Please input a hex color code (ex. &f#ff00fb&7).")
                .setParent(p -> openColorDialog(p, firework, effectId, draft, isRegularColor));

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("hex", TextUtils.mm("<dark_aqua>Hex Color (#RRGGBB)</dark_aqua>"))
                .initial("#")
                .maxLength(7)
                .width(180)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String raw = dialogCtx.getInputText("hex");
            String input = raw == null ? "" : raw.trim();
            if (!input.startsWith("#")) {
                input = "#" + input;
            }
            TextColor tc = TextColor.fromHexString(input);
            if (tc == null) {
                openHexColorDialog(player, firework, effectId, draft, isRegularColor, "&cYour input must be a valid hex color code (ex. #ff00fb)!");
                return;
            }
            Color color = Color.fromRGB(tc.red(), tc.green(), tc.blue());
            if (isRegularColor) {
                draft.colors.add(color);
            } else {
                draft.fadeColors.add(color);
            }
            openEffectEditor(player, firework, effectId, draft);
        });

        dialog.open(player);
    }

    private static final class EffectDraft {
        FireworkEffect.Type type = FireworkEffect.Type.BALL;
        boolean flicker = false;
        boolean trail = false;
        final List<Color> colors = new ArrayList<>();
        final List<Color> fadeColors = new ArrayList<>();

        static EffectDraft fromEffect(@NotNull FireworkEffect effect) {
            EffectDraft draft = new EffectDraft();
            draft.type = effect.getType();
            draft.flicker = effect.hasFlicker();
            draft.trail = effect.hasTrail();
            draft.colors.addAll(effect.getColors());
            draft.fadeColors.addAll(effect.getFadeColors());
            return draft;
        }

        FireworkEffect build() {
            return FireworkEffect.builder()
                    .with(type)
                    .flicker(flicker)
                    .trail(trail)
                    .withColor(colors)
                    .withFade(fadeColors)
                    .build();
        }
    }
}