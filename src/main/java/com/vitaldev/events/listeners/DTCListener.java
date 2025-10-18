package com.vitaldev.events.listeners;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.types.DTCEvent;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class DTCListener implements Listener {

    private final Events plugin;
    private final DTCEvent dtcEvent;
    private final ConfigHandler langHandler;
    private final ConfigHandler dtcFile;
    public DTCListener(Events plugin, DTCEvent dtcEvent) {
        this.plugin = plugin;
        this.langHandler = this.plugin.getLang();
        this.dtcEvent = dtcEvent;
        this.dtcFile = this.plugin.getDtcFile();
    }

    @EventHandler
    public void onDTCBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();

        if (dtcEvent.getPhase() != EventPhase.ACTIVE) {
            return;
        }

        if (!dtcEvent.isCore(event.getBlock().getLocation())) {
            return;
        }

        if (dtcEvent.getCoreDurability() <= 1) {
            dtcEvent.endActivePhase(player);
        } else {
            dtcEvent.removeDurability(1);
            player.sendMessage(langHandler.getMessage("messages.dtc.durability-left")
                    .replace("{DURABILITY}", String.valueOf(dtcEvent.getCoreDurability())));
            dtcEvent.updatePhase();
            dtcEvent.checkEffect();
            dtcEvent.updateHologram();
            event.setCancelled(true);
        }
    }
}
