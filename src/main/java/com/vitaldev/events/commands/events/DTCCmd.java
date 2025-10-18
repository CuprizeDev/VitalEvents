package com.vitaldev.events.commands.events;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;

import com.vitaldev.events.events.EventType;
import com.vitaldev.events.events.types.DTCEvent;
import com.vitaldev.events.items.FlareItem;
import com.vitaldev.vitallibs.commands.CommandBuilder;
import com.vitaldev.vitallibs.commands.CommandUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.text.NumberFormat;
import java.util.Arrays;

public class DTCCmd extends CommandBuilder {

    private final Events plugin;
    private final NumberFormat format = NumberFormat.getInstance();
    private final DTCEvent dtcEvent;
    private final String ADMINPERM;
    public DTCCmd(Events plugin, String command, String[] aliases, String description, String basePerm) {
        super(command, aliases, description, basePerm, "");
        this.plugin = plugin;
        dtcEvent = this.plugin.getDtcEvent();
        ADMINPERM = this.plugin.getAdminPerm();
    }

    @Override
    protected void execute(CommandSender sender, String[] args) {

        final ConfigHandler langHandler = this.plugin.getLang();

        String placeholder;

        if (dtcEvent.getPhase().equals(EventPhase.ACTIVE)) {
            placeholder = "Active";
        } else {
            placeholder =  Event.getTimeUntilNextEvent(this.plugin.getConfig().getStringList("events.schedule.dtc.start-times"));
        }

        if (!CommandUtil.validateArgsLength(sender,
                args,
                1,
                langHandler.getString("messages.dtc.next-dtc")
                        .replace("{NEXT-DTC}", placeholder))) {
            return;
        }

        if (args[0].equalsIgnoreCase("start")) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (dtcEvent.getPhase() != EventPhase.INACTIVE) {
                sender.sendMessage(langHandler.getMessage("messages.dtc.already-started"));
                return;
            }

            dtcEvent.start();
        }

        if (Arrays.asList("stop", "end").contains(args[0])) {

            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (dtcEvent.getPhase() == EventPhase.INACTIVE) {
                sender.sendMessage(langHandler.getMessage("messages.dtc.not-active"));
                return;
            }

            sender.sendMessage(langHandler.getMessage("messages.dtc.end"));
            dtcEvent.endActivePhase(null);
        }

        if (args[0].equalsIgnoreCase("flare")) {


            if (!CommandUtil.checkPermission(sender,
                    ADMINPERM,
                    langHandler.getString("messages.no-permission"))) {
                return;
            }

            if (!CommandUtil.validateArgsLength(sender,
                    args,
                    2,
                    langHandler.getString("messages.invalid-sub-args")
                            .replace("{COMMAND}", "dtc").replace("{ARGS}", "flare give <player>"))) {
                return;
            }

            if (Arrays.asList("give", "add").contains(args[1])) {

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

                target.sendMessage(langHandler.getMessage("messages.flares.give-recipient").replace("{TYPE}", "DTC"));
                sender.sendMessage(langHandler.getMessage("messages.flares.give-sender")
                                .replace("{TYPE}", "DTC")
                        .replace("{PLAYER}", target.getName()));
                target.getInventory().addItem(new FlareItem(plugin, EventType.DTC).buildFlareItem(flareAmount));
            }
        }
    }
}
