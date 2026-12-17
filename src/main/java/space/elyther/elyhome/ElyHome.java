package space.elyther.elyhome;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import java.sql.SQLException;

public final class ElyHome extends JavaPlugin {
    private HomeStorage storage;
    private HomeManager manager;

    @Override public void onEnable() {
        saveDefaultConfig();
        try {
            storage = new HomeStorage(this);
            storage.initialize();
        } catch (SQLException e) {
            getLogger().severe("SQLite initialization failed: " + e.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        LuckPerms lp = null;
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null) {
            try { lp = LuckPermsProvider.get(); }
            catch (IllegalStateException ignored) { getLogger().warning("LuckPerms API unavailable."); }
        }
        manager = new HomeManager(this, storage, lp);
        HomeCommand executor = new HomeCommand(this, manager);
        getCommand("home").setExecutor(executor);
        getCommand("sethome").setExecutor(executor);
        getCommand("delhome").setExecutor(executor);
        getLogger().info("ElyHome enabled.");
    }
    @Override public void onDisable() { if (storage != null) storage.close(); }
}
