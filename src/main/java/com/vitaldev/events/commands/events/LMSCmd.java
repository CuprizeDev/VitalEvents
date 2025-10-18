package com.vitaldev.events.commands.events;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.events.types.LMSEvent;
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

public class LMSCmd extends CommandBuilder {

    private final Events plugin;
    private final NumberFormat format = NumberFormat.getInstance();
    private final LMSEvent lmsEvent;
    private final String ADMINPERM;
    public LMSCmd(Events plugin, String command, String[] aliases, String description, String basePerm) {
        super(command, aliases, description, basePerm, "");
        this.plugin = plugin;
        lmsEvent = this.plugin.getLmsEvent();
        ADMINPERM = this.plugin.getAdminPerm();
    }

    @Override
    protected void execute(CommandSender sender, String[] args) {

        final ConfigHandler langHandler = this.plugin.getLang();

        String placeholder = "";

        if (lmsEvent.getPhase().equals(EventPhase.STARTING)) {
            placeholder = "Starting";
        }

        if (lmsEvent.getPhase().equals(EventPhase.ACTIVE)) {
            placeholder = "Active";
        }

        if (lmsEvent.getPhase().equals(EventPhase.INACTIVE)) {
            placeholder = Event.getTimeUntilNextEvent(this.plugin.getConfig().getStringList("events.schedule.lms.start-times"));
        }

        if (!CommandUtil.validateArgsLength(sender,
                args,
                1,
                langHandler.getString("messages.lms.next-lms")
                        .replace("{NEXT-LMS}", placeholder))) {
            return;
        }

        if (args[0].equalsIgnoreCase("start")) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (!(lmsEvent.getPhase() == EventPhase.INACTIVE)) {
                sender.sendMessage(langHandler.getMessage("messages.lms.already-started"));
                return;
            }

            lmsEvent.start();
        }

        if (Arrays.asList("force", "fs").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (!(lmsEvent.getPhase() == EventPhase.STARTING)) {
                sender.sendMessage(langHandler.getMessage("messages.lms.no-signups"));
                return;
            }

            if (lmsEvent.getPlayerCount() < 2) {
                sender.sendMessage(langHandler.getMessage("messages.lms.not-enough"));
                return;
            }

            lmsEvent.startActivePhase();
            lmsEvent.cancelStart();
        }

        if (Arrays.asList("stop", "end").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (lmsEvent.getPhase() == EventPhase.INACTIVE) {
                sender.sendMessage(langHandler.getMessage("messages.lms.not-active"));
                return;
            }

            sender.sendMessage(langHandler.getMessage("messages.lms.end"));
            lmsEvent.endActivePhase();
        }

        if (Arrays.asList("join", "accept").contains(args[0])) {

            if (!CommandUtil.checkPlayerOnly(sender, langHandler.getString("messages.only-players"))) {
                return;
            }

            Player player = (Player) sender;

            if (!(lmsEvent.getPhase() == EventPhase.STARTING)) {
                player.sendMessage(langHandler.getMessage("messages.lms.no-signups"));
                return;
            }

            if (lmsEvent.isParticipant(player)) {
                player.sendMessage(langHandler.getMessage("messages.lms.already-in"));
                return;
            }

            if (!new PlayerUtil(this.plugin).isInventoryClear(player)) {
                player.sendMessage(langHandler.getMessage("messages.empty-inventory"));
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lms.join"));
            lmsEvent.addPlayer(player);
            player.teleport(lmsEvent.getLobby());
            Bukkit.broadcastMessage(langHandler.getMessage("messages.lms.player-joined").replace("{PLAYER}", player.getName()));

        }

        if (Arrays.asList("leave", "deny").contains(args[0])) {

            if (!CommandUtil.checkPlayerOnly(sender, langHandler.getString("messages.only-players"))) {
                return;
            }

            Player player = (Player) sender;

            if (!(lmsEvent.getPhase() == EventPhase.STARTING)) {
                player.sendMessage(langHandler.getMessage("messages.lms.no-signups"));
                return;
            }

            if (!lmsEvent.isParticipant(player)) {
                player.sendMessage(langHandler.getMessage("messages.lms.not-in"));
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lms.leave"));
            player.teleport(lmsEvent.getLocation(player));
            lmsEvent.removePlayer(player);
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
                                .replace("{COMMAND}", "lms"))) {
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

                target.sendMessage(langHandler.getMessage("messages.flares.give-recipient").replace("{TYPE}", "LMS"));
                sender.sendMessage(langHandler.getMessage("messages.flares.give-sender")
                        .replace("{TYPE}", "LMS")
                        .replace("{PLAYER}", target.getName()));
                target.getInventory().addItem(new FlareItem(plugin, EventType.LMS).buildFlareItem(flareAmount));
            }

        }
    }
}
