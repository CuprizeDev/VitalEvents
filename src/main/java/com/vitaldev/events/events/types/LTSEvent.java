package com.vitaldev.events.events.types;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.perms.Role;
import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.events.listeners.LMSListener;
import com.vitaldev.events.listeners.LTSListener;
import com.vitaldev.events.util.EventUtil;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import com.vitaldev.vitallibs.world.WorldBorderUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class LTSEvent extends Event {

    private final Events plugin;
    private LTSListener listener;
    private final EventUtil eventUtil;
    private final ConfigHandler ltsFile;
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
    private final Map<UUID, Faction> playerFactions = new HashMap<>();
    private final List<UUID> aliveParticipants = new LinkedList<>();
    private final List<Faction> aliveFactions = new LinkedList<>();

    public LTSEvent(Events plugin) {
        super(EventType.LTS, plugin);
        this.plugin = plugin;
        this.ltsFile = plugin.getLtsFile();
        this.langHandler = plugin.getLang();
        this.lobbyWorld = Bukkit.getWorld(plugin.getConfig().getString("events.lobby.location.world"));
        this.arenaWorld = Bukkit.getWorld(ltsFile.getString("lts.arena.world"));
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

        this.eventUtil = new EventUtil(plugin, this);
    }

    @Override
    public void start() {
        Bukkit.getPluginManager().registerEvents(new LTSListener(this.plugin, this.plugin.getLtsEvent()), this.plugin);
        participants.clear();
        playersExp.clear();
        playerLocations.clear();
        aliveFactions.clear();
        playerFactions.clear();
        initiateJoinPhase();
    }

    @Override
    public void end() {

        setPhase(EventPhase.INACTIVE);
        WorldBorderUtil.resetWorldBorder(arenaWorld);
        participants.clear();
        aliveFactions.clear();
        playerFactions.clear();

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
        plugin.getLang().getColoredList("messages.lts.signups-started").forEach(Bukkit::broadcastMessage);

        for (int delay : ltsFile.getIntegerList("lts.signup-times")) {
            int timeUntilMessage = lobbyWaitTime - delay;
            if (timeUntilMessage > 0) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (getPhase() == EventPhase.STARTING) {
                        Bukkit.broadcastMessage(langHandler.getMessage("messages.lts.signups-ending")
                                .replace("{TIME}", formatTime(delay)));
                    }
                }, timeUntilMessage * 20L);
            }
        }

        startTask = Bukkit.getScheduler().runTaskLater(plugin, this::startActivePhase, lobbyWaitTime * 20L);
    }

    public void startActivePhase() {
        if (getFactionCount() < 2) {
            Bukkit.broadcastMessage(langHandler.getMessage("messages.lts.not-enough"));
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
            aliveFactions.clear();
            playerFactions.clear();
            return;
        }

        plugin.getLang().getColoredList("messages.lts.event-started").forEach(Bukkit::broadcastMessage);
        setPhase(EventPhase.ACTIVE);

        endTask = Bukkit.getScheduler().runTaskLater(plugin, this::endActivePhase,
                ltsFile.getInt("lts.event-length") * 20L);

        new WorldBorderUtil(plugin).startWorldBorder(arenaWorld,
                ltsFile.getInt("lts.arena.border-size"),
                ltsFile.getInt("lts.event-length"));

        for (int i = 0; i < participants.size(); i++) {
            Player player = Bukkit.getPlayer(participants.get(i));
            if (player == null) continue;

            this.resetPlayer(player);
            eventUtil.setKit(player);

            player.teleport(this.stringToLocation(arenaWorld,
                    ltsFile.getStringList("lts.arena.locations").get(i)).add(0.5, 0, 0.5));
        }
    }

    public void endActivePhase() {

        if (getFactionCount() >= 2) {
            plugin.getLang().getColoredList("messages.lts.event-tie").forEach(Bukkit::broadcastMessage);
        } else {
            if (getFactionCount() > 0) {
                plugin.getLang().getColoredList("messages.lts.event-end").forEach(line ->
                        Bukkit.broadcastMessage(line.replace("{FACTION}",
                                aliveFactions.getFirst().getTag())));
            }
            if (!getParticipants().isEmpty()) {
                if (getPhase() == EventPhase.ACTIVE) {
                    for (String command : ltsFile.getStringList("lts.rewards")) {
                        ConsoleUtil.sendCommand(command.replace("{PLAYER}",
                                getHighestRank(FPlayers.getInstance().getByPlayer(
                                        Bukkit.getPlayer(getParticipants().getFirst())).getFaction()).getName()));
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
            }
        }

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
        Faction faction = FPlayers.getInstance().getByPlayer(player).getFaction();
        playersExp.put(uuid, player.getLevel());
        playerLocations.put(uuid, player.getLocation());
        playerFactions.put(uuid, faction);
        participants.add(uuid);
        aliveParticipants.add(uuid);

        if (aliveFactions.contains(faction)) {
            return;
        }

        aliveFactions.add(faction);
    }

    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        playersExp.remove(uuid);
        playerLocations.remove(uuid);
        participants.remove(uuid);
        aliveParticipants.remove(uuid);

        playerFactions.remove(uuid);

        Faction faction = FPlayers.getInstance().getByPlayer(player).getFaction();

        if (!isFactionAlive(faction)) {
            aliveFactions.remove(faction);
        }

    }

    public List<Faction> getAliveFactions() {
        return this.aliveFactions;
    }

    public int getFactionCount() {
        return aliveFactions.size();
    }

    public Player getHighestRank(Faction faction) {
        Player highest = null;
        int highestRank = -1;

        for (Player player : faction.getOnlinePlayers()) {
            if (!aliveParticipants.contains(player.getUniqueId())) continue;

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
            Role role = fPlayer.getRole();
            int rankValue = getRoleRank(role);

            if (rankValue > highestRank) {
                highestRank = rankValue;
                highest = player;
            }
        }

        return highest;
    }

    private int getRoleRank(Role role) {
        return switch (role) {
            case RECRUIT -> 0;
            case NORMAL -> 1;
            case MODERATOR -> 2;
            case COLEADER -> 3;
            case ADMIN -> 4;
            default -> -1;
        };
    }

    public boolean isFactionAlive(Faction faction) {
        for (UUID uuid : aliveParticipants) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(p);
            if (fPlayer == null) continue;

            Faction aliveFaction = fPlayer.getFaction();
            if (aliveFaction != null && aliveFaction.equals(faction)) {
                return true;
            }
        }
        return false;
    }

}