package com.vitaldev.events.listeners;

import com.vitaldev.events.Events;
import org.bukkit.event.Listener;

public class ConquestListener implements Listener {

    public Events plugin;
    public ConquestListener(Events plugin) {
        this.plugin = plugin;
    }

}
