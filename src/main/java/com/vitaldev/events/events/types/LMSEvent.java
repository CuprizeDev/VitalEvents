package com.vitaldev.events.events.types;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.listeners.DTCListener;
import com.vitaldev.events.listeners.LMSListener;
import com.vitaldev.events.util.EventUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import com.vitaldev.vitallibs.world.WorldBorderUtil;
import me.neznamy.tab.api.TabAPI;
import nl.marido.deluxecombat.api.DeluxeCombatAPI;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class LMSEvent extends Event {

    private final Events plugin;
    private LMSListener listener;
    private final EventUtil eventUtil;
    private final ConfigHandler lmsFile;
    private final ConfigHandler langHandler;
    private final PlayerUtil playerUtil;

    private final World lobbyWorld;
    private final World arenaWorld;
    private final Location lobby;
    private final Location serverSpawn;
    private final int lobbyWaitTime;

    private BukkitTask startTask;
    private BukkitTask endTask;

    private final Map<UUID, Integer> playersExp = new HashMap<>();
    private final Map<UUID, Location> playerLocations = new HashMap<>();
    private final List<UUID> aliveParticipants = new LinkedList<>();

    public LMSEvent(Events plugin) {
        super(EventType.LMS, plugin);
        this.plugin = plugin;
        this.lmsFile = plugin.getLmsFile();
        this.langHandler = plugin.getLang();
        this.lobbyWorld = Bukkit.getWorld(plugin.getConfig().getString("events.lobby.location.world"));
        this.arenaWorld = Bukkit.getWorld(lmsFile.getString("lms.arena.world"));
        this.lobbyWaitTime = plugin.getConfig().getInt("events.lobby.wait-time");
        this.playerUtil = new PlayerUtil(this.plugin);

        this.serverSpawn = new Location(
                Bukkit.getWorld(plugin.getConfig().getString("events.server-spawn.location.world")),
                plugin.getConfig().getDouble("events.server-spawn.location.x"),
                plugin.getConfig().getDouble("events.server-spawn.location.y"),
                plugin.getConfig().getDouble("events.server-spawn.location.z")
        ).add(0.5, 0, 0.5);

        this.lobby = new Location(
                lobbyWorld,
                plugin.getConfig().getDouble("events.lobby.location.x"),
                plugin.getConfig().getDouble("events.lobby.location.y"),
                plugin.getConfig().getDouble("events.lobby.location.z")
        ).add(0.5, 0, 0.5);

        this.eventUtil = new EventUtil(plugin, this) ;
    }

    @Override
    public void start() {
        Bukkit.getPluginManager().registerEvents(new LMSListener(this.plugin, this.plugin.getLmsEvent()), this.plugin);
        participants.clear();
        playersExp.clear();
        playerLocations.clear();
        initiateJoinPhase();
    }

    @Override
    public void end() {
        setPhase(EventPhase.INACTIVE);
        WorldBorderUtil.resetWorldBorder(arenaWorld);
        participants.clear();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (getPhase() == EventPhase.INACTIVE && listener != null) {
                HandlerList.unregisterAll(listener);
                listener = null;
            }
        }, 20L * 30);

        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }

        if (startTask != null) {
            startTask.cancel();
            startTask = null;
        }
    }

    public void initiateJoinPhase() {
        setPhase(EventPhase.STARTING);
        plugin.getLang().getColoredList("messages.lms.signups-started").forEach(Bukkit::broadcastMessage);

        for (int delay : lmsFile.getIntegerList("lms.signup-times")) {
            int timeUntilMessage = lobbyWaitTime - delay;
            if (timeUntilMessage > 0) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (getPhase() == EventPhase.STARTING) {
                        Bukkit.broadcastMessage(langHandler.getMessage("messages.lms.signups-ending")
                                .replace("{TIME}", formatTime(delay)));
                    }
                }, timeUntilMessage * 20L);
            }
        }

        startTask = Bukkit.getScheduler().runTaskLater(plugin, this::startActivePhase, lobbyWaitTime * 20L);
    }

    public void startActivePhase() {
        if (getPlayerCount() < 2) {
            Bukkit.broadcastMessage(langHandler.getMessage("messages.lms.not-enough"));
            setPhase(EventPhase.INACTIVE);
            WorldBorderUtil.resetWorldBorder(arenaWorld);
            participants.forEach(uuid -> {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    player.teleport(getLocation(player));
                    this.resetPlayer(player);
                    removePlayer(player);
                }
            });
            participants.clear();
            return;
        }

        plugin.getLang().getColoredList("messages.lms.event-started").forEach(Bukkit::broadcastMessage);
        setPhase(EventPhase.ACTIVE);

        endTask = Bukkit.getScheduler().runTaskLater(plugin, this::endActivePhase,
                lmsFile.getInt("lms.event-length") * 20L);

        new WorldBorderUtil(plugin).startWorldBorder(arenaWorld,
                lmsFile.getInt("lms.arena.border-size"),
                lmsFile.getInt("lms.event-length"));

        for (int i = 0; i < participants.size(); i++) {
            Player player = Bukkit.getPlayer(participants.get(i));
            if (player == null) continue;

            this.resetPlayer(player);
            eventUtil.setKit(player);
            playerUtil.saveSkin(player);
            playerUtil.setSkin(
                    player,
                    "ewogICJ0aW1lc3RhbXAiIDogMTY4NzA1MjUwNTU4MiwKICAicHJvZmlsZUlkIiA6ICIxZTZlZjVkYTRiZDU0NGUwYWY0NzZlZTA0MWFiYTIzMiIsCiAgInByb2ZpbGVOYW1lIiA6ICJTdGV2ZSIsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS83MzY2Yjk5NmZlMjMwNjQxYWZhYmMxYjI4NjNhNjI3YjUyZjg1NGQ2ZWYzMzliYzE3MTgzYmY0ZGYxZGY0YmMxIgogICAgfQogIH0KfQ==",
                    "rIhXeqvq3AHdb7HVWKhUqQyX7KrG13WrB5FtowZkh+8M1qYx0p8aXr5eBNrfV03eKhzA4nMUC5Uo+IxdqSGQZG5PEXR4jAZZz0D5lxWnqQptAk+7I3bIUHkfqRXw3hsyyxtcDZHR1Ai9KIVVOM5zxuQ==");
            TabAPI.getInstance().getNameTagManager().hideNameTag(TabAPI.getInstance().getPlayer(player.getUniqueId()));
            player.teleport(this.stringToLocation(arenaWorld,
                    lmsFile.getStringList("lms.arena.locations").get(i)).add(0.5, 0, 0.5));
        }
    }

    public void endActivePhase() {

        if (getPlayerCount() >= 2) {
            plugin.getLang().getColoredList("messages.lms.event-tie").forEach(Bukkit::broadcastMessage);
        } else {

            if (getPlayerCount() > 0) {
                plugin.getLang().getColoredList("messages.lms.event-end").forEach(line ->
                        Bukkit.broadcastMessage(line.replace("{PLAYER}",
                                Bukkit.getPlayer(participants.getFirst()).getName())));
            }

            if (!getParticipants().isEmpty()) {
                if (getPhase() == EventPhase.ACTIVE) {
                    for (String command : lmsFile.getStringList("lms.rewards")) {
                        ConsoleUtil.sendCommand(command.replace("{PLAYER}", Bukkit.getPlayer(getParticipants().getFirst()).getName()));
                    }
                }
            }
        }

        for (UUID uuid : participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.teleport(playerLocations.get(uuid));
                player.getInventory().clear();
                player.setTotalExperience(playersExp.get(uuid));
                TabAPI.getInstance().getNameTagManager().showNameTag(TabAPI.getInstance().getPlayer(player.getUniqueId()));
                playerUtil.revertSkin(player);
            }
        }

        end();
        Bukkit.getScheduler().runTaskLater(plugin, this::end, 20L);
    }

    public void cancelStart() {
        if (startTask != null) startTask.cancel();
    }

    public void cancelEnd() {
        if (endTask != null) endTask.cancel();
    }

    public Location getLocation(Player player) {
        return playerLocations.get(player.getUniqueId());
    }

    public int getExp(Player player) {
        return playersExp.get(player.getUniqueId());
    }

    public boolean isAlive(Player player) {
        return aliveParticipants.contains(player.getUniqueId());
    }

    public World getLobbyWorld() {
        return lobbyWorld;
    }

    public World getArenaWorld() {
        return arenaWorld;
    }

    public Location getServerSpawn() {
        return serverSpawn;
    }

    public Location getLobby() {
        return lobby;
    }

    public void addPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        playersExp.put(uuid, player.getLevel());
        playerLocations.put(uuid, player.getLocation());
        participants.add(uuid);
        aliveParticipants.add(uuid);
    }

    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        playersExp.remove(uuid);
        playerLocations.remove(uuid);
        participants.remove(uuid);
        aliveParticipants.remove(uuid);
    }
}