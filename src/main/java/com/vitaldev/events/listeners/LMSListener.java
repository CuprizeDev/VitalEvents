package com.vitaldev.events.listeners;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.event.PowerLossEvent;
import com.massivecraft.factions.perms.Relation;
import com.vitaldev.events.Events;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.types.LMSEvent;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.entity.PlayerUtil;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import me.neznamy.tab.api.TabAPI;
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

public class LMSListener implements Listener {

    private final Events plugin;
    private final LMSEvent lmsEvent;
    private final ConfigHandler langHandler;
    private final ConfigHandler lmsFile;
    private final PlayerUtil playerUtil;
    public LMSListener(Events plugin, LMSEvent lmsEvent) {
        this.plugin = plugin;
        this.langHandler = this.plugin.getLang();
        this.lmsEvent = lmsEvent;
        this.lmsFile = this.plugin.getLmsFile();
        this.playerUtil = new PlayerUtil(this.plugin);
    }

    private void handlePlayerRemoval(Player player, boolean teleportBack) {
        lmsEvent.removePlayer(player);
        lmsEvent.removeParticipant(player);
        Bukkit.broadcastMessage(langHandler.getMessage("messages.lms.player-left").replace("{PLAYER}", player.getName()));

        lmsEvent.resetPlayer(player);
        playerUtil.revertSkin(player);
        Objects.requireNonNull(TabAPI.getInstance().getNameTagManager()).showNameTag(TabAPI.getInstance().getPlayer(player.getUniqueId()));

        if (teleportBack) {
            player.teleport(lmsEvent.getLocation(player).add(0.5, 0, 0.5));
            player.getInventory().clear();
            player.setTotalExperience(lmsEvent.getExp(player));
        }

        checkAndEndIfOnePlayerRemains();
    }

    private void checkAndEndIfOnePlayerRemains() {

        if (lmsEvent.getPhase() == EventPhase.STARTING) return;

        if (lmsEvent.getPlayerCount() != 1) return;

        Player winner = Bukkit.getPlayer(lmsEvent.getParticipants().getFirst());
        if (winner == null) return;

        for (String line : plugin.getLang().getColoredList("messages.lms.event-end")) {
            Bukkit.broadcastMessage(line.replace("{PLAYER}", winner.getName()));
        }

        winner.teleport(lmsEvent.getLocation(winner));
        winner.setTotalExperience(lmsEvent.getExp(winner));
        lmsEvent.resetPlayer(winner);
        playerUtil.revertSkin(winner);
        Objects.requireNonNull(TabAPI.getInstance().getNameTagManager()).showNameTag(TabAPI.getInstance().getPlayer(winner.getUniqueId()));

        if (!lmsEvent.getParticipants().isEmpty()) {
            if (lmsEvent.getPhase() != EventPhase.ACTIVE) {
                return;
            }
            for (String command : lmsFile.getStringList("lms.rewards")) {
                ConsoleUtil.sendCommand(command.replace("{PLAYER}", Bukkit.getPlayer(lmsEvent.getParticipants().getFirst()).getName()));
            }
        }

        lmsEvent.end();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLMSDamage(EntityDamageByEntityEvent event) {

        if (event.getEntity().getType() != EntityType.PLAYER || event.getDamager().getType() != EntityType.PLAYER)
            return;

        Player attacker = (Player) event.getDamager();
        Player defender = (Player) event.getEntity();

        if (lmsEvent.getPhase() == EventPhase.STARTING) {

            if (!(lmsEvent.isParticipant(attacker)))
                return;

            attacker.sendMessage(langHandler.getMessage("messages.cant-damage-in-lobby"));
            event.setCancelled(true);
        }

        if (lmsEvent.getPhase() == EventPhase.ACTIVE) {

            FPlayer fDefender = FPlayers.getInstance().getByPlayer(defender);
            FPlayer fAttacker = FPlayers.getInstance().getByPlayer(attacker);

            if (!(lmsEvent.isParticipant(attacker)))
                return;

            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.NEUTRAL)
                event.setCancelled(false);
            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.TRUCE)
                event.setCancelled(false);
            if (fDefender.getFaction().getRelationTo(fAttacker.getFaction()) == Relation.ALLY)
                event.setCancelled(false);
            if (fDefender.getFaction().equals(FPlayers.getInstance().getByPlayer(attacker).getFaction()))
                event.setCancelled(false);
        }
    }

    @EventHandler
    public void onLMSCmd(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        if (lmsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (lmsEvent.isParticipant(player) && !player.isOp()) {
            List<String> allowedCommands = lmsFile.getStringList("lms.allowed-commands");

            boolean isAllowed = allowedCommands.stream()
                    .anyMatch(message::startsWith);

            if (!isAllowed) {
                event.setCancelled(true);
                player.sendMessage(langHandler.getMessage("messages.lms.cant-type"));
            }
        }
    }

    @EventHandler
    public void onLMSTeleport(PlayerTeleportEvent event) {

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player player = event.getPlayer();
            World world = Objects.requireNonNull(event.getTo()).getWorld();

            if (lmsEvent.getPhase() == EventPhase.INACTIVE) {
                return;
            }

            assert world != null;
            if (world.getName().equalsIgnoreCase(lmsEvent.getLobbyWorld().getName())) {
                return;
            }

            if (world.getName().equalsIgnoreCase(lmsEvent.getArenaWorld().getName())) {
                return;
            }

            player.sendMessage(langHandler.getMessage("messages.lms.cant-teleport"));
            event.setCancelled(true);
        }, 60L);
    }

    @EventHandler
    public void onLMSBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (lmsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (lmsEvent.isParticipant(player) && !player.isOp()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLMSJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        World joinWorld = player.getWorld();
        if (Arrays.asList(lmsEvent.getArenaWorld().getName(), lmsEvent.getLobbyWorld().getName()).contains(joinWorld.getName())) {
            player.teleport(lmsEvent.getServerSpawn().add(0.5, 0, 0.5));
        }
    }

    @EventHandler
    public void onLMSPowerLoss(PowerLossEvent event) {
        Player player = event.getfPlayer().getPlayer();

        if (lmsEvent.getPhase() == EventPhase.INACTIVE) {
            return;
        }

        if (lmsEvent.isParticipant(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLMSQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (lmsEvent.isParticipant(player)) {
            handlePlayerRemoval(player, false);
        }
    }

    @EventHandler
    public void onLMSKick(PlayerKickEvent event) {
        Player player = event.getPlayer();
        if (lmsEvent.isParticipant(player)) {
            handlePlayerRemoval(player, true);
        }
    }

    @EventHandler
    public void onLMSDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!lmsEvent.isParticipant(player)) return;

        event.getDrops().clear();
        lmsEvent.removeParticipant(player);

        if (lmsEvent.getPhase() == EventPhase.STARTING) {
            Objects.requireNonNull(TabAPI.getInstance().getNameTagManager()).showNameTag(TabAPI.getInstance().getPlayer(player.getUniqueId()));
            playerUtil.revertSkin(player);
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            player.teleport(lmsEvent.getLocation(player));
            player.setLevel(lmsEvent.getExp(player));
            player.getInventory().clear();
            Objects.requireNonNull(TabAPI.getInstance().getNameTagManager()).showNameTag(TabAPI.getInstance().getPlayer(player.getUniqueId()));
            playerUtil.revertSkin(player);
            lmsEvent.removePlayer(player);
        }, 10L);
        Bukkit.getScheduler().runTaskLater(plugin, this::checkAndEndIfOnePlayerRemains, 15L);
    }
}
