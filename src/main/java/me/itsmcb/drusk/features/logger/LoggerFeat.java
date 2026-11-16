package me.itsmcb.drusk.features.logger;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.BukkitFeature;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;

public class LoggerFeat extends BukkitFeature {

    private final Drusk instance;
    private final EventsForLogging eventsForLogging;
    private JDA jda;

    public LoggerFeat(Drusk instance) {
        super("Discord Event Logger", "Log information to Discord.", "logging", instance);
        this.instance = instance;
        this.eventsForLogging = new EventsForLogging(instance);
        registerListener(eventsForLogging);
    }

    @Override
    public void enablePreLoadTriggers() {
        String channelID = instance.getMainConfig().get().getString("logging.channel-id");
        String token = instance.getMainConfig().get().getString("logging.token");
        if (channelID == null || channelID.isEmpty() || token == null || token.isEmpty()) {
            instance.getLogger().warning("Channel ID and token must be provided for Discord logger to work!");
            return;
        }
        try {
            jda = JDABuilder.createDefault(token).enableIntents(GatewayIntent.MESSAGE_CONTENT).build();
            eventsForLogging.update(jda, channelID);
        } catch (Exception e) {
            instance.getLogger().warning("The Discord bot couldn't be loaded! Error: " + e.getMessage());
        }
    }

    @Override
    public void disableTriggers() {
        eventsForLogging.clear();
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }
    }
}