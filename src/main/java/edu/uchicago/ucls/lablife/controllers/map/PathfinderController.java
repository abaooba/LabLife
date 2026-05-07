package edu.uchicago.ucls.lablife.controllers.map;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.URL;
import java.util.*;

public class PathfinderController implements Initializable {

    // ── FXML fields ──────────────────────────────────────────────────────────
    @FXML private Canvas        mapCanvas;
    @FXML private VBox          directionsBox;
    @FXML private TextField     fromField;
    @FXML private TextField     toField;
    @FXML private ListView<String> fromList;
    @FXML private ListView<String> toList;
    @FXML private Label         statusLabel;

    // ── Data ─────────────────────────────────────────────────────────────────
    record PathNode(String id, double x, double y, int floor, String label) {}

    private final RoomRepository repo = new RoomRepository();
    private List<Room>     allRooms    = new ArrayList<>();
    private List<PathNode> corridors   = new ArrayList<>();

    // Graph: adjacency list  id -> list of [neighbourId, weight, isStair]
    private final Map<String, List<Object[]>> graph = new HashMap<>();

    private Room selectedFrom;
    private Room selectedTo;

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        try {
            allRooms = repo.findAll();
        } catch (Exception e) {
            allRooms = new ArrayList<>();
        }
        buildGraph();
        setupAutocomplete(fromField, fromList, true);
        setupAutocomplete(toField,   toList,   false);
        fromList.setVisible(false);
        fromList.setManaged(false);
        toList.setVisible(false);
        toList.setManaged(false);
        drawMap(null);
    }

    // ── Graph construction ────────────────────────────────────────────────────
    private void buildGraph() {
        // Hardcoded corridor / stairwell waypoints
        corridors = List.of(
            new PathNode("be1_hall",    0.15, 0.24, 1, "Belfield Hall"),
            new PathNode("be1_stairs",  0.15, 0.36, 1, "Belfield Stairwell"),
            new PathNode("be2_hall",    0.15, 0.53, 2, "Belfield Hall"),
            new PathNode("be2_stairs",  0.15, 0.36, 2, "Belfield Stairwell"),
            new PathNode("be3_hall",    0.15, 0.74, 3, "Belfield Hall"),
            new PathNode("be3_stairs",  0.15, 0.36, 3, "Belfield Stairwell"),
            new PathNode("corridor_mid",0.30, 0.30, 1, "Main Corridor"),
            new PathNode("corridor_east",0.38,0.30, 1, "Main Corridor"),
            new PathNode("gp1_hall",    0.43, 0.36, 1, "Gordon Parks Hall"),
            new PathNode("gp1_stairs",  0.43, 0.44, 1, "Gordon Parks Stairwell"),
            new PathNode("gp2_hall",    0.43, 0.51, 2, "Gordon Parks Hall"),
            new PathNode("gp2_stairs",  0.43, 0.44, 2, "Gordon Parks Stairwell"),
            new PathNode("kv_entry",    0.72, 0.50, 1, "Kovler Entry"),
            new PathNode("kv_hall",     0.81, 0.56, 1, "Kovler Hall")
        );

        // Add all corridor nodes to the graph
        for (PathNode n : corridors) {
            graph.put(n.id(), new ArrayList<>());
        }

        // Add all room nodes to the graph
        for (Room r : allRooms) {
            if (r.mapX != null && r.mapY != null) {
                String id = roomId(r);
                graph.put(id, new ArrayList<>());
            }
        }

        // Hard-coded corridor edges (bidirectional)
        addEdge("be1_hall",     "be1_stairs",    dist("be1_hall", "be1_stairs"),     false);
        addEdge("be1_stairs",   "be2_stairs",    0.25,                               true);
        addEdge("be2_stairs",   "be2_hall",      dist("be2_stairs", "be2_hall"),     false);
        addEdge("be2_stairs",   "be3_stairs",    0.25,                               true);
        addEdge("be3_stairs",   "be3_hall",      dist("be3_stairs", "be3_hall"),     false);
        addEdge("be1_stairs",   "corridor_mid",  dist("be1_stairs", "corridor_mid"), false);
        addEdge("corridor_mid", "corridor_east", dist("corridor_mid","corridor_east"),false);
        addEdge("corridor_east","gp1_hall",      dist("corridor_east","gp1_hall"),   false);
        addEdge("gp1_hall",     "gp1_stairs",    dist("gp1_hall","gp1_stairs"),      false);
        addEdge("gp1_stairs",   "gp2_stairs",    0.25,                               true);
        addEdge("gp2_stairs",   "gp2_hall",      dist("gp2_stairs","gp2_hall"),      false);
        addEdge("gp1_hall",     "kv_entry",      dist("gp1_hall","kv_entry"),        false);
        addEdge("kv_entry",     "kv_hall",       dist("kv_entry","kv_hall"),         false);

        // Connect each room node to the nearest corridor node on the same floor
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            String rid = roomId(r);
            int rfloor = r.floor != null ? r.floor : 1;
            PathNode nearest = null;
            double nearestDist = Double.MAX_VALUE;
            for (PathNode c : corridors) {
                if (c.floor() != rfloor) continue;
                double d = euclidean(r.mapX, r.mapY, c.x(), c.y());
                if (d < nearestDist) {
                    nearestDist = d;
                    nearest = c;
                }
            }
            if (nearest != null) {
                addEdge(rid, nearest.id(), nearestDist, false);
            }
        }
    }

    private String roomId(Room r) {
        return "room_" + r.id;
    }

    private double euclidean(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1, dy = y2 - y1;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /** Distance between two corridor nodes by id */
    private double dist(String a, String b) {
        PathNode na = corridorById(a), nb = corridorById(b);
        if (na == null || nb == null) return 0.25;
        return euclidean(na.x(), na.y(), nb.x(), nb.y());
    }

    private PathNode corridorById(String id) {
        for (PathNode n : corridors) {
            if (n.id().equals(id)) return n;
        }
        return null;
    }

    /** Add bidirectional edge. Object[] = {neighbourId, weight, isStair} */
    private void addEdge(String a, String b, double weight, boolean isStair) {
        graph.computeIfAbsent(a, k -> new ArrayList<>())
             .add(new Object[]{b, weight, isStair});
        graph.computeIfAbsent(b, k -> new ArrayList<>())
             .add(new Object[]{a, weight, isStair});
    }

    // ── Dijkstra ──────────────────────────────────────────────────────────────
    private List<PathNode> dijkstra(String startId, String endId) {
        Map<String, Double> dist     = new HashMap<>();
        Map<String, String> prev     = new HashMap<>();
        PriorityQueue<String> queue  = new PriorityQueue<>(
            Comparator.comparingDouble(id -> dist.getOrDefault(id, Double.MAX_VALUE)));

        for (String id : graph.keySet()) dist.put(id, Double.MAX_VALUE);
        dist.put(startId, 0.0);
        queue.add(startId);

        while (!queue.isEmpty()) {
            String u = queue.poll();
            if (u.equals(endId)) break;
            double du = dist.getOrDefault(u, Double.MAX_VALUE);
            List<Object[]> neighbors = graph.getOrDefault(u, List.of());
            for (Object[] edge : neighbors) {
                String v = (String) edge[0];
                double w = (double) edge[1];
                double alt = du + w;
                if (alt < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, alt);
                    prev.put(v, u);
                    queue.remove(v);
                    queue.add(v);
                }
            }
        }

        // Reconstruct path
        List<String> ids = new ArrayList<>();
        String cur = endId;
        while (cur != null) {
            ids.add(cur);
            cur = prev.get(cur);
        }
        Collections.reverse(ids);
        if (ids.isEmpty() || !ids.get(0).equals(startId)) return List.of();

        return ids.stream().map(this::resolveNode).filter(Objects::nonNull).toList();
    }

    /** Resolve a graph node id to a PathNode */
    private PathNode resolveNode(String id) {
        if (id.startsWith("room_")) {
            int rid = Integer.parseInt(id.substring(5));
            for (Room r : allRooms) {
                if (r.id == rid) {
                    double x = r.mapX != null ? r.mapX : 0;
                    double y = r.mapY != null ? r.mapY : 0;
                    int fl   = r.floor != null ? r.floor : 1;
                    return new PathNode(id, x, y, fl, r.name);
                }
            }
        }
        return corridorById(id);
    }

    // ── Autocomplete ──────────────────────────────────────────────────────────
    private void setupAutocomplete(TextField field, ListView<String> list, boolean isFrom) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            // If user is typing (not programmatic set from selection)
            if (newVal == null || newVal.isBlank()) {
                list.setVisible(false);
                list.setManaged(false);
                if (isFrom) selectedFrom = null;
                else        selectedTo   = null;
                return;
            }
            String lower = newVal.toLowerCase();
            List<String> matches = allRooms.stream()
                .filter(r -> r.name != null && r.name.toLowerCase().contains(lower))
                .map(r -> r.name)
                .limit(8)
                .toList();
            if (matches.isEmpty()) {
                list.setVisible(false);
                list.setManaged(false);
            } else {
                list.getItems().setAll(matches);
                list.setVisible(true);
                list.setManaged(true);
            }
        });

        list.setOnMouseClicked(e -> {
            String selected = list.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            field.setText(selected);
            list.setVisible(false);
            list.setManaged(false);
            Room found = allRooms.stream()
                .filter(r -> selected.equals(r.name))
                .findFirst().orElse(null);
            if (isFrom) selectedFrom = found;
            else        selectedTo   = found;
        });
    }

    // ── Find Route action ─────────────────────────────────────────────────────
    @FXML
    private void onFindRoute() {
        if (selectedFrom == null || selectedTo == null) {
            statusLabel.setText("Please select both a starting room and a destination from the suggestions.");
            return;
        }
        if (selectedFrom.id == selectedTo.id) {
            statusLabel.setText("Start and destination are the same room.");
            return;
        }
        String startId = roomId(selectedFrom);
        String endId   = roomId(selectedTo);
        List<PathNode> path = dijkstra(startId, endId);
        if (path.isEmpty()) {
            statusLabel.setText("No route found between these rooms.");
            drawMap(null);
            return;
        }
        statusLabel.setText("");
        drawMap(path);
        showDirections(path);
    }

    // ── Canvas drawing ────────────────────────────────────────────────────────
    private double cx(double nx) { return nx * 680 + 10; }
    private double cy(double ny) { return ny * 420 + 10; }

    private void drawMap(List<PathNode> path) {
        GraphicsContext gc = mapCanvas.getGraphicsContext2D();
        double W = mapCanvas.getWidth();
        double H = mapCanvas.getHeight();
        gc.clearRect(0, 0, W, H);

        // Background
        gc.setFill(Color.web("#f8f8f8"));
        gc.fillRect(0, 0, W, H);

        // ── Building outlines ──
        drawBuilding(gc, 0.05, 0.18, 0.28, 0.80, "#fff8f8", "Belfield");
        drawBuilding(gc, 0.36, 0.28, 0.50, 0.56, "#fff8ff", "Gordon Parks");
        drawBuilding(gc, 0.70, 0.48, 0.88, 0.62, "#f8f8ff", "Kovler");

        // ── Draw non-path edges (dim) ──
        gc.setStroke(Color.web("#cccccc", 0.5));
        gc.setLineWidth(1.5);
        for (Map.Entry<String, List<Object[]>> entry : graph.entrySet()) {
            String aId = entry.getKey();
            PathNode a = resolveNode(aId);
            if (a == null) continue;
            for (Object[] edge : entry.getValue()) {
                String bId = (String) edge[0];
                // Draw each edge once (a < b lexicographically)
                if (aId.compareTo(bId) >= 0) continue;
                PathNode b = resolveNode(bId);
                if (b == null) continue;
                gc.strokeLine(cx(a.x()), cy(a.y()), cx(b.x()), cy(b.y()));
            }
        }

        // ── Draw path edges ──
        if (path != null && path.size() > 1) {
            for (int i = 0; i < path.size() - 1; i++) {
                PathNode a = path.get(i);
                PathNode b = path.get(i + 1);
                boolean floorChange = a.floor() != b.floor();
                gc.setLineWidth(4);
                if (floorChange) {
                    gc.setStroke(Color.web("#ff8800"));
                } else {
                    gc.setStroke(Color.web("#800000"));
                }
                gc.strokeLine(cx(a.x()), cy(a.y()), cx(b.x()), cy(b.y()));
            }
        }

        // ── Draw all room nodes ──
        gc.setFont(Font.font("System", 9));
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            double px = cx(r.mapX), py = cy(r.mapY);
            gc.setFill(Color.web("#aaaaaa"));
            gc.fillOval(px - 5, py - 5, 10, 10);
            gc.setStroke(Color.web("#888888"));
            gc.setLineWidth(0.8);
            gc.strokeOval(px - 5, py - 5, 10, 10);
            gc.setFill(Color.web("#555555"));
            String label = r.name != null && r.name.length() > 12
                ? r.name.substring(0, 12) : (r.name != null ? r.name : "");
            gc.fillText(label, px - 15, py + 16);
        }

        // ── Draw corridor nodes (tiny gray dots) ──
        for (PathNode c : corridors) {
            double px = cx(c.x()), py = cy(c.y());
            gc.setFill(Color.web("#bbbbbb"));
            gc.fillOval(px - 3, py - 3, 6, 6);
        }

        // ── Draw path intermediate nodes ──
        if (path != null && path.size() > 2) {
            gc.setFill(Color.web("#800000"));
            for (int i = 1; i < path.size() - 1; i++) {
                PathNode n = path.get(i);
                double px = cx(n.x()), py = cy(n.y());
                gc.fillOval(px - 4, py - 4, 8, 8);
            }
        }

        // ── Draw FROM (green) and TO (red) nodes ──
        if (path != null && !path.isEmpty()) {
            PathNode start = path.get(0);
            PathNode end   = path.get(path.size() - 1);

            gc.setFill(Color.web("#22aa44"));
            gc.fillOval(cx(start.x()) - 8, cy(start.y()) - 8, 16, 16);
            gc.setStroke(Color.web("#006622"));
            gc.setLineWidth(1.5);
            gc.strokeOval(cx(start.x()) - 8, cy(start.y()) - 8, 16, 16);

            gc.setFill(Color.web("#cc2222"));
            gc.fillOval(cx(end.x()) - 8, cy(end.y()) - 8, 16, 16);
            gc.setStroke(Color.web("#880000"));
            gc.setLineWidth(1.5);
            gc.strokeOval(cx(end.x()) - 8, cy(end.y()) - 8, 16, 16);
        }

        // ── Legend ──
        drawLegend(gc, path != null && !path.isEmpty());
    }

    private void drawBuilding(GraphicsContext gc,
                              double x1Norm, double y1Norm,
                              double x2Norm, double y2Norm,
                              String fillHex, String label) {
        double bx = cx(x1Norm), by = cy(y1Norm);
        double bw = cx(x2Norm) - bx, bh = cy(y2Norm) - by;
        gc.setFill(Color.web(fillHex));
        gc.fillRect(bx, by, bw, bh);
        gc.setStroke(Color.web("#800000"));
        gc.setLineWidth(1.5);
        gc.strokeRect(bx, by, bw, bh);
        gc.setFill(Color.web("#999999"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 10));
        gc.fillText(label, bx + 4, by + 13);
        gc.setFont(Font.font("System", 9));
    }

    private void drawLegend(GraphicsContext gc, boolean showPath) {
        double lx = 12, ly = mapCanvas.getHeight() - 58;
        gc.setFill(Color.web("#ffffff", 0.85));
        gc.fillRoundRect(lx - 4, ly - 14, 200, 66, 6, 6);
        gc.setStroke(Color.web("#cccccc"));
        gc.setLineWidth(0.8);
        gc.strokeRoundRect(lx - 4, ly - 14, 200, 66, 6, 6);

        gc.setFont(Font.font("System", FontWeight.BOLD, 9));
        gc.setFill(Color.web("#333333"));
        gc.fillText("Legend", lx, ly - 2);
        gc.setFont(Font.font("System", 9));

        // Start
        gc.setFill(Color.web("#22aa44"));
        gc.fillOval(lx, ly + 4, 10, 10);
        gc.setFill(Color.web("#444444"));
        gc.fillText("Start", lx + 14, ly + 13);

        // End
        gc.setFill(Color.web("#cc2222"));
        gc.fillOval(lx + 60, ly + 4, 10, 10);
        gc.setFill(Color.web("#444444"));
        gc.fillText("End", lx + 74, ly + 13);

        // Path
        gc.setStroke(Color.web("#800000"));
        gc.setLineWidth(3);
        gc.strokeLine(lx, ly + 26, lx + 20, ly + 26);
        gc.setFill(Color.web("#444444"));
        gc.fillText("Path", lx + 24, ly + 30);

        // Floor Change
        gc.setStroke(Color.web("#ff8800"));
        gc.setLineWidth(3);
        gc.strokeLine(lx + 70, ly + 26, lx + 90, ly + 26);
        gc.setFill(Color.web("#444444"));
        gc.fillText("Floor Change", lx + 94, ly + 30);

        // Room dot
        gc.setFill(Color.web("#aaaaaa"));
        gc.fillOval(lx, ly + 40, 8, 8);
        gc.setFill(Color.web("#444444"));
        gc.fillText("Room", lx + 12, ly + 48);

        gc.setLineWidth(1);
    }

    // ── Directions ────────────────────────────────────────────────────────────
    private void showDirections(List<PathNode> path) {
        directionsBox.getChildren().clear();
        if (path == null || path.isEmpty()) return;

        List<String> steps = buildDirectionSteps(path);
        for (String step : steps) {
            Label lbl = new Label(step);
            lbl.setWrapText(true);
            lbl.setStyle("-fx-font-size: 12; -fx-text-fill: #333333; -fx-padding: 4 6;"
                + "-fx-background-color: #f9f9f9; -fx-border-color: #eeeeee;"
                + "-fx-border-width: 0 0 1 0;");
            directionsBox.getChildren().add(lbl);
        }

        // Estimated time
        double totalDist = 0;
        int floorChanges = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            PathNode a = path.get(i), b = path.get(i + 1);
            totalDist += euclidean(a.x(), a.y(), b.x(), b.y());
            if (a.floor() != b.floor()) floorChanges++;
        }
        double minutes = (totalDist / 0.15) + (floorChanges * 0.5);
        int estMin = Math.max(1, (int) Math.ceil(minutes));
        Label timeLbl = new Label("Estimated time: ~" + estMin + " min");
        timeLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #800000; -fx-font-weight: bold;"
            + "-fx-padding: 6 6 2 6;");
        directionsBox.getChildren().add(0, timeLbl);
    }

    private List<String> buildDirectionSteps(List<PathNode> path) {
        List<String> steps = new ArrayList<>();
        if (path.isEmpty()) return steps;

        PathNode first = path.get(0);
        PathNode last  = path.get(path.size() - 1);

        steps.add("Start at " + first.label() + " (Floor " + first.floor() + ")");

        String prevBuilding = detectBuilding(first.id());
        int i = 1;
        while (i < path.size()) {
            PathNode cur = path.get(i);
            PathNode prev = path.get(i - 1);

            // Stair / floor change
            if (cur.floor() != prev.floor()) {
                steps.add("Take the stairs from Floor " + prev.floor()
                    + " to Floor " + cur.floor());
                i++;
                continue;
            }

            // Building transition
            String curBuilding = detectBuilding(cur.id());
            if (curBuilding != null && !curBuilding.equals(prevBuilding)) {
                steps.add("Walk through " + curBuilding);
                prevBuilding = curBuilding;
            }

            i++;
        }

        steps.add("Arrive at " + last.label() + " (Floor " + last.floor() + ")");
        return steps;
    }

    private String detectBuilding(String nodeId) {
        if (nodeId == null) return null;
        if (nodeId.startsWith("be"))  return "Belfield";
        if (nodeId.startsWith("gp"))  return "Gordon Parks";
        if (nodeId.startsWith("kv"))  return "Kovler";
        if (nodeId.startsWith("corridor")) return null;
        if (nodeId.startsWith("room_")) {
            try {
                int rid = Integer.parseInt(nodeId.substring(5));
                for (Room r : allRooms) {
                    if (r.id == rid) return r.building;
                }
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }
}
