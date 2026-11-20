package me.itsmcb.drusk.features.skin;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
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
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.regex.Pattern;

public class ExportSCmd extends DruskPlayerSubCommand {

    private static final Pattern SAFE_FILE_NAME = Pattern.compile("[a-zA-Z0-9_-]+");

    private final VexelArg<String> NAME_ARG;

    public ExportSCmd(@NotNull DruskContext context) {
        super(context, "export", "Export your current skin as a PNG file", "drusk.skin.export");
        this.NAME_ARG = VexelArg.word("name", "Output file name (without .png)");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NAME_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String rawName = requireArg(ctx, NAME_ARG).trim();
        String fileName = rawName.endsWith(".png")
                ? rawName.substring(0, rawName.length() - 4)
                : rawName;

        if (!SAFE_FILE_NAME.matcher(fileName).matches()) {
            TextUtils.send(player, "<red>File name can only contain letters, numbers, underscores, and hyphens.</red>");
            return;
        }

        for (var profileProperty : player.getPlayerProfile().getProperties()) {
            if (!profileProperty.getName().equals("textures")) {
                continue;
            }
            URL skinUrl = new PlayerSkinData(profileProperty.getValue(), profileProperty.getSignature()).getSkinUrl();
            if (skinUrl == null) {
                TextUtils.send(player, "<red>Could not resolve a skin texture URL from your profile!</red>");
                return;
            }

            // Export PNG file asynchronously
            Bukkit.getScheduler().runTaskAsynchronously(context.getDrusk(), () -> {
                try {
                    File skinsFolder = new File(context.getDrusk().getDataFolder(), "skins");
                    skinsFolder.mkdirs();
                    File skinFile = new File(skinsFolder, fileName + ".png");
                    URLConnection connection = skinUrl.openConnection();
                    connection.setConnectTimeout(5000);
                    connection.setReadTimeout(10000);
                    try (InputStream in = connection.getInputStream()) {
                        Files.copy(in, skinFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                    Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                        if (player.isOnline()) {
                            TextUtils.send(player,
                                    "<green>Exported skin to <dark_aqua>skins/<file>.png</dark_aqua></green>",
                                    Placeholder.unparsed("file", fileName));
                        }
                    });
                } catch (IOException e) {
                    context.getDrusk().getLogger().warning("Failed to export skin PNG for " + fileName + ": " + e.getMessage());
                    Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                        if (player.isOnline()) {
                            TextUtils.send(player, "<red>Failed to export skin PNG. Check console for details.</red>");
                        }
                    });
                }
            });
            return;
        }
        TextUtils.send(player, "<red>Could not find texture data on your profile!</red>");
    }
}