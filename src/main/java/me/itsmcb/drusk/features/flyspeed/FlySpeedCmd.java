package me.itsmcb.drusk.features.flyspeed;

import com.mojang.brigadier.arguments.StringArgumentType;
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
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class FlySpeedCmd extends DruskRootCommand {

    private final VexelArg<String> SPEED_ARG;
    private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;

    public FlySpeedCmd(@NotNull DruskContext context) {
        super(context, "flyspeed", "Set flight speed.", "drusk.flyspeed", true);
        this.SPEED_ARG = VexelArg.builder("speed", StringArgumentType.word(), String.class, "Speed from 0.0 to 10.0, or 'reset'")
                .suggests(List.of("reset", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"))
                .build();
        this.PLAYER_ARG = VexelArg.optionalPlayer("player", "Target player (optional)");
    }

    @Override
    public @NotNull List<String> getAliases() {
        return List.of("fs");
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(SPEED_ARG, PLAYER_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) throws CommandSyntaxException {
        String speedInput = requireArg(ctx, SPEED_ARG);

        // Determine if the speed input is valid
        float speed = 1f;
        if (!speedInput.equalsIgnoreCase("reset")) {
            try {
                speed = Float.parseFloat(speedInput);
                if (!Float.isFinite(speed)) {
                    throw new NumberFormatException("Not finite");
                }
            } catch (NumberFormatException e) {
                TextUtils.send(player, "<red>Invalid input number!</red>");
                sendUsageHelp(ctx.getSource(), path);
                return;
            }
        }

        // Determine if speed is possible
        if (speed > 10f || speed < -10f) {
            TextUtils.send(player, "<red>Flight speed must be between -10 and 10!</red>");
            return;
        }

        // Apply speed to target
        Player target = player;
        PlayerSelectorArgumentResolver resolver = optionalArg(ctx, PLAYER_ARG);
        if (resolver != null) {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                TextUtils.send(player, "<red>Player isn't online!</red>");
                return;
            }
            target = resolved.getFirst();
        }

        target.setFlySpeed(speed == 0.0f ? 0.0f : speed / 10.0f);
        TextUtils.send(player,
                "<gray>Set fly speed of <green><player></green> to <green><speed></green></gray>",
                Placeholder.unparsed("player", target.getName()),
                Placeholder.unparsed("speed", String.valueOf(speed))
        );
    }
}