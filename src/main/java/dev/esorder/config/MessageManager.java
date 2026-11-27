package dev.esorder.config;

import dev.esorder.ESOrderPlugin;
import dev.esorder.util.ColorUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class MessageManager {

    private final ESOrderPlugin plugin;
    private FileConfiguration messages;

    public MessageManager(ESOrderPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        String lang = plugin.getConfigManager().getLanguage().toLowerCase();
        String fileName = "messages_" + lang + ".yml";
        File file = new File(plugin.getDataFolder(), fileName);

        if (!file.exists()) {
            if (plugin.getResource(fileName) != null) {
                plugin.saveResource(fileName, false);
            } else {
                String fallback = "messages_en.yml";
                if (plugin.getResource(fallback) != null && !new File(plugin.getDataFolder(), fallback).exists()) {
                    plugin.saveResource(fallback, false);
                }
                file = new File(plugin.getDataFolder(), "messages_en.yml");
            }
        }

        messages = YamlConfiguration.loadConfiguration(file);

        InputStream defStream = plugin.getResource(fileName);
        if (defStream == null) defStream = plugin.getResource("messages_en.yml");
        if (defStream != null) {
            messages.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8)));
        }
    }

    public String getRaw(String key) {
        String value = messages.getString(key);
        if (value == null) return "";
        return value;
    }

    public String get(String key) {
        return applyPrefix(ColorUtil.colorize(getRaw(key)));
    }

    public String get(String key, Map<String, String> placeholders) {
        String raw = getRaw(key);
        raw = applyPlaceholders(raw, placeholders);
        raw = applyPrefix(raw);
        return ColorUtil.colorize(raw);
    }

    public List<String> getList(String key) {
        List<String> rawList = messages.getStringList(key);
        if (rawList.isEmpty()) return Collections.emptyList();
        List<String> result = new ArrayList<>(rawList.size());
        for (String line : rawList) {
            result.add(ColorUtil.colorize(applyPrefix(line)));
        }
        return result;
    }

    public void sendMessage(Player player, String key) {
        String msg = get(key);
        if (!msg.isEmpty()) player.sendMessage(msg);
    }

    public void sendMessage(Player player, String key, Map<String, String> placeholders) {
        String msg = get(key, placeholders);
        if (!msg.isEmpty()) player.sendMessage(msg);
    }

    public void format(Player player, String key, Map<String, String> placeholders) {
        sendMessage(player, key, placeholders);
    }

    public void sendMessage(CommandSender sender, String key) {
        String msg = get(key);
        if (!msg.isEmpty()) sender.sendMessage(msg);
    }

    public void sendMessage(CommandSender sender, String key, Map<String, String> placeholders) {
        String msg = get(key, placeholders);
        if (!msg.isEmpty()) sender.sendMessage(msg);
    }

    private String applyPlaceholders(String raw, Map<String, String> placeholders) {
        if (placeholders == null || placeholders.isEmpty()) return raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String replacement = entry.getValue() == null ? "" : entry.getValue();
            raw = raw.replace(entry.getKey(), replacement);
        }
        return raw;
    }

    private String applyPrefix(String raw) {
        if (raw == null) return "";
        return raw.replace("{prefix}", plugin.getConfigManager().getPrefix());
    }
}
