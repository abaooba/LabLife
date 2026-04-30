package edu.uchicago.ucls.lablife.controllers.map;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoomRepository {

    private static final Path DB_PATH = Paths.get("database", "lablife.db");
    private static final String JDBC_URL = "jdbc:sqlite:" + DB_PATH.toAbsolutePath();

    public List<Room> findAll() {
        return query("SELECT id, name, room_number, building, floor, category, description, photo_path, map_x, map_y "
                   + "FROM rooms ORDER BY name");
    }

    public List<Room> search(String term) {
        if (term == null || term.isBlank()) return findAll();
        String like = "%" + term.trim().toLowerCase() + "%";
        String sql = "SELECT id, name, room_number, building, floor, category, description, photo_path, map_x, map_y "
                   + "FROM rooms WHERE LOWER(name) LIKE ? OR LOWER(room_number) LIKE ? "
                   + "OR LOWER(building) LIKE ? OR LOWER(category) LIKE ? ORDER BY name";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                return readAll(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return List.of();
        }
    }

    private List<Room> query(String sql) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return readAll(rs);
        } catch (SQLException e) {
            e.printStackTrace();
            return List.of();
        }
    }

    private List<Room> readAll(ResultSet rs) throws SQLException {
        List<Room> out = new ArrayList<>();
        while (rs.next()) {
            Integer floor = (Integer) rs.getObject("floor");
            Double mx = (Double) rs.getObject("map_x");
            Double my = (Double) rs.getObject("map_y");
            out.add(new Room(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("room_number"),
                rs.getString("building"),
                floor,
                rs.getString("category"),
                rs.getString("description"),
                rs.getString("photo_path"),
                mx,
                my
            ));
        }
        return out;
    }

    private Connection connect() throws SQLException {
        if (!Files.exists(DB_PATH)) {
            throw new SQLException("Database not found at " + DB_PATH.toAbsolutePath()
                + ". Initialize it with database/rooms-schema.sql.");
        }
        return DriverManager.getConnection(JDBC_URL);
    }
}
