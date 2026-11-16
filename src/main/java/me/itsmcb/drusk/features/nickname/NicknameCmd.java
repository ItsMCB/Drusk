package me.itsmcb.drusk.features.nickname;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.vexelcore.bukkit.api.dialog.VexelInputDialog;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandNode;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class NicknameCmd extends DruskRootCommand {

    private final VexelArg<String> NICKNAME_ARG;

    public NicknameCmd(@NotNull DruskContext context) {
        super(context, "nick", "Change your nickname", "drusk.character", true);
        this.NICKNAME_ARG = VexelArg.builder("nickname", StringArgumentType.greedyString(), String.class, "New nickname (1-25 visible characters) or 'reset'")
                .optional()
                .suggests(List.of("reset"))
                .build();
    }

    @Override
    protected boolean hasAutoHelp() {
        return false;
    }

    @Override
    public @NotNull List<VexelCommandNode> getChildren() {
        return List.of(new NickForSCmd(context));
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NICKNAME_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        String nickName = optionalArg(ctx, NICKNAME_ARG);
        if (nickName == null) {
            openNicknameDialog(context, player, null, null);
            return;
        }
        applyNickname(context, player, player, nickName);
    }

    public static void openNicknameDialog(@NotNull DruskContext context,
                                          @NotNull Player player,
                                          @Nullable String errorMessage,
                                          @Nullable Consumer<Player> parentAction) {
        String current = context.getNicknameService().getNickname(player.getUniqueId());
        String colorHint = (player.hasPermission("drusk.character.color") || player.hasPermission("drusk.admin"))
                ? " (supports & color codes)"
                : "";
        VexelInputDialog dialog = new VexelInputDialog("&8Nickname Editor")
                .addMessage("&7Enter a new nickname (1-25 visible characters" + colorHint + "), or type &freset &7to clear it.");

        if (current != null) {
            dialog.addMessage("&7Currently: &3" + current);
        }
        if (errorMessage != null && !errorMessage.isBlank()) {
            dialog.addMessage(errorMessage);
        }

        dialog.addInput(DialogInput.text("nickname", TextUtils.mm("<dark_aqua>Nickname</dark_aqua>"))
                .initial(current != null ? current : "")
                .maxLength(48)
                .width(220)
                .build());

        if (parentAction != null) {
            dialog.setParent(parentAction);
        }

        dialog.onConfirm(dialogCtx -> {
            String raw = dialogCtx.getInputText("nickname");
            String trimmed = raw == null ? "" : raw.trim();
            String sanitized = NicknameService.sanitizeForPermissions(player, trimmed);
            if (!NicknameService.isValidNickname(sanitized)) {
                openNicknameDialog(context, player, "&cYour input must be between 1-25 visible characters!", parentAction);
                return;
            }
            if (!sanitized.equalsIgnoreCase("reset")
                    && !player.hasPermission("drusk.admin")
                    && NicknameService.isImpersonating(player, sanitized)) {
                openNicknameDialog(context, player, "&cYou cannot set your nickname to another player's username!", parentAction);
                return;
            }
            applyNickname(context, player, player, trimmed);
            if (parentAction != null) {
                parentAction.accept(player);
            }
        });

        dialog.open(player);
    }

    public static boolean applyNickname(@NotNull DruskContext context,
                                        @NotNull Player actor,
                                        @NotNull Player target,
                                        @NotNull String rawNickName) {
        String sanitized = NicknameService.sanitizeForPermissions(actor, rawNickName);
        if (!NicknameService.isValidNickname(sanitized)) {
            TextUtils.send(actor, "<red>Your input must be between 1-25 visible characters.</red>");
            return false;
        }
        if (sanitized.equalsIgnoreCase("reset")) {
            context.getNicknameService().setNickname(target.getUniqueId(), null);
            if (actor.equals(target)) {
                TextUtils.send(actor, "<gray>Nickname has been reset. You will now appear as your Minecraft username.</gray>");
            } else {
                TextUtils.send(actor, "<gray>Reset nickname of <dark_aqua><player></dark_aqua>.</gray>",
                        Placeholder.unparsed("player", target.getName()));
            }
            return true;
        }
        if (!actor.hasPermission("drusk.admin") && NicknameService.isImpersonating(target, sanitized)) {
            TextUtils.send(actor, "<red>You cannot set a nickname that matches another player's username.</red>");
            return false;
        }
        context.getNicknameService().setNickname(target.getUniqueId(), sanitized);
        if (actor.equals(target)) {
            TextUtils.send(actor,
                    "<gray>Nickname changed to <dark_aqua><nick></dark_aqua></gray>",
                    Placeholder.unparsed("nick", sanitized));
        } else {
            TextUtils.send(actor,
                    "<gray>Changed nickname of <dark_aqua><player></dark_aqua> to <dark_aqua><nick></dark_aqua></gray>",
                    Placeholder.unparsed("player", target.getName()),
                    Placeholder.unparsed("nick", sanitized));
        }
        return true;
    }

    private static class NickForSCmd extends DruskPlayerSubCommand {

        private final VexelArg<PlayerSelectorArgumentResolver> PLAYER_ARG;
        private final VexelArg<String> NICKNAME_ARG;

        NickForSCmd(@NotNull DruskContext context) {
            super(context, "for", "Change another player's nickname", "drusk.character.others");
            this.PLAYER_ARG = VexelArg.player("player", "Target online player");
            this.NICKNAME_ARG = VexelArg.greedyString("nickname", "New nickname (1-25 visible characters) or 'reset'");
        }

        @Override
        public @NotNull List<VexelArg<?>> getArguments() {
            return List.of(PLAYER_ARG, NICKNAME_ARG);
        }

        @Override
        public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) throws CommandSyntaxException {
            PlayerSelectorArgumentResolver resolver = requireArg(ctx, PLAYER_ARG);
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                TextUtils.send(player, "<red>Player isn't online!</red>");
                return;
            }
            String nick = requireArg(ctx, NICKNAME_ARG);
            applyNickname(context, player, resolved.getFirst(), nick);
        }
    }
}