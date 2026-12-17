package space.elyther.elyhome;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;

public final class ElyHome extends JavaPlugin {

    private HomeStorage storage;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        storage = new HomeStorage(this);

        try {
            storage.open();
        } catch (SQLException e) {
            getLogger().severe("Database error: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        HomeManager manager = new HomeManager(this, storage);
        HomeCommand executor = new HomeCommand(this, manager);

        registerCommand("home", executor);
        registerCommand("sethome", executor);
        registerCommand("delhome", executor);

        getLogger().info("ElyHome enabled!");
    }

    private void registerCommand(String name, HomeCommand executor) {
        PluginCommand command = getCommand(name);

        if (command != null) {
            command.setExecutor(executor);
        } else {
            getLogger().severe("Command not found: " + name);
        }
    }

    @Override
    public void onDisable() {
        if (storage != null) {
            storage.close();
        }
    }
}
