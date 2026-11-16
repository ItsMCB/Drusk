package me.itsmcb.drusk.features.weext;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.hooks.VoyageHook;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelButtonDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelPaginatedDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

public class WorldEditMenuCmd extends DruskRootCommand {

    public WorldEditMenuCmd(@NotNull DruskContext context) {
        super(context, "wm", "Open the WorldEdit helper menu", "drusk.wm", true);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        openMainDialog(player);
    }

    public void openMainDialog(@NotNull Player player) {
        VexelButtonDialog main = new VexelButtonDialog("&3&nWorld Edit Menu")
                .addMessage("&7Select a WorldEdit helper tool.")
                .setColumns(2)
                .addButton(
                        ChatUtils.makeLabel(Material.SNOW_BLOCK, "&dSet Biome"),
                        "&7Browse and apply a biome to your WorldEdit selection",
                        this::openBiomeDialog
                )
                .addButton(
                        ChatUtils.makeLabel(Material.TALL_GRASS, "&dApply Grass and Ferns"),
                        "&7For this to work, ensure your selection includes air above it.",
                        p -> WERun.runWECmd("/re \"air >2\" #simplex[4][tall_grass,fern,air,air,air]", p)
                )
                .addButton(
                        ChatUtils.makeLabel(Material.WATER_BUCKET, "&dFill with Liquid"),
                        "&7Flood radius with water, lava, or drain it.",
                        p -> openFloodDialog(p, null)
                );

        main.open(player);
    }

    private void openBiomeDialog(@NotNull Player player) {
        List<Biome> validBiomes = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.BIOME)
                .stream()
                .filter(b -> !b.key().value().equals("custom"))
                .sorted(Comparator.comparing(b -> b.key().value()))
                .toList();

        new VexelPaginatedDialog<>(context.getDrusk(), "&3&nBiome Selector", validBiomes)
                .setEmptyMessage("&7No biomes found.")
                .setParent(this::openMainDialog)
                .setColumns(3)
                .setItemsPerPage(18)
                .setRenderer(biome -> {
                    String biomeKey = biome.key().value();
                    return VexelPaginatedDialog.ButtonEntry.of(
                            ChatUtils.makeLabel(Material.PAPER, "&d&l" + biomeKey),
                            "&7Click to run //setbiome " + biomeKey,
                            p -> {
                                WERun.runWECmd("/setbiome " + biomeKey, p);
                                refreshClientBiome(p);
                            }
                    );
                })
                .open(player);
    }

    private void refreshClientBiome(@NotNull Player player) {
        // Teleport player away and then back so that their client refreshes the biome
        Location loc = player.getLocation().clone();
        World currentWorld = loc.getWorld();
        World fallbackWorld = VoyageHook.getMainLevel()
                .filter(w -> !w.equals(currentWorld))
                .orElseGet(() -> Bukkit.getWorlds().stream()
                        .filter(w -> !w.equals(currentWorld))
                        .findFirst()
                        .orElse(null));

        if (fallbackWorld == null) {
            return;
        }
        player.teleportAsync(fallbackWorld.getSpawnLocation()).thenRun(() ->
                Bukkit.getScheduler().runTaskLater(context.getDrusk(), () -> {
                    if (player.isOnline()) {
                        player.teleportAsync(loc);
                    }
                }, 2L));
    }

    private void openFloodDialog(@NotNull Player player, @Nullable String errorMessage) {
        VexelInputDialog dialog = new VexelInputDialog("&3&nLiquid Manager")
                .addMessage("&7Select an action and enter a radius (integer number like 20).")
                .setParent(this::openMainDialog);

        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.singleOption(
                        "cmd",
                        TextUtils.mm("<aqua>Action</aqua>"),
                        List.of(
                                SingleOptionDialogInput.OptionEntry.create("/fill water ", TextUtils.mm("<aqua>Water</aqua>"), true),
                                SingleOptionDialogInput.OptionEntry.create("/fill lava ", TextUtils.mm("<gold>Lava</gold>"), false),
                                SingleOptionDialogInput.OptionEntry.create("/drain ", TextUtils.mm("<gray>Drain</gray>"), false)
                        ))
                .width(200)
                .build());

        dialog.addInput(DialogInput.text("radius", TextUtils.mm("<aqua>Radius</aqua>"))
                .initial("20")
                .maxLength(6)
                .width(200)
                .build());

        dialog.onConfirm(dialogCtx -> {
            String cmdPrefix = dialogCtx.getInputText("cmd");
            String radiusStr = dialogCtx.getInputText("radius");
            int radius;
            try {
                radius = Integer.parseInt(radiusStr != null ? radiusStr.trim() : "");
                if (radius <= 0) {
                    throw new NumberFormatException("Radius must be positive");
                }
            } catch (NumberFormatException e) {
                openFloodDialog(player, "&cYou did not type in a valid positive integer number. Try again.");
                return;
            }
            String prefix = cmdPrefix != null ? cmdPrefix : "/fill water ";
            WERun.runWECmd(prefix + radius, player);
        });

        dialog.open(player);
    }
}