package ru.mirtime.hide;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MirTimeHide extends JavaPlugin implements Listener, CommandExecutor {

    private final Set<String> blocked = new HashSet<>();
    private boolean hideNamespaced;
    private String blockedMsg;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        if (getCommand("mthide") != null) {
            getCommand("mthide").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("MirTimeHide v1.0.0 (Защита команд и очистка Tab) запущен!");
    }

    private void loadSettings() {
        reloadConfig();
        blocked.clear();
        List<String> list = getConfig().getStringList("blocked-commands");
        for (String s : list) {
            if (s != null && !s.isBlank()) {
                blocked.add(s.toLowerCase().trim());
            }
        }
        hideNamespaced = getConfig().getBoolean("hide-namespaced-commands", true);
        blockedMsg = color(getConfig().getString("blocked-message", "&#0055ff⚡ &#00E5FFMIR-TIME &8» &cНеизвестная или недоступная команда!"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("mirtime.hide.bypass")) {
            sender.sendMessage(blockedMsg);
            return true;
        }
        loadSettings();
        sender.sendMessage(color("&#0055ff⚡ &#00E5FFMIR-TIME &8» &#00FF66Конфигурация MirTimeHide перезагружена!"));
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("mirtime.hide.bypass")) return;

        String raw = e.getMessage().trim();
        if (!raw.startsWith("/")) return;

        String label = raw.substring(1).split("\\s+").toLowerCase();
        String baseLabel = label.contains(":") ? label.substring(label.indexOf(':') + 1) : label;

        if ((hideNamespaced && label.contains(":")) || blocked.contains(label) || blocked.contains(baseLabel)) {
            e.setCancelled(true);
            p.sendMessage(blockedMsg);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommandSend(PlayerCommandSendEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("mirtime.hide.bypass")) return;

        e.getCommands().removeIf(cmd -> {
            String lower = cmd.toLowerCase();
            String base = lower.contains(":") ? lower.substring(lower.indexOf(':') + 1) : lower;
            return (hideNamespaced && lower.contains(":")) || blocked.contains(lower) || blocked.contains(base);
        });
    }

    public static String color(String text) {
        if (text == null) return "";
        Matcher m = Pattern.compile("&#([A-Fa-f0-9]{6})").matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            StringBuilder rep = new StringBuilder("§x");
            for (char c : m.group(1).toCharArray()) rep.append('§').append(c);
            m.appendReplacement(sb, rep.toString());
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }
}
