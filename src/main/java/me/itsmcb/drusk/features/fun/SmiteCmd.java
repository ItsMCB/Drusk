package me.itsmcb.drusk.features.fun;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class SmiteCmd extends DruskRootCommand {

    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;
    private final VexelArg<Integer> AMOUNT_ARG;

    public SmiteCmd(@NotNull DruskContext context) {
        super(context, "smite", "Summon lightning upon a player.", "drusk.smite", true);
        this.PLAYER_ARG = VexelArg.player("player", "Target online player");
        this.AMOUNT_ARG = VexelArg.builder("amount", IntegerArgumentType.integer(1, 100), Integer.class, "Number of lightning strikes")
                .optional()
                .suggests(List.of("1", "3", "5", "10"))
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(PLAYER_ARG, AMOUNT_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver resolver = requireArg(ctx, PLAYER_ARG);
        List<Player> resolved = resolver.resolve(ctx.getSource());
        if (resolved.isEmpty() || !resolved.getFirst().isOnline()) {
            TextUtils.send(player, "<red>Please provide an online player target argument.</red>");
            return;
        }

        Player targetPlayer = resolved.getFirst();
        Integer amountArg = optionalArg(ctx, AMOUNT_ARG);
        AtomicInteger strikes = new AtomicInteger(amountArg != null ? amountArg : 1);

        TextUtils.send(player,
                "<light_purple><player></light_purple> <gray>is feeling your wrath!</gray>",
                Placeholder.unparsed("player", targetPlayer.getName())
        );

        BukkitRunnable runnable = new BukkitRunnable() {
            @Override
            public void run() {
                if (!targetPlayer.isOnline() || strikes.get() <= 0) {
                    cancel();
                    return;
                }
                targetPlayer.getWorld().strikeLightningEffect(targetPlayer.getLocation());
                strikes.decrementAndGet();
            }
        };
        runnable.runTaskTimer(context.getDrusk(), 0L, 2L);
    }
}