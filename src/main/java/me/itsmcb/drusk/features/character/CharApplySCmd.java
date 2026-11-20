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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class CharApplySCmd extends DruskPlayerSubCommand {

    private final VexelArg<String> NAME_ARG;

    public CharApplySCmd(@NotNull DruskContext context) {
        super(context, "apply", "Equip a saved or community character by name", "drusk.character");
        this.NAME_ARG = VexelArg.builder("name", StringArgumentType.greedyString(), String.class, "Character name")
                .suggestsContextual(ctx -> {
                    Set<String> names = new LinkedHashSet<>();
                    if (ctx.getSource().getExecutor() instanceof Player player) {
                        context.getCharacterService().getCharactersByCreator(player.getUniqueId())
                                .forEach(c -> names.add(c.getPlainName()));
                    }
                    context.getCharacterService().getCommunityCharacters()
                            .forEach(c -> names.add(c.getPlainName()));
                    return List.copyOf(names);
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
        context.getCharacterService().equipCharacter(player, found.get());
    }
}