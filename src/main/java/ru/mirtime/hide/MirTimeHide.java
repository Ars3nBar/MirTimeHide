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

    private final Set<String> allowed = new HashSet<>();
    private final Set<String> blocked = new HashSet<>();
    private boolean blockAllByDefault;
    private boolean hideNamespaced;
    private String blockedMsg;
    private String plMsg;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        if (getCommand("mthide") != null) {
            getCommand("mthide").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("MirTimeHide v1.0.0 (Белый/чёрный список команд Mir-Time) запущен!");
    }

    private void loadSettings() {
        reloadConfig();
        allowed.clear();
        blocked.clear();
        blockAllByDefault = false;

        List<String> list = getConfig().getStringList("commands");
        for (String raw : list) {
            if (raw == null || raw.isBlank()) continue;
            String s = raw.toLowerCase().trim();
            if (s.equals("*")) {
                blockAllByDefault = true;
            } else if (s.startsWith("!")) {
                allowed.add(s.substring(1).trim());
            } else {
                blocked.add(s);
            }
        }
        hideNamespaced = getConfig().getBoolean("hide-namespaced-commands", true);
        blockedMsg = color(getConfig().getString("blocked-message", "&#0055ff⚡ &#00E5FFMIR-TIME &8» &cНеизвестная или недоступная команда!"));
        plMsg = color(getConfig().getString("pl-message", "&fPlugins (0):"));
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

    private boolean isCommandBlocked(String rawLabel) {
        String label = rawLabel.toLowerCase();
        String base = label.contains(":") ? label.substring(label.indexOf(':') + 1) : label;

        if (hideNamespaced && label.contains(":")) {
            return !allowed.contains(label);
        }
        if (allowed.contains(label) || allowed.contains(base)) {
            return false;
        }
        if (blocked.contains(label) || blocked.contains(base)) {
            return true;
        }
        return blockAllByDefault;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("mirtime.hide.bypass")) return;

        String raw = e.getMessage().trim();
        if (!raw.startsWith("/")) return;

        String label = raw.substring(1).split("\\s+")[0].toLowerCase();
        if (label.equals("pl") || label.equals("plugins") || label.equals("bukkit:pl") || label.equals("bukkit:plugins")) {
            if (!allowed.contains("pl") && !allowed.contains("plugins")) {
                e.setCancelled(true);
                p.sendMessage(plMsg);
                return;
            }
        }

        if (isCommandBlocked(label)) {
            e.setCancelled(true);
            p.sendMessage(blockedMsg);
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommandSend(PlayerCommandSendEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("mirtime.hide.bypass")) return;

        e.getCommands().removeIf(this::isCommandBlocked);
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
