package me.itsmcb.drusk.core.command;

import me.itsmcb.drusk.DruskContext;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelRootCommand;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Root command base class for Drusk, defaulting to player-only execution
 * and delegating argument chains, hybrid trees, and feature-route checks
 * to {@link VexelRootCommand}.
 */
public abstract class DruskRootCommand extends VexelRootCommand<DruskContext> {

    public DruskRootCommand(@NotNull DruskContext context,
                            @NotNull String name,
                            @NotNull String description,
                            @NotNull String permission) {
        this(context, name, description, permission, true, null);
    }

    public DruskRootCommand(@NotNull DruskContext context,
                            @NotNull String name,
                            @NotNull String description,
                            @NotNull String permission,
                            boolean playerOnly) {
        this(context, name, description, permission, playerOnly, null);
    }

    public DruskRootCommand(@NotNull DruskContext context,
                            @NotNull String name,
                            @NotNull String description,
                            @NotNull String permission,
                            boolean playerOnly,
                            @Nullable String featureRoute) {
        super(context, name, description, permission, playerOnly, featureRoute);
    }
}