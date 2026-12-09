package com.zs.tags;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class TagsCommand implements CommandExecutor, TabCompleter {

    private final ZSTags plugin;

    public TagsCommand(ZSTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        TagManager tm = plugin.tags();

        if (args.length == 0) {
            if (!(s instanceof Player p)) {
                s.sendMessage(plugin.msg("player-only"));
                return true;
            }
            if (!p.hasPermission("zstags.use")) {
                s.sendMessage(plugin.msg("no-permission"));
                return true;
            }
            new TagsMenu(plugin, p).open();
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("help")) {
            help(s);
            return true;
        }

        if (sub.equals("reload")) {
            if (!s.hasPermission("zstags.admin")) {
                s.sendMessage(plugin.msg("no-permission"));
                return true;
            }
            plugin.reloadAll();
            s.sendMessage(plugin.msg("reloaded"));
            return true;
        }

        if (sub.equals("list")) {
            Player p = s instanceof Player pl ? pl : null;
            s.sendMessage(plugin.msg("list-header",
                    "owned", p == null ? "-" : String.valueOf(tm.owned(p)),
                    "total", String.valueOf(tm.all().size())));
            for (Tag t : tm.all()) {
                String state = p == null ? "" : (tm.has(p, t) ? "&a✔" : "&c✘");
                s.sendMessage(plugin.msg("list-line", "display", tm.tagRaw(t), "id", t.id(), "state", state));
            }
            return true;
        }

        if (sub.equals("remove") || sub.equals("quitar") || sub.equals("clear")) {
            if (!(s instanceof Player p)) {
                s.sendMessage(plugin.msg("player-only"));
                return true;
            }
            if (tm.getTag(p.getUniqueId()) == null) {
                s.sendMessage(plugin.msg("no-tag"));
                return true;
            }
            plugin.removeTag(p);
            return true;
        }

        if (sub.equals("force")) {
            if (!s.hasPermission("zstags.admin")) {
                s.sendMessage(plugin.msg("no-permission"));
                return true;
            }
            if (args.length < 3) {
                s.sendMessage(plugin.msg("usage-force"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                s.sendMessage(plugin.msg("player-not-found"));
                return true;
            }
            if (args[2].equalsIgnoreCase("none")) {
                tm.clear(target);
                tm.updateTab(target);
                s.sendMessage(plugin.msg("forced-removed", "player", target.getName()));
                return true;
            }
            Tag t = tm.get(args[2]);
            if (t == null) {
                s.sendMessage(plugin.msg("unknown-tag", "id", args[2]));
                return true;
            }
            tm.set(target, t);
            s.sendMessage(plugin.msg("forced", "player", target.getName(), "display", tm.tagRaw(t)));
            target.sendMessage(plugin.msg("forced-target", "display", tm.tagRaw(t)));
            return true;
        }

        // /tags set <tag>   o directamente   /tags <tag>
        String id = sub.equals("set") ? (args.length > 1 ? args[1] : null) : args[0];
        if (id == null) {
            help(s);
            return true;
        }
        if (!(s instanceof Player p)) {
            s.sendMessage(plugin.msg("player-only"));
            return true;
        }
        if (!p.hasPermission("zstags.use")) {
            s.sendMessage(plugin.msg("no-permission"));
            return true;
        }
        Tag t = tm.get(id);
        if (t == null) {
            s.sendMessage(plugin.msg("unknown-tag", "id", id));
            return true;
        }
        if (!tm.has(p, t)) {
            plugin.playSound(p, "deny");
            s.sendMessage(plugin.msg("locked"));
            return true;
        }
        plugin.equipTag(p, t);
        return true;
    }

    private void help(CommandSender s) {
        for (String line : plugin.getConfig().getStringList("messages.help")) {
            s.sendMessage(Text.color(plugin.tags().vars(line)));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
        TagManager tm = plugin.tags();
        List<String> out = new ArrayList<>();

        if (args.length == 1) {
            out.add("set");
            out.add("remove");
            out.add("list");
            out.add("help");
            if (s.hasPermission("zstags.admin")) {
                out.add("force");
                out.add("reload");
            }
            return filter(out, args[0]);
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("set")) {
                for (Tag t : tm.all()) {
                    if (!(s instanceof Player p) || tm.has(p, t)) out.add(t.id());
                }
                return filter(out, args[1]);
            }
            if (args[0].equalsIgnoreCase("force") && s.hasPermission("zstags.admin")) {
                for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
                return filter(out, args[1]);
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("force") && s.hasPermission("zstags.admin")) {
            out.add("none");
            for (Tag t : tm.all()) out.add(t.id());
            return filter(out, args[2]);
        }

        return out;
    }

    private List<String> filter(List<String> options, String arg) {
        List<String> res = new ArrayList<>();
        String a = arg.toLowerCase();
        for (String o : options) {
            if (o.toLowerCase().startsWith(a)) res.add(o);
        }
        return res;
    }
}
