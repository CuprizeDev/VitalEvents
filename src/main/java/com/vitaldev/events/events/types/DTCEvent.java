package com.vitaldev.events.events.types;

import com.massivecraft.factions.Faction;
import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.hooks.MythicMobsHook;
import com.vitaldev.events.listeners.DTCListener;
import com.vitaldev.events.util.EventUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import com.vitaldev.vitallibs.particles.ParticleAnimation;
import com.vitaldev.vitallibs.particles.ParticleShape;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import eu.decentsoftware.holograms.api.DHAPI;
import eu.decentsoftware.holograms.api.holograms.DisableCause;
import eu.decentsoftware.holograms.api.holograms.Hologram;
import eu.decentsoftware.holograms.api.holograms.HologramLine;
import eu.decentsoftware.holograms.api.holograms.HologramPage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DTCEvent extends Event {

    private final Events plugin;
    private DTCListener listener;
    private final ConfigHandler dtcFile;
    private final ConfigHandler langHandler;

    private int coreDurability;
    private final Location coreLocation;
    private BukkitTask endTask;
    private Hologram hologram;
    private final Material coreBlock;
    private final List<String> lines;
    private final Map<Integer, Integer> dtcPhases;
    private final List<String> activeDefenses = new ArrayList<>();
    private int dtcPhase = 1;
    private ParticleAnimation circle;

    public DTCEvent(Events plugin) {
        super(EventType.DTC, plugin);
        this.plugin = plugin;
        this.dtcFile = plugin.getDtcFile();
        this.langHandler = plugin.getLang();
        this.coreDurability = this.dtcFile.getInt("dtc.durability");
        this.coreLocation = new Location(Bukkit.getWorld(this.dtcFile.getString("dtc.location.world")),
                this.dtcFile.getInt("dtc.location.x"),
                this.dtcFile.getInt("dtc.location.y"),
                this.dtcFile.getInt("dtc.location.z"));

        dtcPhases = dtcFile.getConfigurationSection("dtc.phases").getKeys(false).stream()
                .filter(key -> !key.equals("1"))
                .collect(Collectors.toMap(
                        Integer::valueOf,
                        key -> dtcFile.getInt("dtc.phases." + key + ".durability")
                ));

        String phase = String.valueOf(getDtcPhase());
        String durability = String.valueOf(getCoreDurability());
        this.lines = dtcFile.getColoredList("dtc.hologram");

        if (DHAPI.getHologram("dtc") == null) {
            this.hologram = DHAPI.createHologram(
                    "dtc",
                    coreLocation.clone().add(0.5D, 2.0, 0.5D),
                    lines.stream()
                            .map(line -> line
                                    .replace("{PHASE}", phase).
                                    replace("{DURABILITY}", durability))
                            .collect(Collectors.toList())
            );

            hologram.disable(DisableCause.API);
        }

        this.coreBlock = Material.getMaterial(this.dtcFile.getString("dtc.block-type"));
    }

    @Override
    public void start() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        startActivePhase();
        setPhase(EventPhase.ACTIVE);

        circle = new ParticleAnimation(
                plugin,
                coreLocation.clone().add(0.5, 0, 0.5),
                Particle.HAPPY_VILLAGER,
                25,
                20 * 60 * 60,
                5,
                (loc, part) -> ParticleShape.createCircle(loc, 3, 25, part)
        );
        circle.start();
        this.listener = new DTCListener(this.plugin, this.plugin.getDtcEvent());
        Bukkit.getPluginManager().registerEvents(this.listener, this.plugin);
    }

    @Override
    public void end() {
        setPhase(EventPhase.INACTIVE);
        coreLocation.getBlock().setType(Material.AIR);
        activeDefenses.clear();
        resetDurability();
        resetDtcPhase();

        if (circle != null) {
            circle.stop();
        }
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }

        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
    }

    public void startActivePhase() {
        langHandler.getColoredList("messages.dtc.event-started").forEach(Bukkit::broadcastMessage);

        coreLocation.getBlock().setType(coreBlock);
        hologram.enable();
        updateHologram();
        endTask = Bukkit.getScheduler().runTaskLater(plugin, () -> endActivePhase(null),
                dtcFile.getInt("dtc.event-length") * 20L);
    }

    public void endActivePhase(Player player) {
        if (player == null) {
            langHandler.getColoredList("messages.dtc.event-tie").forEach(Bukkit::broadcastMessage);
        } else {
            langHandler.getColoredList("messages.dtc.event-end").forEach(line ->
                    Bukkit.broadcastMessage(line.replace("{PLAYER}", player.getName())));
            for (String command : dtcFile.getStringList("dtc.rewards")) {
                ConsoleUtil.sendCommand(command.replace("{PLAYER}", player.getName()));
            }
        }

        hologram.disable(DisableCause.API);
        coreLocation.getBlock().setType(Material.AIR);
        end();
    }

    public boolean isCore(Location location) {
        return location.equals(coreLocation);
    }

    public int getCoreDurability() {
        return coreDurability;
    }

    public void removeDurability(int amount) {
        coreDurability = coreDurability - amount;
    }

    public void resetDurability() {
        coreDurability = this.dtcFile.getInt("dtc.durability");
    }

    public int getDtcPhase() {
        return dtcPhase;
    }

    public void resetDtcPhase() {
        dtcPhase = 1;
    }

    public void checkEffect() {
        String phasePath = "dtc.phases";
        if (dtcFile.getConfigurationSection(phasePath) == null) return;

        String phaseKey = String.valueOf(dtcPhase);
        if (!dtcFile.getConfigurationSection(phasePath).getKeys(false).contains(phaseKey)) return;
        if (dtcFile.getInt(phasePath + "." + phaseKey + ".durability") != coreDurability) return;

        String defensesPath = phasePath + "." + phaseKey + ".defenses";
        if (dtcFile.getConfigurationSection(defensesPath) == null) return;

        for (String defense : dtcFile.getConfigurationSection(defensesPath).getKeys(false)) {
            String path = defensesPath + "." + defense;
            String type = dtcFile.getString(path + ".type").toLowerCase();

            // Reset & add active defenses for this phase
            activeDefenses.remove(type);
            broadcastEffect(type);

            switch (type) {
                case "mobs" -> handleMobsDefense(path);
                case "push" -> handlePushDefense(path);
                case "time-warp", "anti-gravity" -> handlePhaseBoundPotionDefense(path, type);
                case "force-field" -> handlePhaseBoundForceField(path);
                case "concuss" -> handlePhaseBoundConcuss(path);
            }
        }
    }

    private void broadcastEffect(String effectType) {
        langHandler.getColoredList("messages.dtc.event-phase").forEach(line ->
                Bukkit.broadcastMessage(line.replace("{PHASE}", String.valueOf(dtcPhase))
                        .replace("{EFFECT}", Character.toUpperCase(effectType.charAt(0)) + effectType.substring(1)))
        );
    }

    private void handleMobsDefense(String path) {
        activeDefenses.add("mobs");
        List<Location> locations = dtcFile.getStringList(path + ".locations")
                .stream().map(loc -> stringToLocation(coreLocation.getWorld(), loc)).toList();
        String mob = dtcFile.getString(path + ".mob");
        if (mob.startsWith("MYTHICMOBS:")) {
            MythicMobsHook mythicMobsHook = new MythicMobsHook(plugin);
            if (mythicMobsHook.isEnabled()) {
                String mobName = mob.substring("MYTHICMOBS:".length());
                locations.forEach(loc -> mythicMobsHook.spawnMythicMob(loc, mobName));
            }
        } else {
            EntityType entityType = EntityType.valueOf(mob.toUpperCase());
            locations.forEach(loc -> loc.getWorld().spawnEntity(loc, entityType));
        }
    }

    private void handlePushDefense(String path) {
        activeDefenses.add("push");
        int radius = dtcFile.getInt(path + ".trigger-radius");
        int amount = dtcFile.getInt(path + ".amount");
        PlayerUtil.getPlayersNear(coreLocation, radius).forEach(player -> {
            Vector direction = player.getLocation().toVector().subtract(coreLocation.toVector()).normalize();
            Vector velocity = direction.multiply(amount);
            velocity.setY(2.5);
            velocity.setX(1.5);
            player.setVelocity(velocity);
        });
    }

    private void handlePotionEffectDefense(String path, String type) {
        activeDefenses.add(type);
        int radius = dtcFile.getInt(path + ".trigger-radius");
        long interval = 20L * dtcFile.getInt(path + ".activation-time");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeDefenses.contains(type)) {
                    cancel();
                    return;
                }
                for (Player player : PlayerUtil.getPlayersNear(coreLocation, radius)) {
                    new EventUtil(plugin, plugin.getDtcEvent()).applyPotionEffectsFromConfig(path + ".potion-effects", player);
                }
            }
        }.runTaskTimer(plugin, 20L, interval);
    }

    private void handlePhaseBoundPotionDefense(String path, String type) {
        activeDefenses.add(type);
        int radius = dtcFile.getInt(path + ".trigger-radius");
        long interval = 20L * dtcFile.getInt(path + ".activation-time");

        new BukkitRunnable() {
            @Override
            public void run() {
                // Cancel if phase changed or defense removed
                if (!activeDefenses.contains(type) || dtcPhase != Integer.parseInt(path.split("\\.")[2])) {
                    cancel();
                    return;
                }
                for (Player player : PlayerUtil.getPlayersNear(coreLocation, radius)) {
                    new EventUtil(plugin, plugin.getDtcEvent()).applyPotionEffectsFromConfig(path + ".potion-effects", player);
                }
            }
        }.runTaskTimer(plugin, 20L, interval);
    }

    private void handlePhaseBoundForceField(String path) {
        activeDefenses.add("force-field");
        int radius = dtcFile.getInt(path + ".trigger-radius");
        long interval = 20L * dtcFile.getInt(path + ".activation-time");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeDefenses.contains("force-field") || dtcPhase != Integer.parseInt(path.split("\\.")[2])) {
                    cancel();
                    return;
                }
                for (Player player : PlayerUtil.getPlayersNear(coreLocation, radius)) {
                    Vector direction = player.getLocation().toVector().subtract(coreLocation.toVector()).normalize();
                    player.setVelocity(direction.multiply(2.0));
                    new EventUtil(plugin, plugin.getDtcEvent()).applyPotionEffectsFromConfig(path + ".potion-effects", player);
                }
            }
        }.runTaskTimer(plugin, 20L, interval);
    }

    private void handlePhaseBoundConcuss(String path) {
        activeDefenses.add("concuss");
        int radius = dtcFile.getInt(path + ".trigger-radius");
        double damage = dtcFile.getDouble(path + ".damage-amount");
        long interval = 20L * dtcFile.getInt(path + ".activation-time");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeDefenses.contains("concuss") || dtcPhase != Integer.parseInt(path.split("\\.")[2])) {
                    cancel();
                    return;
                }
                for (Player player : PlayerUtil.getPlayersNear(coreLocation, radius)) {
                    player.damage(damage);
                    new EventUtil(plugin, plugin.getDtcEvent()).applyPotionEffectsFromConfig(path + ".potion-effects", player);
                }
            }
        }.runTaskTimer(plugin, 20L, interval);
    }

    public void updatePhase() {
        List<Map.Entry<Integer, Integer>> sortedPhases = new ArrayList<>(dtcPhases.entrySet());
        sortedPhases.sort(Map.Entry.comparingByKey());
        for (int i = 0; i < sortedPhases.size(); i++) {
            int thisThreshold = sortedPhases.get(i).getValue();
            int nextThreshold = (i + 1 < sortedPhases.size())
                    ? sortedPhases.get(i + 1).getValue()
                    : Integer.MIN_VALUE;

            if (coreDurability <= thisThreshold && coreDurability > nextThreshold) {
                dtcPhase = sortedPhases.get(i).getKey();
                return;
            }
        }
    }

    public void removeHologram() {
        hologram.disable(DisableCause.API);
    }

    public void updateHologram() {
        if (hologram == null || !hologram.isEnabled()) return;

        String phase = String.valueOf(getDtcPhase());
        String durability = String.valueOf(getCoreDurability());

        HologramPage page = DHAPI.getHologramPage(hologram, 0);
        assert page != null;
        List<HologramLine> currentLines = page.getLines();

        for (int i = 0; i < lines.size(); i++) {
            String template = lines.get(i);
            String updated = template.replace("{PHASE}", phase).replace("{DURABILITY}", durability);

            String current = currentLines.get(i).getContent();
            if (!current.equals(updated)) {
                page.getLine(i).setContent(updated);
            }
        }
        hologram.updateAll();
    }
}
