package com.vitaldev.events.commands.events;

import com.massivecraft.factions.FPlayers;
import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.events.types.LTSEvent;
import com.vitaldev.events.items.FlareItem;
import com.vitaldev.vitallibs.commands.CommandBuilder;
import com.vitaldev.vitallibs.commands.CommandUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.text.NumberFormat;
import java.util.Arrays;

public class LTSCmd extends CommandBuilder {

    private final Events plugin;
    private final NumberFormat format = NumberFormat.getInstance();
    private final LTSEvent ltsEvent;
    private final String ADMINPERM;
    public LTSCmd(Events plugin, String command, String[] aliases, String description, String basePerm) {
        super(command, aliases, description, basePerm, "");
        this.plugin = plugin;
        ltsEvent = this.plugin.getLtsEvent();
        ADMINPERM = this.plugin.getAdminPerm();
  }

    @Override
    protected void execute(CommandSender sender, String[] args) {

        final ConfigHandler langHandler = this.plugin.getLang();

        String placeholder = "";

        if (ltsEvent.getPhase().equals(EventPhase.STARTING)) {
            placeholder = "Starting";
        }

        if (ltsEvent.getPhase().equals(EventPhase.ACTIVE)) {
            placeholder = "Active";
        }

        if (ltsEvent.getPhase().equals(EventPhase.INACTIVE)) {
            placeholder = Event.getTimeUntilNextEvent(this.plugin.getConfig().getStringList("events.schedule.lts.start-times"));
        }

        if (!CommandUtil.validateArgsLength(sender,
                args,
                1,
                langHandler.getString("messages.lts.next-lts")
                        .replace("{NEXT-LTS}", placeholder))) {
            return;
        }

        if (args[0].equalsIgnoreCase("start")) {


            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (ltsEvent.getPhase() != EventPhase.INACTIVE) {
                sender.sendMessage(langHandler.getMessage("messages.lts.already-started"));
                return;
            }

            ltsEvent.start();
        }

        if (Arrays.asList("force", "fs").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (!(ltsEvent.getPhase() == EventPhase.STARTING)) {
                sender.sendMessage(langHandler.getMessage("messages.lts.no-signups"));
                return;
            }

            if (ltsEvent.getFactionCount() < 2) {
                sender.sendMessage(langHandler.getMessage("messages.lts.not-enough"));
                return;
            }

            ltsEvent.startActivePhase();
            ltsEvent.cancelStart();
        }

        if (Arrays.asList("stop", "end").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (ltsEvent.getPhase() == EventPhase.INACTIVE) {
                sender.sendMessage(langHandler.getMessage("messages.lts.not-active"));
                return;
            }

            sender.sendMessage(langHandler.getMessage("messages.lts.end"));
            ltsEvent.endActivePhase();
        }

        if (Arrays.asList("join", "accept").contains(args[0])) {

            if (!CommandUtil.checkPlayerOnly(sender, langHandler.getString("messages.only-players"))) {
                return;
            }

            Player player = (Player) sender;

            if (!(ltsEvent.getPhase() == EventPhase.STARTING)) {
                player.sendMessage(langHandler.getMessage("messages.lts.no-signups"));
                return;
            }

            if (ltsEvent.isParticipant(player)) {
                player.sendMessage(langHandler.getMessage("messages.lts.already-in"));
                return;
            }

            if (FPlayers.getInstance().getByPlayer(player).getFaction().isWilderness()) {
                player.sendMessage(langHandler.getMessage("messages.lts.no-faction"));
                return;
            }

            if (!new PlayerUtil(this.plugin).isInventoryClear(player)) {
                player.sendMessage(langHandler.getMessage("messages.empty-inventory"));
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lts.join"));
            ltsEvent.addPlayer(player);
            player.teleport(ltsEvent.getLobby());
            Bukkit.broadcastMessage(langHandler.getMessage("messages.lts.player-joined").replace("{PLAYER}", player.getName()));

        }

        if (Arrays.asList("leave", "deny").contains(args[0])) {

            if (!CommandUtil.checkPlayerOnly(sender, langHandler.getString("messages.only-players"))) {
                return;
            }

            Player player = (Player) sender;

            if (!(ltsEvent.getPhase() == EventPhase.STARTING)) {
                player.sendMessage(langHandler.getMessage("messages.lts.no-signups"));
                return;
            }

            if (!ltsEvent.isParticipant(player)) {
                player.sendMessage(langHandler.getMessage("messages.lts.not-in"));
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lts.leave"));
            player.teleport(ltsEvent.getLocation(player));
            ltsEvent.removePlayer(player);
            Bukkit.broadcastMessage(langHandler.getMessage("messages.lms.player-left").replace("{PLAYER}", player.getName()));
        }

        if (Arrays.asList("flares", "flare").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (Arrays.asList("give", "add").contains(args[1])) {
                if (!CommandUtil.validateArgsLength(sender,
                        args,
                        3,
                        langHandler.getString("messages.invalid-args")
                                .replace("{ARGS}", "flare give <player> <amount>")
                                .replace("{COMMAND}", "lts"))) {
                    return;
                }

                Player target = CommandUtil.getValidPlayerArgument(sender,
                        args,
                        2,
                        langHandler.getString("messages.offline-player"));

                if (target == null) return;

                int flareAmount = CommandUtil.parseIntArg(sender,
                        args,
                        3,
                        1,
                        langHandler.getString("messages.invalid-number"));

                if (flareAmount == 0) return;

                target.sendMessage(langHandler.getMessage("messages.flares.give-recipient").replace("{TYPE}", "LTS"));
                sender.sendMessage(langHandler.getMessage("messages.flares.give-sender")
                        .replace("{TYPE}", "LTS")
                        .replace("{PLAYER}", target.getName()));
                target.getInventory().addItem(new FlareItem(plugin, EventType.LTS).buildFlareItem(flareAmount));
            }
        }
    }
}

