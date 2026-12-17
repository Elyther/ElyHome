package space.elyther.elyhome;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.sql.*;
import java.util.*;

public final class HomeStorage {
    private final JavaPlugin plugin;
    private Connection db;
    public HomeStorage(JavaPlugin plugin) { this.plugin = plugin; }

    public void initialize() throws SQLException {
        File dir = plugin.getDataFolder();
        if (!dir.exists() && !dir.mkdirs()) throw new SQLException("Cannot create data folder");
        db = DriverManager.getConnection("jdbc:sqlite:" + new File(dir, "homes.db"));
        try (Statement st = db.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS homes (uuid TEXT NOT NULL, name TEXT NOT NULL COLLATE NOCASE, world TEXT NOT NULL, x REAL, y REAL, z REAL, yaw REAL, pitch REAL, PRIMARY KEY(uuid,name))");
        }
    }
    public synchronized List<Home> list(UUID uuid) {
        List<Home> out = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement("SELECT * FROM homes WHERE uuid=? ORDER BY name")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    World w = Bukkit.getWorld(rs.getString("world"));
                    if (w != null) out.add(new Home(rs.getString("name"), new Location(w, rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw"), rs.getFloat("pitch"))));
                }
            }
        } catch (SQLException e) { plugin.getLogger().warning(e.getMessage()); }
        return out;
    }
    public synchronized boolean save(UUID uuid, String name, Location l) {
        String sql = "INSERT INTO homes VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(uuid,name) DO UPDATE SET world=excluded.world,x=excluded.x,y=excluded.y,z=excluded.z,yaw=excluded.yaw,pitch=excluded.pitch";
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            ps.setString(1, uuid.toString()); ps.setString(2, name); ps.setString(3, l.getWorld().getName());
            ps.setDouble(4, l.getX()); ps.setDouble(5, l.getY()); ps.setDouble(6, l.getZ());
            ps.setFloat(7, l.getYaw()); ps.setFloat(8, l.getPitch()); ps.executeUpdate(); return true;
        } catch (SQLException e) { plugin.getLogger().warning(e.getMessage()); return false; }
    }
    public synchronized boolean delete(UUID uuid, String name) {
        try (PreparedStatement ps = db.prepareStatement("DELETE FROM homes WHERE uuid=? AND name=?")) {
            ps.setString(1, uuid.toString()); ps.setString(2, name); return ps.executeUpdate() > 0;
        } catch (SQLException e) { plugin.getLogger().warning(e.getMessage()); return false; }
    }
    public void close() { try { if (db != null) db.close(); } catch (SQLException ignored) {} }
}
