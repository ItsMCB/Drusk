package me.itsmcb.drusk.core.command;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelPlayerSubCommand;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class DruskPlayerSubCommand extends VexelPlayerSubCommand<DruskContext> {

    public DruskPlayerSubCommand(@NotNull DruskContext context,
                                 @NotNull String name,
                                 @NotNull String description,
                                 @NotNull String permission) {
        this(context, name, description, permission, null);
    }

    public DruskPlayerSubCommand(@NotNull DruskContext context,
                                 @NotNull String name,
                                 @NotNull String description,
                                 @NotNull String permission,
                                 @Nullable String featureRoute) {
        super(context, name, description, permission, featureRoute);
    }
}