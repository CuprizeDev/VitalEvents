package com.vitaldev.events;

import com.vitaldev.events.commands.EventCmd;
import com.vitaldev.events.commands.events.DTCCmd;
import com.vitaldev.events.commands.events.LMSCmd;
import com.vitaldev.events.commands.events.LTSCmd;
import com.vitaldev.events.database.Database;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.types.DTCEvent;
import com.vitaldev.events.events.types.LMSEvent;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.events.types.LTSEvent;
import com.vitaldev.events.hooks.*;
import com.vitaldev.events.listeners.FlareListener;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.database.JSONHandler;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import com.vitaldev.vitallibs.util.FileUtil;
import dev.respark.licensegate.LicenseGate;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public final class Events extends JavaPlugin {

    private final FileUtil fileUtil = new FileUtil();
    private ConfigHandler lang;
    private ConfigHandler lmsFile;
    private ConfigHandler ltsFile;
    private ConfigHandler dtcFile;
    private static final String ADMINPERM = "events.admin";
    private LMSEvent lmsEvent;
    private LTSEvent ltsEvent;
    private DTCEvent dtcEvent;
    private Database database;
    private JSONHandler databaseHandler;


    @Override
    public void onEnable() {

        database = new Database(this, "data/data.json");

        databaseHandler = new JSONHandler(this, database, database.getDefaultValues());

        initiateLib();
        initiateFiles();
        initiateLicense();
        initiateData();

        lmsEvent = new LMSEvent(this);
        ltsEvent = new LTSEvent(this);
        dtcEvent = new DTCEvent(this);

        initiateCommands();
        initiateListeners();
        initiateSaveTask();

        new AdvancedEnchantsHook(this).initiateAdvancedEnchants();
        new FactionsKoreHook(this).initiateFactionsKore();
        new MythicMobsHook(this).initiateMythicMobs();
        new PlaceholderAPIHook(this).initiatePlaceholderAPI();
        new DiscordSRVHook(this).initiateDiscordSRV();


        initiateEventSchedule();
    }

    @Override
    public void onDisable() {
        dtcEvent.end();
        dtcEvent.removeHologram();
        ltsEvent.end();
        lmsEvent.end();
        saveData();
    }

    private void initiateLib() {
        if (getServer().getPluginManager().isPluginEnabled("VitalLibs")) {
            ConsoleUtil.sendMessage("  &f|");
            ConsoleUtil.sendMessage("  &f| VitalEvents - Successfully detected VitalLibs");
            ConsoleUtil.sendMessage("  &f|");
        } else {
            ConsoleUtil.sendMessage("  &f|");
            ConsoleUtil.sendMessage("  &f| VitalEvents - Failed to detected VitalLibs");
            ConsoleUtil.sendMessage("  &f| Vital Development - https://discord.gg/eqyXAH7T2k");
            ConsoleUtil.sendMessage("  &f|");
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void initiateLicense() {
        if (new LicenseGate("a1d82")
                .verify(fileUtil.getTextFromFile(this, "license").trim(), "vitalevents")
                .isValid()) {
            ConsoleUtil.sendMessage("  &f|");
            ConsoleUtil.sendMessage("  &f| VitalEvents - Successfully verified license!");
            ConsoleUtil.sendMessage("  &f| Version - 1.0.0");
            ConsoleUtil.sendMessage("  &f| Vital Development - https://discord.gg/eqyXAH7T2k");
            ConsoleUtil.sendMessage("  &f|");
        } else {
            ConsoleUtil.sendMessage("  &f|");
            ConsoleUtil.sendMessage("  &f| VitalEvents - Failed to verify license!");
            ConsoleUtil.sendMessage("  &f| Need your license? Join the discord below!");
            ConsoleUtil.sendMessage("  &f| Vital Development - https://discord.gg/eqyXAH7T2k");
            ConsoleUtil.sendMessage("  &f|");
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void initiateCommands() {
        new LMSCmd(this,
                "lms",
                new String[]{"lastmanstanding"},
                "Main command for LMS event",
                "events.lms");
        new LTSCmd(this,
                "lts",
                new String[]{"lastteamstanding"},
                "Main command for LTS event",
                "events.lts");
        new DTCCmd(this,
                "dtc",
                new String[]{"destroythecore"},
                "Main command for DTC event",
                "events.dtc");
        new EventCmd(this,
                "event",
                new String[]{"events"},
                "Main command for events",
                "events.admin.*");
    }

    public void reload() {

        lang = new ConfigHandler(this, fileUtil.getYmlFile(this, "lang.yml"));
        lmsFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/lms.yml"));
        ltsFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/lts.yml"));
        dtcFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/dtc.yml"));
        reloadConfig();

    }

    private void initiateFiles() {
        fileUtil.createTxtFile(this, "license");
        fileUtil.createYmlFile(this, "lang.yml");
        fileUtil.createFolder(this, "events");
        fileUtil.createYmlFile(this, "events/lms.yml");
        fileUtil.createYmlFile(this, "events/lts.yml");
        fileUtil.createYmlFile(this, "events/dtc.yml");

        lang = new ConfigHandler(this, fileUtil.getYmlFile(this, "lang.yml"));
        lmsFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/lms.yml"));
        ltsFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/lts.yml"));
        dtcFile = new ConfigHandler(this, fileUtil.getYmlFile(this, "events/dtc.yml"));

        getConfig().options().copyDefaults();
        saveDefaultConfig();
    }

    private void initiateData() {
        for (Map.Entry<UUID, Integer> entry : getDatabaseHandler().getAllPlayerValues("koth").entrySet()) {
            UUID uuid = entry.getKey();
            Integer value = entry.getValue();
            databaseHandler.setValue(uuid, "koth", value);
        }
        for (Map.Entry<UUID, Integer> entry : getDatabaseHandler().getAllPlayerValues("lms").entrySet()) {
            UUID uuid = entry.getKey();
            Integer value = entry.getValue();
            databaseHandler.setValue(uuid, "lms", value);        }
        for (Map.Entry<UUID, Integer> entry : getDatabaseHandler().getAllPlayerValues("dtc").entrySet()) {
            UUID uuid = entry.getKey();
            Integer value = entry.getValue();
            databaseHandler.setValue(uuid, "dtc", value);
        }
        for (Map.Entry<UUID, Integer> entry : getDatabaseHandler().getAllPlayerValues("lts").entrySet()) {
            UUID uuid = entry.getKey();
            Integer value = entry.getValue();
            databaseHandler.setValue(uuid, "lts", value);
        }
    }

    private void saveData() {
        getDatabaseHandler().saveAll();
    }

    private void initiateSaveTask() {
        JavaPlugin plugin = this;
        new BukkitRunnable() {
            @Override
            public void run() {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {

                    saveData();

                    for (Player player : Bukkit.getOnlinePlayers()) {
                        getDatabaseHandler().savePlayer(player);
                    }
                });
            }
        }.runTaskTimer(plugin, 0L, (60*5) * 20L);
    }

    private void initiateListeners() {
        Bukkit.getPluginManager().registerEvents(new FlareListener(this), this);
    }

    private void initiateEventSchedule() {

        new BukkitRunnable() {
            @Override
            public void run() {
                ZoneId timezone = ZoneId.of(Objects.requireNonNull(getConfig().getString("events.timezone")));
                String currentTime = ZonedDateTime.now(timezone).format(DateTimeFormatter.ofPattern("HH:mm"));

                Map<String, List<String>> startTimes = getStartTimes();
                for (Map.Entry<String, List<String>> entry : startTimes.entrySet()) {
                    String eventName = entry.getKey();
                    List<String> times = entry.getValue();

                    if (times.contains(currentTime)) {

                        EventType event = EventType.getEvent(eventName);

                        if (event == null) {
                            ConsoleUtil.sendMessage("  &f| Event is not valid!");
                            continue;
                        }

                        if (getDtcEvent().getPhase() == EventPhase.INACTIVE && eventName.equalsIgnoreCase(EventType.DTC.name())) {
                            getDtcEvent().start();
                        }
                        if (getLmsEvent().getPhase() == EventPhase.INACTIVE && eventName.equalsIgnoreCase(EventType.LMS.name())) {
                            getLmsEvent().start();
                        }
                        if (getLtsEvent().getPhase() == EventPhase.INACTIVE && eventName.equalsIgnoreCase(EventType.LTS.name())) {
                            getLtsEvent().start();
                        }
                    }
                }
            }
        }.runTaskTimer(this, 5L, 20L*60);
    }

    public JSONHandler getDatabaseHandler() {
        return this.databaseHandler;
    }

    public ConfigHandler getLang() {
        return lang;
    }

    public ConfigHandler getLmsFile() { return lmsFile; }

    public LMSEvent getLmsEvent() {
        return lmsEvent;
    }

    public ConfigHandler getLtsFile() { return ltsFile; }

    public LTSEvent getLtsEvent() {
        return ltsEvent;
    }

    public ConfigHandler getDtcFile() { return dtcFile; }

    public DTCEvent getDtcEvent() { return dtcEvent; }

    public String getAdminPerm() {
        return ADMINPERM;
    }

    public Map<String, List<String>> getStartTimes() {
        ConfigurationSection section = this.getConfig().getConfigurationSection("events.schedule");
        if (section == null) {
            Bukkit.getLogger().warning("No 'events.schedule' section found in config.yml!");
            return Collections.emptyMap();
        }

        Map<String, List<String>> map = new HashMap<>();

        for (String event : section.getKeys(false)) {
            if (!getConfig().getBoolean("events.schedule." + event + ".enabled", false)) {
                continue;
            }

            List<String> times = getConfig().getStringList("events.schedule." + event + ".start-times");
            if (!times.isEmpty()) {
                map.put(event, times);
            }
        }

        return map;
    }
}
