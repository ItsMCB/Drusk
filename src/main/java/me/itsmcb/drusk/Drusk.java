package me.itsmcb.drusk;

import libs.dev.dejvokep.boostedyaml.spigot.SpigotSerializer;
import me.itsmcb.drusk.core.database.DruskDatabaseService;
import me.itsmcb.drusk.core.service.BackService;
import me.itsmcb.drusk.core.service.CharacterService;
import me.itsmcb.drusk.core.service.FireworkService;
import me.itsmcb.drusk.core.service.NicknameService;
import me.itsmcb.drusk.core.service.SkinCatalogService;
import me.itsmcb.drusk.core.service.SpawnService;
import me.itsmcb.drusk.core.service.TextService;
import me.itsmcb.drusk.features.character.CharacterCmd;
import me.itsmcb.drusk.features.character.CharacterListener;
import me.itsmcb.drusk.features.creative.WhatToBuildCmd;
import me.itsmcb.drusk.features.drusk.DruskCMD;
import me.itsmcb.drusk.features.firework.FireworkCmd;
import me.itsmcb.drusk.features.flyspeed.FlySpeedCmd;
import me.itsmcb.drusk.features.fun.SmiteCmd;
import me.itsmcb.drusk.features.gamemode.GamemodeCmd;
import me.itsmcb.drusk.features.gamemode.GamemodeShortcutCmd;
import me.itsmcb.drusk.features.hooked.bungeecord.connect.ConnectCMD;
import me.itsmcb.drusk.features.inventory.InventoryCmd;
import me.itsmcb.drusk.features.item.ItemCmd;
import me.itsmcb.drusk.features.logger.LoggerFeat;
import me.itsmcb.drusk.features.nickname.NicknameCmd;
import me.itsmcb.drusk.features.notify.NotifySounds;
import me.itsmcb.drusk.features.skin.SkinCMD;
import me.itsmcb.drusk.features.spawn.SpawnCMD;
import me.itsmcb.drusk.features.specialevents.SpecialEventsListener;
import me.itsmcb.drusk.features.specialitems.SpecialItemsCmd;
import me.itsmcb.drusk.features.specialitems.SpecialItemsFeat;
import me.itsmcb.drusk.features.status.StatusCMD;
import me.itsmcb.drusk.features.tab.TabFeat;
import me.itsmcb.drusk.features.talk.MsgCmd;
import me.itsmcb.drusk.features.talk.SayCmd;
import me.itsmcb.drusk.features.teleport.BackCmd;
import me.itsmcb.drusk.features.teleport.TeleportFeat;
import me.itsmcb.drusk.features.teleport.TeleportRequestManager;
import me.itsmcb.drusk.features.teleport.TopCmd;
import me.itsmcb.drusk.features.teleport.TpHereCmd;
import me.itsmcb.drusk.features.teleport.TpmCmd;
import me.itsmcb.drusk.features.teleport.tpto.TpToCmd;
import me.itsmcb.drusk.features.text.OpenTextCmd;
import me.itsmcb.drusk.features.tools.ColorsCmd;
import me.itsmcb.drusk.features.tools.CreateCenteredNPCToolCMD;
import me.itsmcb.drusk.features.tools.ToolsFeature;
import me.itsmcb.drusk.features.weext.PosCmd;
import me.itsmcb.drusk.features.weext.WCmd;
import me.itsmcb.drusk.features.weext.WorldEditMenuCmd;
import me.itsmcb.drusk.hooks.PAPI;
import me.itsmcb.vexelcore.bukkit.BukkitFeature;
import me.itsmcb.vexelcore.bukkit.VexelCoreBukkitAPI;
import me.itsmcb.vexelcore.bukkit.api.config.BukkitLocation;
import me.itsmcb.vexelcore.bukkit.api.framework.VexelCommandRegistry;
import me.itsmcb.vexelcore.bukkit.api.managers.BukkitFeatureManager;
import me.itsmcb.vexelcore.bukkit.api.managers.PermissionManager;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuManager;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import me.itsmcb.vexelcore.bukkit.api.utils.PluginUtils;
import me.itsmcb.vexelcore.common.api.config.BoostedConfig;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class Drusk extends JavaPlugin {

    private Drusk instance;
    private DruskContext context;
    private BukkitFeatureManager bukkitFeatureManager;
    private PermissionManager permissionManager;

    private BoostedConfig mainConfig;

    private DruskDatabaseService databaseService;
    private TeleportRequestManager teleportRequestManager;
    private SkinCatalogService skinCatalogService;
    private CharacterService characterService;
    private NicknameService nicknameService;
    private TextService textService;
    private BackService backService;
    private FireworkService fireworkService;
    private SpawnService spawnService;

    public DruskContext getContext() {
        return context;
    }

    public MenuManager getMenuManager() {
        return VexelCoreBukkitAPI.getMenuManager();
    }

    public BukkitFeatureManager getBukkitFeatureManager() {
        return bukkitFeatureManager;
    }

    public PermissionManager getPermissionManager() {
        return permissionManager;
    }

    public BoostedConfig getMainConfig() {
        return mainConfig;
    }

    public DruskDatabaseService getDatabaseService() {
        return databaseService;
    }

    public TeleportRequestManager getTeleportRequestManager() {
        return teleportRequestManager;
    }

    public SkinCatalogService getSkinCatalogService() {
        return skinCatalogService;
    }

    public void resetManagers() {
        BukkitLocation.stripLegacyLocationTags(new File(getDataFolder(), "config.yml"));
        mainConfig.reload();
        reloadConfig();
        // Sync remote skin catalog (ETag conditional request)
        skinCatalogService.reload();
        // Characters, skin label index, and fireworks
        characterService.reload();
        fireworkService.reload();
        // Texts
        textService.reload();
        // Features (listeners, runnables, and lifecycle triggers)
        bukkitFeatureManager.reload();
        // Refresh display names for online players
        Bukkit.getOnlinePlayers().forEach(p -> {
            nicknameService.applyDisplayName(p);
            p.updateCommands();
        });
    }

    @Override
    public void onEnable() {
        this.instance = this;
        // Migrate legacy Location serialization tags before BoostedYAML / Bukkit config loads
        BukkitLocation.stripLegacyLocationTags(new File(getDataFolder(), "config.yml"));

        // Config
        mainConfig = new BoostedConfig(getDataFolder(), "config", getResource("config.yml"), SpigotSerializer.getInstance());
        ConfigurationSerialization.registerClass(BukkitMsgBuilder.class, "BukkitMsgBuilder");

        // Set permissions
        this.permissionManager = new PermissionManager();
        permissionManager.set("admin", "drusk.admin");

        // Initialize context, embedded SQLite database, and services
        this.context = new DruskContext(this);
        this.databaseService = new DruskDatabaseService(this);
        this.teleportRequestManager = new TeleportRequestManager(this);
        this.skinCatalogService = new SkinCatalogService(this);
        context.registerService(skinCatalogService);

        this.characterService = new CharacterService(this, databaseService);
        skinCatalogService.setOnCatalogUpdated(characterService::reloadCostumeIndex);

        this.nicknameService = new NicknameService(this, characterService);
        this.textService = new TextService(this);
        this.backService = new BackService();
        this.fireworkService = new FireworkService(this, databaseService);
        this.spawnService = new SpawnService(this);

        context.registerService(VexelCoreBukkitAPI.getMenuManager());
        context.registerService(databaseService);
        context.registerService(teleportRequestManager);
        context.registerService(characterService);
        context.registerService(nicknameService);
        context.registerService(textService);
        context.registerService(backService);
        context.registerService(fireworkService);
        context.registerService(spawnService);

        // Register standalone listeners
        getServer().getPluginManager().registerEvents(new SpecialEventsListener(instance), this);
        getServer().getPluginManager().registerEvents(new NotifySounds(), this);
        getServer().getPluginManager().registerEvents(new CharacterListener(instance), this);

        // Register listener/runnable features
        this.bukkitFeatureManager = new BukkitFeatureManager();
        bukkitFeatureManager.register(new ToolsFeature(instance));
        bukkitFeatureManager.register(new SpecialItemsFeat(instance));
        bukkitFeatureManager.register(new TabFeat(instance));
        bukkitFeatureManager.register(new LoggerFeat(instance));
        bukkitFeatureManager.register(new TeleportFeat(instance));

        resetManagers();

        // Register commands via VexelCore Brigadier framework
        VexelCommandRegistry registry = new VexelCommandRegistry(context);
        registry.registerAll(
                new DruskCMD(context),
                new CharacterCmd(context),
                new WhatToBuildCmd(context),
                new FireworkCmd(context),
                new FlySpeedCmd(context),
                new SmiteCmd(context),
                new GamemodeCmd(context),
                new GamemodeShortcutCmd(context, "gmc", "Switch game mode to creative.", "drusk.gamemode.self.creative", "drusk.gamemode.other.creative", GameMode.CREATIVE),
                new GamemodeShortcutCmd(context, "gms", "Switch game mode to survival.", "drusk.gamemode.self.survival", "drusk.gamemode.other.survival", GameMode.SURVIVAL),
                new GamemodeShortcutCmd(context, "gma", "Switch game mode to adventure.", "drusk.gamemode.self.adventure", "drusk.gamemode.other.adventure", GameMode.ADVENTURE),
                new GamemodeShortcutCmd(context, "gmsp", "Switch game mode to spectator.", "drusk.gamemode.self.spectator", "drusk.gamemode.other.spectator", GameMode.SPECTATOR),
                new ConnectCMD(context),
                new InventoryCmd(context),
                new ItemCmd(context),
                new NicknameCmd(context),
                new SkinCMD(context),
                new SpawnCMD(context),
                new SpecialItemsCmd(context),
                new StatusCMD(context),
                new MsgCmd(context),
                new SayCmd(context),
                new BackCmd(context),
                new TopCmd(context),
                new TpHereCmd(context),
                new TpmCmd(context),
                new TpToCmd(context),
                new OpenTextCmd(context),
                new ColorsCmd(context),
                new CreateCenteredNPCToolCMD(context),
                new WCmd(context),
                new PosCmd(context, 1),
                new PosCmd(context, 2),
                new WorldEditMenuCmd(context)
        );

        // Register PlaceholderAPI expansion if installed
        if (PluginUtils.pluginIsLoaded("PlaceholderAPI")) {
            new PAPI(this).register();
        }
    }

    @Override
    public void onDisable() {
        if (bukkitFeatureManager != null) {
            bukkitFeatureManager.getFeatures().forEach(BukkitFeature::disable);
        }
        if (characterService != null) {
            try {
                characterService.shutdown();
            } catch (Exception e) {
                getLogger().severe("Failed to shut down CharacterService: " + e.getMessage());
            }
        }
        if (fireworkService != null) {
            try {
                fireworkService.shutdown();
            } catch (Exception e) {
                getLogger().severe("Failed to shut down FireworkService: " + e.getMessage());
            }
        }
        if (databaseService != null) {
            try {
                databaseService.shutdown();
            } catch (Exception e) {
                getLogger().severe("Failed to close Drusk database: " + e.getMessage());
            }
        }
    }
}