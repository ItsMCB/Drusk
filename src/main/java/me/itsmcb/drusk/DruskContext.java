package me.itsmcb.drusk;

import me.itsmcb.drusk.core.service.BackService;
import me.itsmcb.drusk.core.service.CharacterService;
import me.itsmcb.drusk.core.service.FireworkService;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.drusk.core.service.SpawnService;
import me.itsmcb.drusk.core.service.TextService;
import me.itsmcb.drusk.features.teleport.TeleportRequestManager;
import me.itsmcb.vexelcore.bukkit.api.framework.AbstractVexelContext;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuManager;
import me.itsmcb.vexelcore.common.api.config.BoostedConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DruskContext extends AbstractVexelContext {

    private final Drusk drusk;

    public DruskContext(@NotNull Drusk plugin) {
        super(plugin);
        this.drusk = plugin;
    }

    public @NotNull Drusk getDrusk() {
        return drusk;
    }

    public @NotNull BoostedConfig getMainConfig() {
        return drusk.getMainConfig();
    }

    public @NotNull BoostedConfig getCostumes() {
        return drusk.getCostumes();
    }

    public @NotNull BoostedConfig getFireworks() {
        return drusk.getFireworks();
    }

    public @NotNull BoostedConfig getCharacters() {
        return drusk.getCharacters();
    }

    public boolean isFeatureEnabled(@Nullable String configRoute) {
        if (configRoute == null || configRoute.isBlank()) {
            return true;
        }
        return drusk.getMainConfig().get().getBoolean(configRoute + ".enabled", false);
    }

    public @NotNull MenuManager getMenuManager() {
        return requireService(MenuManager.class);
    }

    public @NotNull TeleportRequestManager getTeleportRequestManager() {
        return requireService(TeleportRequestManager.class);
    }

    public @NotNull NicknameService getNicknameService() {
        return requireService(NicknameService.class);
    }

    public @NotNull CharacterService getCharacterService() {
        return requireService(CharacterService.class);
    }

    public @NotNull TextService getTextService() {
        return requireService(TextService.class);
    }

    public @NotNull BackService getBackService() {
        return requireService(BackService.class);
    }

    public @NotNull FireworkService getFireworkService() {
        return requireService(FireworkService.class);
    }

    public @NotNull SpawnService getSpawnService() {
        return requireService(SpawnService.class);
    }
}