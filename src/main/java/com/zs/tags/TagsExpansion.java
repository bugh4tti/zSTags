package com.zs.tags;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class TagsExpansion extends PlaceholderExpansion {

    private final ZSTags plugin;

    public TagsExpansion(ZSTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "zstags";
    }

    @Override
    public String getAuthor() {
        return "SoyBughatti";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";
        TagManager tm = plugin.tags();
        Tag t = tm.getTag(player.getUniqueId());

        switch (params.toLowerCase()) {
            case "tag":
                return t == null ? "" : Text.color(tm.tagRaw(t));
            case "tag_display":
                return t == null ? "" : Text.color(t.display()) + ChatColor.RESET;
            case "tag_name":
                return t == null
                        ? Text.color(plugin.getConfig().getString("messages.no-tag-name", "&cNinguno"))
                        : t.name();
            case "tag_id":
                return t == null ? "none" : t.id();
            case "tag_category":
                return t == null ? "" : tm.categoryLabel(t);
            case "tag_has":
                return String.valueOf(t != null);
            case "tag_owned": {
                Player online = player.getPlayer();
                return online == null ? "0" : String.valueOf(tm.owned(online));
            }
            case "tag_total":
                return String.valueOf(tm.all().size());
            default:
                return null;
        }
    }
}
