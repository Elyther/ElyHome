package space.elyther.elyhome;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class HomeManager {

    private static final Pattern NAME_PATTERN =
            Pattern.compile("[A-Za-z0-9_-]{1,16}");

    private final JavaPlugin plugin;
    private final HomeStorage storage;

    public HomeManager(JavaPlugin plugin, HomeStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    public List<Home> list(Player player) {
        return storage.list(player.getUniqueId());
    }

    public List<Home> list(UUID uuid) {
        return storage.list(uuid);
    }

    public Home find(Player player, String name) {
        return storage.find(player.getUniqueId(), name);
    }

    public Home find(UUID uuid, String name) {
        return storage.find(uuid, name);
    }

    public boolean delete(Player player, String name) {
        return storage.delete(player.getUniqueId(), name);
    }

    public boolean rename(Player player, String oldName, String newName) {

        if (newName == null ||
                !NAME_PATTERN.matcher(newName).matches()) {
            return false;
        }

        if (find(player, oldName) == null) return false;

        if (!oldName.equalsIgnoreCase(newName)
                && find(player, newName) != null) {
            return false;
        }

        return storage.rename(
                player.getUniqueId(),
                oldName,
                newName
        );
    }

    public int limit(Player player) {

        if (plugin.getConfig().getBoolean("admin-bypass", true)
                && player.hasPermission("elyhome.admin")) {
            return Integer.MAX_VALUE;
        }

        String group = getPrimaryGroup(player);

        int limit = plugin.getConfig().getInt(
                "home-limits." + group, -1
        );

        if (limit >= 0) {
            return limit;
        }

        return plugin.getConfig().getInt(
                "home-limits.default", 1
        );
    }

    private String getPrimaryGroup(Player player) {

        try {
            LuckPerms luckPerms = LuckPermsProvider.get();

            var user = luckPerms.getUserManager()
                    .getUser(player.getUniqueId());

            if (user != null) {
                return user.getPrimaryGroup()
                        .toLowerCase(Locale.ROOT);
            }

        } catch (IllegalStateException ignored) {
        }

        return "default";
    }

    public boolean canUseHome(Player player, String name) {

        if (plugin.getConfig().getBoolean("admin-bypass", true)
                && player.hasPermission("elyhome.admin")) {
            return true;
        }

        List<Home> homes = list(player);

        int limit = limit(player);

        for (int i = 0; i < homes.size(); i++) {

            if (homes.get(i).name().equalsIgnoreCase(name)) {
                return i < limit;
            }
        }

        return false;
    }

    public boolean set(
            Player player,
            String name,
            Location location
    ) {

        if (name == null ||
                !NAME_PATTERN.matcher(name).matches()) {
            return false;
        }

        if (location.getWorld() == null) {
            return false;
        }

        List<Home> homes = list(player);

        boolean updating = homes.stream()
                .anyMatch(h -> h.name().equalsIgnoreCase(name));

        if (!updating && homes.size() >= limit(player)) {
            return false;
        }

        return storage.save(
                player.getUniqueId(),
                name,
                location
        );
    }
}
