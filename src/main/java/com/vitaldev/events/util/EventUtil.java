package com.vitaldev.events.util;

import com.vitaldev.events.Events;
import com.vitaldev.events.events.Event;
import com.vitaldev.events.hooks.AdvancedEnchantsHook;
import com.vitaldev.vitallibs.config.ConfigHandler;
import com.vitaldev.vitallibs.items.ItemHandler;
import com.vitaldev.vitallibs.util.FileUtil;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.function.Consumer;

public class EventUtil {

    private final Events plugin;
    private final ConfigHandler eventFile;
    String eventName;
    public EventUtil(Events plugin, Event event) {
        this.plugin = plugin;
        this.eventName = event.getName().toLowerCase();
        eventFile = getEventFile(eventName);
    }

    private ItemStack buildInvItem(Material material, String name, int amount, List<String> lore, String path) {
        ItemStack itemStack = new ItemStack(material, amount);
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) return itemStack;

        itemMeta.setDisplayName(formatName(name, material));
        itemMeta.setLore(lore);

        if (material == Material.SPLASH_POTION) {
            String potionType = eventFile.getString(path + ".potion.type");
            int potionLevel = eventFile.getInt(path + ".potion.level");

            if (potionType != null && !potionType.isEmpty()) {
                potionType = potionType.toUpperCase();
                PotionEffectType effectType = PotionEffectType.getByName(potionType);
                if (effectType != null) {
                    PotionMeta potionMeta = (PotionMeta) itemMeta;
                    potionMeta.addCustomEffect(new PotionEffect(effectType, 0, potionLevel - 1), true);
                    itemStack.setItemMeta(potionMeta);
                } else {
                    Bukkit.getLogger().warning("Invalid potion type: " + potionType + " for item at path: " + path);
                }
            } else {
                Bukkit.getLogger().warning("Potion type is null or empty for item at path: " + path);
            }
        }

        setEnchants(itemStack, path);

        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    private String formatName(String name, Material material) {
        if (name == null || name.isEmpty()) return "";

        if (!name.contains("{DEFAULT-NAME}")) {
            return name;
        }

        name = name.replace("{DEFAULT-NAME}", material.name());

        String[] words = name.replace("_", " ").split(" ");
        StringBuilder formattedName = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;

            StringBuilder wordBuilder = new StringBuilder();
            int i = 0;

            while (i < word.length() - 1 && word.charAt(i) == '§') {
                wordBuilder.append(word.charAt(i)).append(word.charAt(i + 1));
                i += 2;
            }

            if (i < word.length()) {
                wordBuilder.append(Character.toUpperCase(word.charAt(i)));
                if (i + 1 < word.length()) {
                    wordBuilder.append(word.substring(i + 1).toLowerCase());
                }
            }

            formattedName.append(wordBuilder).append(" ");
        }
        return formattedName.toString().trim();
    }

    public void setKit(Player player) {
        AdvancedEnchantsHook advancedEnchantsHook = new AdvancedEnchantsHook(plugin);

        Map<String, Consumer<ItemStack>> armorSlots = new LinkedHashMap<>();
        armorSlots.put("helmet", player.getInventory()::setHelmet);
        armorSlots.put("chestplate", player.getInventory()::setChestplate);
        armorSlots.put("leggings", player.getInventory()::setLeggings);
        armorSlots.put("boots", player.getInventory()::setBoots);

        for (Map.Entry<String, Consumer<ItemStack>> entry : armorSlots.entrySet()) {
            String armorPiece = entry.getKey();
            Consumer<ItemStack> equip = entry.getValue();

            String path = eventName + ".kit.armor." + armorPiece;
            Material material = Material.getMaterial(eventFile.getString(path + ".material"));

            if (material == null) continue;

            ItemStack piece = ItemHandler.buildItem(
                    material,
                    eventFile.getMessage(path + ".name"),
                    1,
                    eventFile.getColoredList(path + ".lore"),
                    false,
                    false
            );

            setEnchants(piece, path);
            if (advancedEnchantsHook.isEnabled()) {
                advancedEnchantsHook.setCustomEnchants(piece, eventFile.getStringList(path + ".custom-enchants"));
            }
            equip.accept(piece);
        }

        for (String item : eventFile.getConfigurationSection(eventName + ".kit.items").getKeys(false)) {
            int slot = Integer.parseInt(item);
            String path = eventName + ".kit.items." + item;

            Material material = Material.getMaterial(eventFile.getString(path + ".material"));
            if (material == null) continue;

            ItemStack itemStack = buildInvItem(
                    material,
                    eventFile.getMessage(path + ".name"),
                    eventFile.getInt(path + ".amount"),
                    eventFile.getColoredList(path + ".lore"),
                    path
            );


            if (advancedEnchantsHook.isEnabled()) {
                advancedEnchantsHook.setCustomEnchants(itemStack, eventFile.getStringList(path + ".custom-enchants"));
            }
            setEnchants(itemStack, path);
            player.getInventory().setItem(slot, itemStack);
        }
    }

    private void setEnchants(ItemStack itemStack, String path) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) return;
        Map<Enchantment, Integer> enchantments = getEnchants(path + ".enchants");
        for (Map.Entry<Enchantment, Integer> enchantment : enchantments.entrySet()) {
            itemMeta.addEnchant(enchantment.getKey(), enchantment.getValue(), true);
        }
        itemStack.setItemMeta(itemMeta);
    }

    public void applyPotionEffectsFromConfig(String path, Player player) {

        List<String> effectsList = eventFile.getStringList(path);

        for (String effectString : effectsList) {

            try {
                String[] parts = effectString.split(":");
                if (parts.length != 3) continue;

                PotionEffectType type = PotionEffectType.getByName(parts[0].toUpperCase());
                int amplifier = Integer.parseInt(parts[1]) - 1;
                int durationSeconds = Integer.parseInt(parts[2]);

                if (type != null) {
                    PotionEffect effect = new PotionEffect(type, durationSeconds * 20, amplifier);
                    player.addPotionEffect(effect);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private Map<Enchantment, Integer> getEnchants(String path) {
        HashMap<Enchantment, Integer> enchants = new HashMap<>();
        for (String enchant: new ConfigHandler(this.plugin, new FileUtil()
                .getYmlFile(this.plugin, "events/" + eventName)).getStringList(path)) {
            String[] enchantSplit = enchant.split(":");
            enchants.put(Enchantment.getByKey(NamespacedKey.minecraft(enchantSplit[0])), Integer.valueOf(enchantSplit[1]));
        }
        return enchants;
    }

    private ConfigHandler getEventFile(String type) {
        return switch (type.toLowerCase()) {
            case "lms" -> this.plugin.getLmsFile();
            case "lts" -> this.plugin.getLtsFile();
            case "dtc" -> this.plugin.getDtcFile();
            default -> throw new IllegalArgumentException("Invalid type: " + type);
        };
    }
}
