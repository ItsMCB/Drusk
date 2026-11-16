package me.itsmcb.drusk.features.text;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.itsmcb.drusk.DruskContext;
import me.itsmcb.drusk.core.command.DruskRootCommand;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelArg;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandPath;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class OpenTextCmd extends DruskRootCommand {

    private final VexelArg<String> FILE_ARG;

    public OpenTextCmd(@NotNull DruskContext context) {
        super(context, "opentext", "Open a server text as a book", "drusk.book.open", true);
        this.FILE_ARG = VexelArg.builder("file", StringArgumentType.word(), String.class, "Text file name")
                .suggests(() -> context.getTextService().getTexts())
                .build();
    }

    @Override
    public @NotNull List<VexelArg<?>> getArguments() {
        return List.of(FILE_ARG);
    }

    @Override
    protected void executeAsPlayer(@NotNull CommandContext<CommandSourceStack> ctx,
                                   @NotNull Player player,
                                   @NotNull VexelCommandPath path) {
        String requested = requireArg(ctx, FILE_ARG);
        String matched = context.getTextService().findMatchingText(requested);
        if (matched == null) {
            TextUtils.send(player, "<red>Text could not be found!</red>");
            return;
        }

        List<List<BukkitMsgBuilder>> sections = context.getTextService().loadSections(matched);
        if (sections.isEmpty()) {
            TextUtils.send(player, "<red>This text file has no readable sections.</red>");
            return;
        }

        // Parse placeholders if PAPI is installed
        List<List<BukkitMsgBuilder>> finalSections = sections.stream()
                .map(s -> s.stream()
                        .map(ss -> new BukkitMsgBuilder(ChatUtils.applyPlaceholders(player, ss.getMessageText())))
                        .toList())
                .toList();

        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta bookMeta = (BookMeta) book.getItemMeta();

        // Must set title and author to avoid "invalid book tag" error
        bookMeta.title(new BukkitMsgBuilder("Book").get());
        bookMeta.author(new BukkitMsgBuilder("Server").get());

        finalSections.forEach(section -> {
            AtomicReference<TextComponent> textComponent = new AtomicReference<>(Component.text(""));
            section.forEach(component -> textComponent.set(textComponent.get().append(component.get())));
            bookMeta.addPages(textComponent.get());
        });

        book.setItemMeta(bookMeta);
        player.openBook(book);
    }
}