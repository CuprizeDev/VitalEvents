package com.vitaldev.events.hooks;

import com.vitaldev.events.Events;
import github.scarsz.discordsrv.DiscordSRV;
import github.scarsz.discordsrv.dependencies.jda.api.EmbedBuilder;
import github.scarsz.discordsrv.dependencies.jda.api.entities.TextChannel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class DiscordSRVHook {

    private Events plugin;
    private static boolean isEnabled;

    public DiscordSRVHook(Events plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void initiateDiscordSRV() {
        isEnabled = plugin.getServer().getPluginManager().isPluginEnabled("DiscordSRV");
    }

    public static void sendEmbed(String channel, EmbedBuilder embedBuilder) {
        TextChannel textChannel = DiscordSRV.getPlugin().getDestinationTextChannelForGameChannelName(channel);
        textChannel.sendMessageEmbeds(embedBuilder.build()).queue();
    }


    public static void sendEventAlert(String channel, Player player, String type) {

        EmbedBuilder embedBuilder = new EmbedBuilder();
        embedBuilder.setTitle("Event Alert");

        if (type.equalsIgnoreCase("failed")) {
            embedBuilder.setDescription("**" + player.getName() + "** has failed a captcha!");
            embedBuilder.setColor(0xfc0303);
        }

        if (type.equalsIgnoreCase("completed")) {
            embedBuilder.setDescription("**" + player.getName() + "** has completed a captcha!");
            embedBuilder.setColor(0x08fa00);
        }

        if (type.equalsIgnoreCase("received")) {
            embedBuilder.setDescription("**" + player.getName() + "** has received a captcha!");
            embedBuilder.setColor(0xfff370);
        }
        embedBuilder.addField("**Information**" , "Type: ", false);
        embedBuilder.addField("**Ping** | TPS", "", false);
        sendEmbed(channel, embedBuilder);
    }

}
