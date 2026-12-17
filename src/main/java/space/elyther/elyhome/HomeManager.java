package space.elyther.elyhome;

import net.luckperms.api.LuckPerms;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.List;

public final class HomeManager {
    private final JavaPlugin plugin;
    private final HomeStorage storage;
    private final LuckPerms luckPerms;
    public HomeManager(JavaPlugin plugin, HomeStorage storage, LuckPerms luckPerms) {
        this.plugin = plugin; this.storage = storage; this.luckPerms = luckPerms;
    }
    public List<Home> list(Player p) { return storage.list(p.getUniqueId()); }
    public int limit(Player p) {
        if (p.hasPermission("elyhome.admin")) return Integer.MAX_VALUE;
        String group = "default";
        if (luckPerms != null) {
            var user = luckPerms.getUserManager().getUser(p.getUniqueId());
            if (user != null) group = user.getPrimaryGroup().toLowerCase();
        }
        return plugin.getConfig().getInt("group-limits." + group, plugin.getConfig().getInt("default-limit", 1));
    }
    public Home find(Player p, String name) {
        return list(p).stream().filter(h -> h.name().equalsIgnoreCase(name)).findFirst().orElse(null);
    }
    public boolean set(Player p, String name, Location loc) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,16}")) return false;
        boolean exists = find(p, name) != null;
        if (!exists && list(p).size() >= limit(p)) return false;
        return storage.save(p.getUniqueId(), name, loc);
    }
    public boolean delete(Player p, String name) { return storage.delete(p.getUniqueId(), name); }
}
