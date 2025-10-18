package com.vitaldev.events.listeners;

import com.vitaldev.events.Events;
import org.bukkit.event.Listener;

public class EnvoyListener implements Listener {

    public Events plugin;
    public EnvoyListener(Events plugin) {
        this.plugin = plugin;
    }

}
