package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import libs.dev.dejvokep.boostedyaml.block.implementation.Section;
import libs.dev.dejvokep.boostedyaml.route.Route;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.cache.PlayerSkinData;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class SaveSCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> NAME_ARG;
    private final VexelArg<String> DESCRIPTION_ARG;

    public SaveSCmd(@NotNull DruskContext context) {
        super(context, "save", "Save a skin", "drusk.skin.save");
        this.NAME_ARG = VexelArg.word("name", "Name for the saved skin");
        this.DESCRIPTION_ARG = VexelArg.builder("description", StringArgumentType.greedyString(), String.class, "Optional skin description")
                .optional()
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NAME_ARG, DESCRIPTION_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String name = requireArg(ctx, NAME_ARG);
        String description = optionalArg(ctx, DESCRIPTION_ARG);

        for (var profileProperty : player.getPlayerProfile().getProperties()) {
            if (!profileProperty.getName().equals("textures")) {
                continue;
            }
            Section category = context.getCostumes().get().getSection("category");
            List<?> existingRaw = category != null ? category.getList("saved") : null;
            ArrayList<DruskCostume> savedCostumes = new ArrayList<>();
            if (existingRaw != null) {
                for (Object obj : existingRaw) {
                    if (obj instanceof DruskCostume costume) {
                        savedCostumes.add(costume);
                    }
                }
            }

            savedCostumes.add(new DruskCostume(name, profileProperty.getValue(), profileProperty.getSignature(), description));
            context.getCostumes().get().set(Route.fromString("category.saved", '.'), savedCostumes);
            context.getCostumes().save();

            TextUtils.send(player,
                    "<light_purple>Saved skin as <gray><name></gray></light_purple>",
                    Placeholder.unparsed("name", name));

            // Save PNG file asynchronously
            URL skinUrl = new PlayerSkinData(profileProperty.getValue(), profileProperty.getSignature()).getSkinUrl();
            if (skinUrl != null) {
                Bukkit.getScheduler().runTaskAsynchronously(context.getDrusk(), () -> {
                    try {
                        File skinsFolder = new File(context.getDrusk().getDataFolder(), "skins");
                        skinsFolder.mkdirs();
                        File skinFile = new File(skinsFolder, name + ".png");
                        try (InputStream in = skinUrl.openStream()) {
                            Files.copy(in, skinFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                    } catch (IOException e) {
                        context.getDrusk().getLogger().warning("Failed to save skin PNG for " + name + ": " + e.getMessage());
                    }
                });
            }
            return;
        }
        TextUtils.send(player, "<red>Could not find texture data on your profile!</red>");
    }
}