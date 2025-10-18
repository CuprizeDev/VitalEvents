package com.vitaldev.events.hooks;

import com.vitaldev.events.Events;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import io.lumine.mythic.bukkit.BukkitAdapter;
import io.lumine.mythic.bukkit.MythicBukkit;
import org.bukkit.Location;

public class MythicMobsHook {

    private final Events plugin;
    private static boolean isEnabled;

    public MythicMobsHook(Events plugin) {
        this.plugin = plugin;
    }

    public void initiateMythicMobs() {
        isEnabled = plugin.getServer().getPluginManager().isPluginEnabled("MythicMobs");
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void spawnMythicMob(Location location, String type) {

        if (!isEnabled()) {
            ConsoleUtil.sendMessage("  &f| Detected MythicMob spawn while MythicMobs is disabled!");
            return;
        }

        MythicBukkit.inst().getMobManager().getMythicMob(type).ifPresent(mob -> mob.spawn(BukkitAdapter.adapt(location), 1));
    }
}
