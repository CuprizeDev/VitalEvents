package com.vitaldev.events.database;

import com.vitaldev.vitallibs.database.JSONBuilder;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class Database extends JSONBuilder {

    private Map<String, Integer> defaultValues;

    public Database(JavaPlugin plugin, String fileName) {
        super(plugin, new File(plugin.getDataFolder(), fileName));
        defaultValues = new HashMap<>();
        setupDefaultData();
    }

    @Override
    protected void setupDefaultData() {
        defaultValues.put("koth", 0);
        defaultValues.put("lms", 0);
        defaultValues.put("lts", 0);
        defaultValues.put("dtc", 0);
    }

    public Map<String, Integer> getDefaultValues() {
        return defaultValues;
    }
}
