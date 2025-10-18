package com.vitaldev.events.listeners;


import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.event.PowerLossEvent;
import com.massivecraft.factions.perms.Relation;
import com.vitaldev.events.Events;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.types.LTSEvent;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.*;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class LTSListener implements Listener {

    private final Events plugin;
    private final LTSEvent ltsEvent;
    private final ConfigHandler langHandler;
    private final ConfigHandler ltsFile;
    private final PlayerUtil playerUtil;
    public LTSListener(Events plugin, LTSEvent ltsEvent) {
        this.plugin = plugin;
        this.langHandler = this.plugin.getLang();
        this.ltsEvent = ltsEvent;
        this.ltsFile = this.plugin.getLtsFile();
        this.playerUtil = new PlayerUtil(this.plugin);
    }

    private void handlePlayerRemoval(Player player, boolean teleportBack) {
        ltsEvent.removePlayer(player);
        ltsEvent.removeParticipant(player);
        Bukkit.broadcastMessage(langHandler.getMessage("messages.lts.player-left").replace("{PLAYER}", player.getName()));

        ltsEvent.resetPlayer(player);

        if (teleportBack) {
            player.teleport(ltsEvent.getLocation(player));
            player.getInventory().clear();
            player.setTotalExperience(ltsEvent.getExp(player));
        }

        checkAndEndIfOneFactionRemains();
    }

    private void checkAndEndIfOneFactionRemains() {

        if (ltsEvent.getPhase() == EventPhase.STARTING) return;

        if (ltsEvent.getFactionCount() != 1) return;

        Faction factionWinner = ltsEvent.getAliveFactions().getFirst();
        if (factionWinner == null) return;

        for (String line : plugin.getLang().getColoredList("messages.lts.event-end")) {
            Bukkit.broadcastMessage(line.replace("{FACTION}", factionWinner.getTag()));
        }

        for (UUID uuid : ltsEvent.getParticipants()) {
            Player winner = Bukkit.getPlayer(uuid);
            winner.teleport(ltsEvent.getLocation(winner).add(0.5, 0, 0.5));
            winner.setTotalExperience(ltsEvent.getExp(winner));
            ltsEvent.resetPlayer(winner);
        }

        if (!ltsEvent.getParticipants().isEmpty()) {

            if (ltsEvent.getPhase() != EventPhase.ACTIVE) {
                return;
            }

            for (String command : ltsFile.getStringList("lts.rewards")) {
                ConsoleUtil.sendCommand(command.replace("{PLAYER}",
                        ltsEvent.getHighestRank(FPlayers.getInstance().getByPlayer(
                                Bukkit.getPlayer(ltsEvent.getParticipants().getFirst())).getFaction()).getName()));
            }
        }

        ltsEvent.end();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLTSDamage(EntityDamageByEntityEvent event) {

        if (event.getEntity().getType() != EntityType.PLAYER || event.getDamager().getType() != EntityType.PLAYER)
            return;

        Player attacker = (Player) event.getDamager();
        Player defender = (Player) event.getEntity();

        if (ltsEvent.getPhase() == EventPhase.STARTING) {

            if (!(ltsEvent.isParticipant(attacker)))
                return;

            attacker.sendMessage(langHandler.getMessage("messages.cant-damage-in-lobby"));
            event.setCancelled(true);
        }

        if (ltsEvent.getPhase() == EventPhase.ACTIVE) {

            FPlayer fDefender = FPlayers.getInstance().getByPlayer(defender);
            FPlayer fAttacker = FPlayers.getInstance().getByPlayer(attacker);

            if (!(ltsEvent.isParticipant(attacker)))
                return;

            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.ALLY)
                event.setCancelled(false);
            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.TRUCE)
                event.setCancelled(false);
            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.NEUTRAL)
                event.setCancelled(false);
        }
    }

    @EventHandler
    public void onLTSCmd(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        if (ltsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (ltsEvent.isParticipant(player) && !player.isOp()) {
            List<String> allowedCommands = ltsFile.getStringList("lts.allowed-commands");

            boolean isAllowed = allowedCommands.stream()
                    .anyMatch(message::startsWith);

            if (!isAllowed) {
                event.setCancelled(true);
                player.sendMessage(langHandler.getMessage("messages.lts.cant-type"));
            }
        }
    }

    @EventHandler
    public void onLTSTeleport(PlayerTeleportEvent event) {

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player player = event.getPlayer();
            World world = Objects.requireNonNull(event.getTo()).getWorld();

            if (ltsEvent.getPhase() == EventPhase.INACTIVE) {
                return;
            }

            assert world != null;
            if (world.getName().equalsIgnoreCase(ltsEvent.getLobbyWorld().getName())) {
                return;
            }

            if (world.getName().equalsIgnoreCase(ltsEvent.getArenaWorld().getName())) {
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lts.cant-teleport"));
            event.setCancelled(true);
        }, 60L);
    }

    @EventHandler
    public void onLTSBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (ltsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (ltsEvent.isParticipant(player) && !player.isOp()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLTSJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        World joinWorld = player.getWorld();
        if (Arrays.asList(ltsEvent.getArenaWorld().getName(), ltsEvent.getLobbyWorld().getName()).contains(joinWorld.getName())) {
            player.teleport(ltsEvent.getServerSpawn().add(0.5, 0, 0.5));
        }
    }

    @EventHandler
    public void onLTSPowerLoss(PowerLossEvent event) {
        Player player = event.getfPlayer().getPlayer();

        if (ltsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (ltsEvent.isParticipant(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLTSQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (ltsEvent.isParticipant(player)) {
            handlePlayerRemoval(player, false);
        }
    }

    @EventHandler
    public void onLTSKick(PlayerKickEvent event) {
        Player player = event.getPlayer();
        if (ltsEvent.isParticipant(player)) {
            handlePlayerRemoval(player, true);
        }
    }

    @EventHandler
    public void onLTSDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!ltsEvent.isParticipant(player)) return;

        event.getDrops().clear();
        ltsEvent.removeParticipant(player);

        if (ltsEvent.getPhase() == EventPhase.STARTING) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            player.teleport(ltsEvent.getLocation(player));
            player.setLevel(ltsEvent.getExp(player));
            player.getInventory().clear();
            ltsEvent.removePlayer(player);
        }, 10L);

        Bukkit.getScheduler().runTaskLater(plugin, this::checkAndEndIfOneFactionRemains, 15L);
    }
}

