package com.zs.tags;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ZSTags extends JavaPlugin {

    private TagManager tagManager;
    private boolean papi;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        papi = getServer().getPluginManager().getPlugin("PlaceholderAPI") != null;

        tagManager = new TagManager(this);
        tagManager.load();

        getServer().getPluginManager().registerEvents(new TagListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        TagsCommand cmd = new TagsCommand(this);
        PluginCommand pc = getCommand("zstags");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }

        if (papi) {
            new TagsExpansion(this).register();
            getLogger().info("PlaceholderAPI detectado: placeholders %zstags_*% registrados.");
        }

        for (Player p : Bukkit.getOnlinePlayers()) tagManager.updateTab(p);
    }

    @Override
    public void onDisable() {
        if (tagManager != null) tagManager.saveData();
    }

    public TagManager tags() {
        return tagManager;
    }

    public boolean hasPapi() {
        return papi;
    }

    public void reloadAll() {
        reloadConfig();
        tagManager.load();
        for (Player p : Bukkit.getOnlinePlayers()) tagManager.updateTab(p);
    }

    /** Mensaje de config.yml con {prefix}, variables globales y extras (clave, valor, clave, valor...). */
    public String msg(String key, String... kv) {
        String s = getConfig().getString("messages." + key, "&cFalta el mensaje: " + key);
        s = s.replace("{prefix}", getConfig().getString("messages.prefix", ""));
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", kv[i + 1]);
        }
        return Text.color(tagManager.vars(s));
    }

    public void playSound(Player p, String path) {
        String key = getConfig().getString("menu.sounds." + path, "");
        if (key == null || key.isBlank()) return;
        NamespacedKey nk = NamespacedKey.fromString(key.toLowerCase());
        if (nk == null) return;
        Sound sound = Registry.SOUNDS.get(nk);
        if (sound != null) p.playSound(p.getLocation(), sound, 1f, 1f);
    }

    public void equipTag(Player p, Tag t) {
        tagManager.set(p, t);
        String display = tagManager.tagRaw(t);
        p.sendMessage(msg("equipped", "display", display));
        p.sendTitle(msg("equipped-title"), msg("equipped-subtitle", "display", display), 5, 35, 10);
        playSound(p, "equip");
    }

    public void removeTag(Player p) {
        tagManager.clear(p);
        tagManager.updateTab(p);
        p.sendMessage(msg("removed"));
        playSound(p, "click");
    }
}
