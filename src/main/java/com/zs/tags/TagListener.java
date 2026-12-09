package com.zs.tags;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public class TagListener implements Listener {

    private final ZSTags plugin;

    public TagListener(ZSTags plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            TagManager tm = plugin.tags();
            Tag t = tm.getTag(p.getUniqueId());
            if (t != null && plugin.getConfig().getBoolean("settings.validate-on-join", true) && !tm.has(p, t)) {
                tm.clear(p);
            }
            tm.updateTab(p);
        }, 20L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        if (!plugin.getConfig().getBoolean("formats.chat.enabled", true)) return;
        e.setFormat(plugin.tags().chatFormat(e.getPlayer()));
    }
}
