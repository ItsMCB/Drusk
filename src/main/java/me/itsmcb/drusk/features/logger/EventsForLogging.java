package me.itsmcb.drusk.features.logger;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.itsmcb.drusk.Drusk;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class EventsForLogging implements Listener {

    private final Drusk instance;
    private volatile JDA jda;
    private volatile String channelID;

    public EventsForLogging(Drusk instance, JDA jda, String channelID) {
        this.instance = instance;
        this.jda = jda;
        this.channelID = channelID;
    }

    public EventsForLogging(Drusk instance) {
        this.instance = instance;
    }

    public void update(JDA jda, String channelID) {
        this.jda = jda;
        this.channelID = channelID;
    }

    public void clear() {
        this.jda = null;
        this.channelID = null;
    }

    public MessageChannel getChannel() {
        if (jda == null || channelID == null || channelID.isEmpty()) {
            return null;
        }
        return jda.getChannelById(MessageChannel.class, channelID);
    }

    public String getAvatarIcon(Player player) {
        return "https://minotar.net/helm/" + player.getUniqueId() + "/64.png";
    }

    private void sendEmbed(EmbedBuilder eb) {
        MessageChannel channel = getChannel();
        if (channel != null) {
            channel.sendMessageEmbeds(eb.build()).queue();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void login(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        String name = p.getName();
        EmbedBuilder eb = new EmbedBuilder();
        eb.setAuthor("[+] " + name, "https://libregalaxy.org/mcprofile/" + name, getAvatarIcon(p));
        sendEmbed(eb);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void logout(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        String name = p.getName();
        EmbedBuilder eb = new EmbedBuilder();
        eb.setAuthor("[-] " + name, "https://libregalaxy.org/mcprofile/" + name, getAvatarIcon(p));
        sendEmbed(eb);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void chat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        String name = p.getName();
        EmbedBuilder eb = new EmbedBuilder();
        eb.setAuthor(name, "https://libregalaxy.org/mcprofile/" + name, getAvatarIcon(p));
        eb.setDescription(PlainTextComponentSerializer.plainText().serialize(e.message()));
        sendEmbed(eb);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void command(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        String name = p.getName();
        EmbedBuilder eb = new EmbedBuilder();
        eb.setAuthor(name, "https://libregalaxy.org/mcprofile/" + name, getAvatarIcon(p));
        eb.setDescription(e.getMessage());
        sendEmbed(eb);
    }
}