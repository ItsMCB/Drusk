package me.itsmcb.drusk.core.command;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelSenderSubCommand;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class DruskSenderSubCommand extends VexelSenderSubCommand<DruskContext> {

    public DruskSenderSubCommand(@NotNull DruskContext context,
                                 @NotNull String name,
                                 @NotNull String description,
                                 @NotNull String permission) {
        this(context, name, description, permission, null);
    }

    public DruskSenderSubCommand(@NotNull DruskContext context,
                                 @NotNull String name,
                                 @NotNull String description,
                                 @NotNull String permission,
                                 @Nullable String featureRoute) {
        super(context, name, description, permission, featureRoute);
    }
}