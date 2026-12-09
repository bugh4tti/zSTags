package com.zs.tags;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TagsMenu implements InventoryHolder {

    private static final List<Integer> DEFAULT_SLOTS = new ArrayList<>();

    static {
        for (int row = 1; row <= 4; row++) {
            for (int col = 1; col <= 7; col++) {
                DEFAULT_SLOTS.add(row * 9 + col);
            }
        }
    }

    private final ZSTags plugin;
    private final Player player;
    private final Inventory inventory;
    private final Map<Integer, String> actions = new HashMap<>();
    private final Map<Integer, String> tagSlots = new HashMap<>();
    private int page = 0;

    public TagsMenu(ZSTags plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        FileConfiguration c = plugin.getConfig();
        int rows = Math.max(1, Math.min(6, c.getInt("menu.rows", 6)));
        String title = Text.color(plugin.tags().vars(c.getString("menu.title", "&8▪ Menú de Tags ▪")));
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        render();
        player.openInventory(inventory);
    }

    private Material material(String name, Material def) {
        Material m = name == null ? null : Material.matchMaterial(name);
        return m == null ? def : m;
    }

    private ItemStack simple(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private void render() {
        FileConfiguration c = plugin.getConfig();
        TagManager tm = plugin.tags();

        inventory.clear();
        actions.clear();
        tagSlots.clear();

        if (c.getBoolean("menu.filler.enabled", false)) {
            ItemStack filler = simple(material(c.getString("menu.filler.material"), Material.GRAY_STAINED_GLASS_PANE), " ");
            for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);
        }

        List<Integer> slots = c.getIntegerList("menu.tag-slots");
        if (slots.isEmpty()) slots = DEFAULT_SLOTS;

        Collection<Tag> allTags = tm.all();
        List<Tag> all = new ArrayList<>(allTags);
        int per = slots.size();
        int pages = Math.max(1, (int) Math.ceil(all.size() / (double) per));
        page = Math.max(0, Math.min(page, pages - 1));

        Tag current = tm.getTag(player.getUniqueId());
        Material lockedMat = material(c.getString("menu.locked-material"), Material.BLACK_CONCRETE);

        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= all.size()) break;
            int slot = slots.get(i);
            if (slot < 0 || slot >= inventory.getSize()) continue;

            Tag t = all.get(idx);
            boolean owned = tm.has(player, t);
            boolean selected = current != null && current.id().equals(t.id());
            String state = selected ? "selected" : (owned ? "available" : "locked");
            String status = c.getString("messages.status-" + state, "");
            Map<String, String> v = tm.tagVars(t, status);

            ItemStack item = new ItemStack(owned ? t.material() : lockedMat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(Text.color(tm.replace(tm.itemName(state), v)));
                meta.setLore(tm.lore(player, t, status));
                meta.addItemFlags(ItemFlag.values());
                if (selected && c.getBoolean("menu.selected-glow", true)) {
                    meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                }
                item.setItemMeta(meta);
            }
            inventory.setItem(slot, item);
            tagSlots.put(slot, t.id());
        }

        Map<String, String> nv = new HashMap<>();
        nv.put("player", player.getName());
        nv.put("page", String.valueOf(page + 1));
        nv.put("pages", String.valueOf(pages));
        nv.put("owned", String.valueOf(tm.owned(player)));
        nv.put("total", String.valueOf(all.size()));
        nv.put("tag", current == null ? c.getString("messages.no-tag-name", "&cNinguno") : tm.tagRaw(current));

        place("close", nv, "close");
        place("info", nv, null);
        place("remove", nv, "remove");
        if (page > 0) place("previous", nv, "prev");
        if (page < pages - 1) place("next", nv, "next");
    }

    private void place(String key, Map<String, String> vars, String action) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("menu.items." + key);
        if (s == null || !s.getBoolean("enabled", true)) return;
        int slot = s.getInt("slot", -1);
        if (slot < 0 || slot >= inventory.getSize()) return;

        TagManager tm = plugin.tags();
        ItemStack item = new ItemStack(material(s.getString("material"), Material.STONE));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (key.equals("info") && meta instanceof SkullMeta sm) {
                sm.setOwningPlayer(player);
            }
            meta.setDisplayName(Text.color(tm.replace(s.getString("name", key), vars)));
            meta.setLore(tm.lines(player, s.getStringList("lore"), vars));
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
    }

    public void click(int slot) {
        TagManager tm = plugin.tags();
        String action = actions.get(slot);

        if (action != null) {
            plugin.playSound(player, "click");
            switch (action) {
                case "close" -> player.closeInventory();
                case "prev" -> {
                    page--;
                    render();
                }
                case "next" -> {
                    page++;
                    render();
                }
                case "remove" -> {
                    if (tm.getTag(player.getUniqueId()) == null) {
                        player.sendMessage(plugin.msg("no-tag"));
                    } else {
                        plugin.removeTag(player);
                        render();
                    }
                }
                default -> {
                }
            }
            return;
        }

        String id = tagSlots.get(slot);
        if (id == null) return;
        Tag t = tm.get(id);
        if (t == null) return;

        if (!tm.has(player, t)) {
            plugin.playSound(player, "deny");
            player.sendMessage(plugin.msg("locked"));
            return;
        }

        Tag current = tm.getTag(player.getUniqueId());
        if (current != null && current.id().equals(t.id())) {
            plugin.removeTag(player);
        } else {
            plugin.equipTag(player, t);
        }
        render();
    }
            }
