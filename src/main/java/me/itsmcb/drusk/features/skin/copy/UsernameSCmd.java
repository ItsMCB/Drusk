package me.itsmcb.drusk.features.skin.copy;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.cache.CacheManagerV2;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.utils.ParticleUtils;
import me.itsmcb.vexelcore.bukkit.api.utils.PlayerUtils;
import me.itsmcb.vexelcore.common.api.utils.StringUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class UsernameSCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> USERNAME_ARG;

    public UsernameSCmd(@NotNull DruskContext context) {
        super(context, "username", "Copy a skin by username", "drusk.skin");
        this.USERNAME_ARG = VexelArg.builder("username", StringArgumentType.word(), String.class, "Minecraft username or UUID")
                .suggests(() -> VexelCoreBukkitAPI.getCacheManager().getAllPlayerUsernames())
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(USERNAME_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String username = requireArg(ctx, USERNAME_ARG);
        applySkinByUsername(context, player, username);
    }

    public static void applySkinByUsername(@NotNull DruskContext context,
                                           @NotNull Player player,
                                           @NotNull String username) {
        if (!CacheManagerV2.isValidUsernameFormat(username) && !StringUtils.isUUID(username)) {
            TextUtils.send(player, "<red>Invalid username format.</red>");
            return;
        }
        VexelCoreBukkitAPI.getCacheManager().getCachedPlayer(username)
                .exceptionally(e -> {
                    Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                        if (player.isOnline()) {
                            TextUtils.send(player, "<red>An error occurred. Does that player exist?</red>");
                        }
                    });
                    return null;
                })
                .thenAccept(p -> {
                    if (p == null) {
                        return;
                    }
                    Bukkit.getScheduler().runTask(context.getDrusk(), () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        String tex = p.getPlayerSkinData().getTexture();
                        String sig = p.getPlayerSkinData().getSignature();
                        PlayerUtils.setSkin(player, tex, sig);
                        context.getCharacterService().saveActiveSkin(player.getUniqueId(), tex, sig);
                        ParticleUtils.spawnCircle(
                                0.5,
                                12.0,
                                player.getLocation(),
                                Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(0, 127, 255), 1.0F)
                        );
                        TextUtils.send(player,
                                "<green>Applied skin of <light_purple><name></light_purple>!</green>",
                                Placeholder.unparsed("name", p.getUsername()));
                    });
                });
    }
}