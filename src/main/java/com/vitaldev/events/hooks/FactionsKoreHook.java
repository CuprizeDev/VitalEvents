package com.vitaldev.events.hooks;

import com.vitaldev.events.Events;

public class FactionsKoreHook {

    private final Events plugin;
    private static boolean isEnabled;

    public FactionsKoreHook(Events plugin) {
        this.plugin = plugin;
    }

    public void initiateFactionsKore() {
        isEnabled = plugin.getServer().getPluginManager().isPluginEnabled("FactionsKore");
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public int getNextKOTHTime() {

        return 0;
    }
}
