package com.vitaldev.events.listeners;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.events.EventPhase;
import com.vitaldev.events.events.EventType;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.items.NBTHandler;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public class FlareListener implements Listener {

    public Events plugin;
    private final ConfigHandler langHandler;
    public FlareListener(Events plugin) {
        this.plugin = plugin;
        this.langHandler = plugin.getLang();
    }

    @EventHandler
    public void onFlareActivate(PlayerInteractEvent event) {

        if (!event.getAction().equals(Action.RIGHT_CLICK_AIR) &&
                !event.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        Player player = event.getPlayer();

        player.getInventory().getItemInMainHand();


        if (!player.getInventory().getItemInMainHand().hasItemMeta()) {
            return;
        }

        ItemStack itemStack = event.getPlayer().getInventory().getItemInMainHand();
        NBTHandler nbtHandler = new NBTHandler(plugin);

        if (!nbtHandler.getBoolean(itemStack, "flare")) {
            return;
        }

        Event eventType = getEventType(Objects.requireNonNull(EventType.getEvent(nbtHandler.getString(itemStack, "flare-type"))));

        if (eventType.getPhase() == EventPhase.INACTIVE) {
            eventType.start();
            player.sendMessage(langHandler.getMessage("messages.flares.started"));

            if (itemStack.getAmount() == 0) {
                itemStack.setType(Material.AIR);
            } else {
                itemStack.setAmount(itemStack.getAmount()-1);
            }

        } else {
            player.sendMessage(langHandler.getMessage("messages.flares.already-started"));
        }
    }

    private Event getEventType(EventType type) {
        assert type != null;
        return switch (type) {
            case EventType.LMS -> this.plugin.getLmsEvent();
            case EventType.LTS -> this.plugin.getLtsEvent();
            case EventType.DTC -> this.plugin.getDtcEvent();
            default -> throw new IllegalArgumentException("Invalid type: " + type.name());
        };
    }
}
