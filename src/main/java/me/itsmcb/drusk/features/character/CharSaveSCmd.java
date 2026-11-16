package me.itsmcb.drusk.features.character;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CharSaveSCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> NAME_ARG;
    private final VexelArg<String> DESCRIPTION_ARG;

    public CharSaveSCmd(@NotNull DruskContext context) {
        super(context, "save", "Save your current skin and nickname as a character", "drusk.character");
        this.NAME_ARG = VexelArg.string("name", "Character name (quote if it has spaces)");
        this.DESCRIPTION_ARG = VexelArg.builder("description", StringArgumentType.greedyString(), String.class, "Optional description")
                .optional()
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NAME_ARG, DESCRIPTION_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String rawName = requireArg(ctx, NAME_ARG);
        String sanitizedName = NicknameService.sanitizeForPermissions(player, rawName);
        if (!NicknameService.isValidNickname(sanitizedName)) {
            TextUtils.send(player, "<red>Character name must be between 1 and 25 visible characters!</red>");
            return;
        }
        String description = optionalArg(ctx, DESCRIPTION_ARG);
        CharacterCmd.saveCurrentAsCharacter(context, player, sanitizedName, description, false, null);
    }
}