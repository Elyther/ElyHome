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

        File database = new File(
                plugin.getDataFolder(),
                "homes.db"
        );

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
                    created_at INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (uuid, name)
                )
            """);

            try {
                statement.executeUpdate("""
                    ALTER TABLE homes
                    ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0
                """);
            } catch (SQLException ignored) {
            }

            statement.executeUpdate("""
                UPDATE homes
                SET created_at = rowid
                WHERE created_at = 0
            """);
        }
    }

    private World loadWorld(String worldName) {

        World world = Bukkit.getWorld(worldName);

        if (world != null) {
            return world;
        }

        File folder = new File(
                Bukkit.getWorldContainer(),
                worldName
        );

        if (!new File(folder, "level.dat").exists()) {
            return null;
        }

        try {
            return Bukkit.createWorld(
                    new WorldCreator(worldName)
            );

        } catch (Exception e) {

            plugin.getLogger().warning(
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
            ORDER BY created_at ASC, rowid ASC
        """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    World world = loadWorld(
                            rs.getString("world")
                    );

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
            plugin.getLogger().severe(e.getMessage());
        }

        return homes;
    }

    public Home find(UUID uuid, String name) {

        return list(uuid).stream()
                .filter(home ->
                        home.name().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public boolean hasHomes(UUID uuid) {

        String sql = """
            SELECT 1 FROM homes
            WHERE uuid = ?
            LIMIT 1
        """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            plugin.getLogger().severe(e.getMessage());
            return false;
        }
    }

    public boolean save(
            UUID uuid,
            String name,
            Location location
    ) {

        String sql = """
            INSERT INTO homes
            (uuid, name, world, x, y, z, yaw, pitch, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)

            ON CONFLICT(uuid, name) DO UPDATE SET
            world = excluded.world,
            x = excluded.x,
            y = excluded.y,
            z = excluded.z,
            yaw = excluded.yaw,
            pitch = excluded.pitch
        """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.setString(3, location.getWorld().getName());
            ps.setDouble(4, location.getX());
            ps.setDouble(5, location.getY());
            ps.setDouble(6, location.getZ());
            ps.setFloat(7, location.getYaw());
            ps.setFloat(8, location.getPitch());
            ps.setLong(9, System.currentTimeMillis());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            plugin.getLogger().severe(e.getMessage());
            return false;
        }
    }

    public boolean delete(UUID uuid, String name) {

        String sql = """
            DELETE FROM homes
            WHERE uuid = ? AND name = ? COLLATE NOCASE
        """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, uuid.toString());
            ps.setString(2, name);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            plugin.getLogger().severe(e.getMessage());
            return false;
        }
    }

    public boolean rename(
            UUID uuid,
            String oldName,
            String newName
    ) {

        String sql = """
            UPDATE homes
            SET name = ?
            WHERE uuid = ? AND name = ? COLLATE NOCASE
        """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, newName);
            ps.setString(2, uuid.toString());
            ps.setString(3, oldName);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            plugin.getLogger().severe(e.getMessage());
            return false;
        }
    }

    public void close() {

        if (connection != null) {

            try {
                connection.close();

            } catch (SQLException e) {
                plugin.getLogger().warning(e.getMessage());
            }
        }
    }
}
