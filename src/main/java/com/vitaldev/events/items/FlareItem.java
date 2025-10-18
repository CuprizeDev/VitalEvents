package com.vitaldev.events.items;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.EventType;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.items.ItemHandler;
import com.vitaldev.vitallibs.items.NBTHandler;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class FlareItem {

    private final Events plugin;
    private final EventType type;
    private final ConfigHandler eventFile;

    public FlareItem(Events plugin, EventType type) {
        this.plugin = plugin;
        this.type = type;
        this.eventFile = getEventFile();
    }

    public ItemStack buildFlareItem(int amount) {

        String path = type.name().toLowerCase() + ".flare-item";


        ItemStack itemStack = ItemHandler.buildItem(
                Material.getMaterial(eventFile.getString(path + ".material")),
                eventFile.getString(path + ".name"),
                amount,
                eventFile.getColoredList(path + ".lore"),
                eventFile.getBoolean(path + ".glow"), true).clone();



        NBTHandler nbtHandler = new NBTHandler(plugin);
        nbtHandler.addBoolean(itemStack, "flare", true);
        nbtHandler.addString(itemStack, "flare-type", type.name());

        return itemStack;
    }
    private ConfigHandler getEventFile() {
        assert type != null;
        return switch (type) {
            case EventType.LMS -> this.plugin.getLmsFile();
            case EventType.LTS -> this.plugin.getLtsFile();
            case EventType.DTC -> this.plugin.getDtcFile();
            default -> throw new IllegalArgumentException("Invalid type: " + type.name());
        };
    }

}
