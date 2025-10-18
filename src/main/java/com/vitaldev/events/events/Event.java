package com.vitaldev.events.events;

import com.vitaldev.events.Events;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public abstract class Event {
    protected String name;
    protected EventType type;
    protected EventPhase phase;
    protected List<UUID> participants;
    private static ZoneId ZONE_ID;
    private final Events plugin;

    public Event(EventType type, Events plugin) {
        this.name = type.name();
        this.type = type;
        this.phase = EventPhase.INACTIVE;
        this.participants = new ArrayList<>();
        this.plugin = plugin;
        ZONE_ID = ZoneId.of(Objects.requireNonNull(this.plugin.getConfig().getString("events.timezone")));
    }

    public abstract void start();
    public abstract void end();

    public void addParticipant(Player player) {
        participants.add(player.getUniqueId());
    }

    public void removeParticipant(Player player) {
        participants.remove(player.getUniqueId());
    }

    public boolean isParticipant(Player player) { return participants.contains(player.getUniqueId()); }

    public EventPhase getPhase() {
        return phase;
    }

    public int getPlayerCount() {
        return participants.size();
    }

    public List<UUID> getParticipants() {
        return participants;
    }

    public void setPhase(EventPhase phase) {
        this.phase = phase;
    }

    public String getName() {
        return name;
    }

    public EventType getType() {
        return type;
    }

    protected String formatTime(int seconds) {
        if (seconds >= 60) {
            int minutes = seconds / 60;
            return minutes + " minute" + (minutes > 1 ? "s" : "");
        } else {
            return seconds + " second" + (seconds > 1 ? "s" : "");
        }
    }

    public void resetPlayer(Player player) {
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(10);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);

        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        player.setAllowFlight(false);
        player.setGameMode(GameMode.SURVIVAL);
    }

    public Location stringToLocation(World world, String coordString) {
        String[] parts = coordString.split(":");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid coordinate format. Expected format: x:y:z");
        }

        double x = Double.parseDouble(parts[0]);
        double y = Double.parseDouble(parts[1]);
        double z = Double.parseDouble(parts[2]);

        return new Location(world, x, y, z);
    }

    public static String getTimeUntilNextEvent(List<String> startTimes) {

        LocalDate today = LocalDate.now(ZONE_ID);

        List<LocalDateTime> eventTimes = new ArrayList<>();

        for (String timeStr : startTimes) {
            LocalTime eventTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm"));
            LocalDateTime eventDateTime = LocalDateTime.of(today, eventTime);

            if (eventDateTime.isBefore(LocalDateTime.now(ZONE_ID))) {
                eventDateTime = eventDateTime.plusDays(1);
            }

            eventTimes.add(eventDateTime);
        }

        LocalDateTime nextEvent = eventTimes.stream()
                .min(Comparator.naturalOrder())
                .orElse(null);

        if (nextEvent == null) {
            return "No upcoming LMS events.";
        }

        Duration duration = Duration.between(LocalDateTime.now(ZONE_ID), nextEvent);
        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;
        long seconds = duration.getSeconds() % 60;

        return String.format("%dh, %dm, %ds", hours, minutes, seconds);
    }

}
