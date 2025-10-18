package com.vitaldev.events.hooks;

import com.vitaldev.events.Events;
import com.vitaldev.vitallibs.util.ConsoleUtil;
import net.advancedplugins.ae.api.AEAPI;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdvancedEnchantsHook {

    private final Events plugin;
    private static boolean isEnabled;

    public AdvancedEnchantsHook(Events plugin) {
        this.plugin = plugin;
    }

    public void initiateAdvancedEnchants() {
        isEnabled = plugin.getServer().getPluginManager().isPluginEnabled("AdvancedEnchantments");
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    private Map<String, Integer> parseEnchantStrings(List<String> configEnchants) {
        Map<String, Integer> enchants = new HashMap<>();
        if (configEnchants == null) return enchants;

        if (!isEnabled()) {
            ConsoleUtil.sendMessage("  &f| Detected Custom Enchants while AdvancedEnchantments is disabled!");
            return enchants;
        }

        for (String enchant : configEnchants) {
            if (enchant == null || !enchant.contains(":")) continue;

            String[] parts = enchant.split(":");
            if (parts.length != 2) continue;

            String enchantName = parts[0].trim();
            try {
                int level = Integer.parseInt(parts[1].trim());
                enchants.put(enchantName, level);
            } catch (NumberFormatException e) {
                ConsoleUtil.sendMessage("  &f| Not a valid custom enchant level!");
            }
        }


        return enchants;
    }

    public void setCustomEnchants(ItemStack itemStack, List<String> configEnchants) {
        if (itemStack == null || configEnchants == null) return;

        if (!isEnabled()) {
            ConsoleUtil.sendMessage("  &f| Detected Custom Enchants while AdvancedEnchantments is disabled!");
            return;
        }

        Map<String, Integer> enchantMap = parseEnchantStrings(configEnchants);
        for (Map.Entry<String, Integer> entry : enchantMap.entrySet()) {
            AEAPI.applyEnchant(entry.getKey(), entry.getValue(), itemStack);
        }
    }
}
