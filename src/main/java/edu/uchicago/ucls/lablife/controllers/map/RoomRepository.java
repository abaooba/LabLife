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
import java.util.TreeSet;

public class RoomRepository {

    private static final Path DB_PATH = Paths.get("database", "lablife.db");
    private static final String JDBC_URL = "jdbc:sqlite:" + DB_PATH.toAbsolutePath();

    private static final String SELECT_COLS =
        "SELECT id, name, room_number, building, floor, category, subject, description, photo_path, panorama_path, map_x, map_y FROM rooms";

    public List<Room> findAll() {
        return query(SELECT_COLS + " ORDER BY name");
    }

    public List<Room> filter(String term, List<String> buildings, List<Integer> floors, List<String> subjects) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_COLS).append(" WHERE 1=1");

        if (term != null && !term.isBlank()) {
            String like = "%" + term.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(room_number) LIKE ? "
                     + "OR LOWER(building) LIKE ? OR LOWER(category) LIKE ? OR LOWER(subject) LIKE ?)");
            for (int i = 0; i < 5; i++) params.add(like);
        }
        appendInClause(sql, params, "building", buildings);
        appendInClause(sql, params, "floor", floors);
        appendInClause(sql, params, "subject", subjects);
        sql.append(" ORDER BY name");

        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                return readAll(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return List.of();
        }
    }

    /** Resolves a schedule's free-text room string (e.g. "BE-310", "Chemistry Lab") to a Room. */
    public Room findByLabel(String label) {
        String target = normalizeLabel(label);
        if (target.isEmpty()) return null;
        List<Room> rooms = findAll();
        for (Room r : rooms)
            if (r.roomNumber != null && normalizeLabel(r.roomNumber).equals(target)) return r;
        for (Room r : rooms)
            if (r.name != null && normalizeLabel(r.name).equals(target)) return r;
        for (Room r : rooms) {
            String num = r.roomNumber != null ? normalizeLabel(r.roomNumber) : "";
            String nm  = r.name       != null ? normalizeLabel(r.name)       : "";
            if ((!num.isEmpty() && num.contains(target)) || (!nm.isEmpty() && nm.contains(target)))
                return r;
        }
        return null;
    }

    private static String normalizeLabel(String s) {
        return s == null ? "" : s.trim().toLowerCase().replaceAll("[\\s\\-]+", "");
    }

    public List<String> distinctBuildings() {
        return distinctStrings("SELECT DISTINCT building FROM rooms WHERE building IS NOT NULL ORDER BY building");
    }

    public List<Integer> distinctFloors() {
        List<Integer> out = new ArrayList<>(new TreeSet<>(distinctIntegers(
            "SELECT DISTINCT floor FROM rooms WHERE floor IS NOT NULL ORDER BY floor")));
        return out;
    }

    public List<String> distinctSubjects() {
        return distinctStrings("SELECT DISTINCT subject FROM rooms WHERE subject IS NOT NULL ORDER BY subject");
    }

    private void appendInClause(StringBuilder sql, List<Object> params, String column, List<?> values) {
        if (values == null || values.isEmpty()) return;
        sql.append(" AND ").append(column).append(" IN (");
        for (int i = 0; i < values.size(); i++) {
            sql.append(i == 0 ? "?" : ",?");
            params.add(values.get(i));
        }
        sql.append(")");
    }

    private List<String> distinctStrings(String sql) {
        List<String> out = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getString(1));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    private List<Integer> distinctIntegers(String sql) {
        List<Integer> out = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getInt(1));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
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
                rs.getString("subject"),
                rs.getString("description"),
                rs.getString("photo_path"),
                rs.getString("panorama_path"),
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
