package com.zs.tags;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TagManager {

    private final ZSTags plugin;
    private final Map<String, Tag> tags = new LinkedHashMap<>();
    private final Map<String, Category> categories = new HashMap<>();
    private List<String> globalLore = new ArrayList<>();
    private YamlConfiguration tagsCfg;
    private YamlConfiguration data;
    private File dataFile;

    public TagManager(ZSTags plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Carga / guardado
    // ------------------------------------------------------------------

    public void load() {
        File f = new File(plugin.getDataFolder(), "tags.yml");
        if (!f.exists()) plugin.saveResource("tags.yml", false);
        tagsCfg = YamlConfiguration.loadConfiguration(f);
        tags.clear();
        categories.clear();

        globalLore = tagsCfg.getStringList("lore-template");

        ConfigurationSection cs = tagsCfg.getConfigurationSection("categories");
        if (cs != null) {
            for (String key : cs.getKeys(false)) {
                ConfigurationSection s = cs.getConfigurationSection(key);
                if (s == null) continue;
                String id = key.toLowerCase();
                categories.put(id, new Category(id, s.getString("label", key), s.getString("obtain", ""),
                        s.isList("lore") ? s.getStringList("lore") : null));
            }
        }

        ConfigurationSection ts = tagsCfg.getConfigurationSection("tags");
        if (ts != null) {
            for (String key : ts.getKeys(false)) {
                ConfigurationSection s = ts.getConfigurationSection(key);
                if (s == null) continue;
                String id = key.toLowerCase();
                Material mat = Material.matchMaterial(s.getString("material", "NAME_TAG"));
                if (mat == null) mat = Material.NAME_TAG;
                tags.put(id, new Tag(
                        id,
                        s.getString("name", key),
                        s.getString("category", "").toLowerCase(),
                        s.getString("display", s.getString("name", key)),
                        mat,
                        s.getString("permission", "zstags.tag." + id),
                        s.contains("obtain") ? s.getString("obtain") : null,
                        s.isList("lore") ? s.getStringList("lore") : null));
            }
        }

        dataFile = new File(plugin.getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        plugin.getLogger().info("Tags cargados: " + tags.size());
    }

    public void saveData() {
        if (data == null) return;
        try {
            data.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("No se pudo guardar data.yml: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Acceso a tags
    // ------------------------------------------------------------------

    public Collection<Tag> all() {
        return tags.values();
    }

    public Tag get(String id) {
        return id == null ? null : tags.get(id.toLowerCase());
    }

    public Tag getTag(UUID uuid) {
        return get(data.getString("players." + uuid));
    }

    public boolean has(Player p, Tag t) {
        return p.hasPermission(t.permission()) || p.hasPermission("zstags.tag.*");
    }

    public int owned(Player p) {
        int n = 0;
        for (Tag t : tags.values()) if (has(p, t)) n++;
        return n;
    }

    public void set(Player p, Tag t) {
        data.set("players." + p.getUniqueId(), t.id());
        saveData();
        updateTab(p);
    }

    public void clear(Player p) {
        data.set("players." + p.getUniqueId(), null);
        saveData();
    }

    // ------------------------------------------------------------------
    // Variables y textos
    // ------------------------------------------------------------------

    private Map<String, String> globalVars() {
        Map<String, String> m = new HashMap<>();
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("variables");
        if (s != null) {
            for (String k : s.getKeys(false)) m.put(k, s.getString(k, ""));
        }
        return m;
    }

    /** Reemplaza {variables}. Dos pasadas para que una variable pueda contener otra. */
    public String replace(String text, Map<String, String> extra) {
        Map<String, String> all = globalVars();
        if (extra != null) all.putAll(extra);
        String out = text == null ? "" : text;
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<String, String> e : all.entrySet()) {
                out = out.replace("{" + e.getKey() + "}", e.getValue());
            }
        }
        return out;
    }

    public String vars(String text) {
        return replace(text, null);
    }

    /** Display del tag con el formato de formats.tag (sin colorear). */
    public String tagRaw(Tag t) {
        String wrap = plugin.getConfig().getString("formats.tag", "{display}");
        return wrap.replace("{display}", t.display()) + "&r";
    }

    public Map<String, String> tagVars(Tag t, String status) {
        Category c = categories.get(t.category());
        Map<String, String> m = new HashMap<>();
        m.put("id", t.id());
        m.put("name", t.name());
        m.put("display", t.display());
        m.put("preview", tagRaw(t));
        m.put("category", c != null ? c.id() : t.category());
        m.put("category-label", c != null ? c.label() : t.category());
        m.put("obtain", t.obtain() != null ? t.obtain() : (c != null ? c.obtain() : ""));
        m.put("permission", t.permission());
        m.put("status", status == null ? "" : status);
        return m;
    }

    public String categoryLabel(Tag t) {
        Category c = categories.get(t.category());
        return c != null ? c.label() : t.category();
    }

    public String itemName(String state) {
        return tagsCfg.getString("item-names." + state, "&f{name}");
    }

    /** Aplica variables y colores a una lista de líneas. Borra líneas que quedaron vacías por una variable. */
    public List<String> lines(Player p, List<String> src, Map<String, String> v) {
        List<String> out = new ArrayList<>();
        for (String line : src) {
            String r = replace(line, v);
            if (plugin.hasPapi() && p != null) r = PapiHook.apply(p, r);
            String colored = Text.color(r);
            if (!line.isBlank() && ChatColor.stripColor(colored).isBlank()) continue;
            out.add(colored);
        }
        return out;
    }

    public List<String> lore(Player p, Tag t, String status) {
        Category c = categories.get(t.category());
        List<String> base;
        if (t.lore() != null) base = t.lore();
        else if (c != null && c.lore() != null) base = c.lore();
        else base = globalLore;
        return lines(p, base, tagVars(t, status));
    }

    // ------------------------------------------------------------------
    // Tab y chat
    // ------------------------------------------------------------------

    private String build(Player p, String format, String playerToken, String messageToken) {
        Tag t = getTag(p.getUniqueId());
        String f = format;
        if (t == null) {
            f = f.replace("{tag} ", "").replace(" {tag}", "").replace("{tag}", "");
        } else {
            f = f.replace("{tag}", tagRaw(t));
        }
        f = f.replace("{player}", playerToken);
        if (messageToken != null) f = f.replace("{message}", messageToken);
        f = vars(f);
        if (plugin.hasPapi()) f = PapiHook.apply(p, f);
        return Text.color(f);
    }

    public void updateTab(Player p) {
        if (!plugin.getConfig().getBoolean("formats.tab.enabled", true)) return;
        String name = build(p, plugin.getConfig().getString("formats.tab.format", "{player} {tag}"),
                p.getName(), null);
        p.setPlayerListName(name);
    }

    public String chatFormat(Player p) {
        String f = build(p, plugin.getConfig().getString("formats.chat.format", "{tag} &f{player}&8: &7{message}"),
                "\u0001", "\u0002");
        return f.replace("%", "%%").replace("\u0001", "%1$s").replace("\u0002", "%2$s");
    }
          }
