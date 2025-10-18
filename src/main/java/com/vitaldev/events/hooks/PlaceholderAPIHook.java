package com.vitaldev.events.hooks;

import com.vitaldev.events.Events;

public class PlaceholderAPIHook {

    private final Events plugin;
    private static boolean isEnabled;

    public PlaceholderAPIHook(Events plugin) {
        this.plugin = plugin;
    }

    public void initiatePlaceholderAPI() {
        isEnabled = plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    public boolean isEnabled() {
        return isEnabled;
    }

}
