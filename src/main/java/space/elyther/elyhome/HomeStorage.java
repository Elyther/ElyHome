package space.elyther.elyhome;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HomeStorage {

    private final JavaPlugin plugin;
    private Connection connection;

    public HomeStorage(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void open() throws SQLException {
        File database = new File(plugin.getDataFolder(), "homes.db");
        plugin.getDataFolder().mkdirs();

        connection = DriverManager.getConnection(
                "jdbc:sqlite:" + database.getAbsolutePath()
        );

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS homes (
                    uuid TEXT NOT NULL,
                    name TEXT NOT NULL COLLATE NOCASE,
                    world TEXT NOT NULL,
                    x REAL NOT NULL,
                    y REAL NOT NULL,
                    z REAL NOT NULL,
                    yaw REAL NOT NULL,
                    pitch REAL NOT NULL,
                    PRIMARY KEY (uuid, name)
                )
            """);
        }
    }

    private World loadWorld(String worldName) {

        World world = Bukkit.getWorld(worldName);

        if (world != null) {
            return world;
        }

        File worldFolder = new File(
                Bukkit.getWorldContainer(),
                worldName
        );

        File levelFile = new File(worldFolder, "level.dat");

        if (!levelFile.exists()) {
            plugin.getLogger().warning(
                    "Ev dünyası bulunamadı: " + worldName
            );
            return null;
        }

        try {
            return Bukkit.createWorld(new WorldCreator(worldName));
        } catch (Exception e) {
            plugin.getLogger().severe(
                    "Dünya yüklenemedi: " + worldName
            );
            return null;
        }
    }

    public List<Home> list(UUID uuid) {
        List<Home> homes = new ArrayList<>();

        String sql = """
            SELECT name, world, x, y, z, yaw, pitch
            FROM homes
            WHERE uuid = ?
            ORDER BY name
        """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    String worldName = rs.getString("world");
                    World world = loadWorld(worldName);

                    if (world == null) {
                        continue;
                    }

                    Location location = new Location(
                            world,
                            rs.getDouble("x"),
                            rs.getDouble("y"),
                            rs.getDouble("z"),
                            rs.getFloat("yaw"),
                            rs.getFloat("pitch")
                    );

                    homes.add(new Home(
                            rs.getString("name"),
                            location
                    ));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe(
                    "Evler yüklenemedi: " + e.getMessage()
            );
        }

        return homes;
    }

    public Home find(UUID uuid, String name) {
        return list(uuid).stream()
                .filter(home -> home.name().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public boolean save(UUID uuid, String name, Location location) {
        String sql = """
            INSERT INTO homes
            (uuid, name, world, x, y, z, yaw, pitch)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid, name) DO UPDATE SET
            world=excluded.world,
            x=excluded.x,
            y=excluded.y,
            z=excluded.z,
            yaw=excluded.yaw,
            pitch=excluded.pitch
        """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.setString(3, location.getWorld().getName());
            ps.setDouble(4, location.getX());
            ps.setDouble(5, location.getY());
            ps.setDouble(6, location.getZ());
            ps.setFloat(7, location.getYaw());
            ps.setFloat(8, location.getPitch());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            plugin.getLogger().severe(
                    "Ev kaydedilemedi: " + e.getMessage()
            );
            return false;
        }
    }

    public boolean delete(UUID uuid, String name) {
        String sql = "DELETE FROM homes WHERE uuid = ? AND name = ? COLLATE NOCASE";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            plugin.getLogger().severe(
                    "Ev silinemedi: " + e.getMessage()
            );
            return false;
        }
    }

    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                plugin.getLogger().warning(
                        "Veritabanı kapatılamadı: " + e.getMessage()
                );
            }
        }
    }
}
