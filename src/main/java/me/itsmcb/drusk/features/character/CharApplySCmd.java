package me.itsmcb.drusk.features.character;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskPlayerSubCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CharApplySCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> NAME_ARG;

    public CharApplySCmd(@NotNull DruskContext context) {
        super(context, "apply", "Equip a saved or community character by name", "drusk.character");
        this.NAME_ARG = VexelArg.builder("name", StringArgumentType.greedyString(), String.class, "Character name")
                .suggestsContextual(ctx -> {
                    List<String> names = new ArrayList<>();
                    if (ctx.getSource().getExecutor() instanceof Player player) {
                        context.getCharacterService().getCharactersByCreator(player.getUniqueId())
                                .forEach(c -> names.add(c.getName()));
                    }
                    context.getCharacterService().getCommunityCharacters()
                            .forEach(c -> {
                                if (!names.contains(c.getName())) {
                                    names.add(c.getName());
                                }
                            });
                    return names;
                })
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(NAME_ARG);
    }

    @Override
    public void execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Player player) {
        String name = requireArg(ctx, NAME_ARG);
        Optional<Character> found = context.getCharacterService().findAccessibleByName(player.getUniqueId(), name);
        if (found.isEmpty()) {
            TextUtils.send(player, "<red>No accessible character found with name <white><name></white>.</red>",
                    Placeholder.unparsed("name", name));
            return;
        }
        CharacterCmd.equipCharacter(context, player, found.get());
    }
}