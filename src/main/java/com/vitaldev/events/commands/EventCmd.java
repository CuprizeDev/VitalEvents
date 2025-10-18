package com.vitaldev.events.commands;

import com.vitaldev.events.Events;
import com.vitaldev.vitallibs.commands.CommandBuilder;
import com.vitaldev.vitallibs.commands.CommandUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import org.bukkit.command.CommandSender;

public class EventCmd extends CommandBuilder {

    private final Events plugin;

    public EventCmd(Events plugin, String command, String[] aliases, String description, String basePerm) {
        super(command, aliases, description, basePerm, "");
        this.plugin = plugin;
    }

    @Override
    protected void execute(CommandSender sender, String[] args) {
        final ConfigHandler langHandler = this.plugin.getLang();

        if (!CommandUtil.checkPermission(sender,
                "events.admin.*",
                langHandler.getString("messages.no-permission"))) {
            return;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(langHandler.getMessage("messages.reload"));
            plugin.reload();
        }
    }
}
