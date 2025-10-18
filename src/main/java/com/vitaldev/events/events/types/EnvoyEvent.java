package com.vitaldev.events.events.types;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.listeners.LTSListener;
import com.vitaldev.events.util.EventUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;

public class EnvoyEvent extends Event {

    private final Events plugin;
    private LTSListener listener;
    private final EventUtil eventUtil;
    private final ConfigHandler dtcFile;
    private final ConfigHandler langHandler;


    private final Map<Location, String> envoyLocations = new HashMap<>();

    public EnvoyEvent(Events plugin) {
        super(EventType.LTS, plugin);
        this.plugin = plugin;
        this.dtcFile = plugin.getLtsFile();
        this.langHandler = plugin.getLang();

        this.eventUtil = new EventUtil(plugin, this);
    }

    @Override
    public void start() {
        startActivePhase();
    }

    @Override
    public void end() {

    }

    public void startActivePhase() {

    }

    public void endActivePhase() {

        end();
    }
}