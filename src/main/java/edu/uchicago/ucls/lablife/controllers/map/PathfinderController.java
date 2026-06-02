package edu.uchicago.ucls.lablife.controllers.map;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.LinkedHashSet;

public class PathfinderController implements Initializable {

    // ── FXML ──────────────────────────────────────────────────────────────────
    @FXML private Canvas           mapCanvas;
    @FXML private VBox             directionsBox;
    @FXML private TextField        fromField;
    @FXML private TextField        toField;
    @FXML private ListView<String> fromList;
    @FXML private ListView<String> toList;
    @FXML private Label            statusLabel;
    @FXML private Button           btnFloor0;
    @FXML private Button           btnFloor1;
    @FXML private Button           btnFloor2;
    @FXML private Button           btnFloor3;
    @FXML private Button           btnFloor4;
    @FXML private Button           btnMain;
    @FXML private Button           btnKovler;
    @FXML private Button           btnSwap;
    @FXML private Button           btnClear;

    record PathNode(String id, double x, double y, int floor, String label) {}

    // ── State ─────────────────────────────────────────────────────────────────
    private final RoomRepository             repo      = new RoomRepository();
    private       List<Room>                 allRooms  = new ArrayList<>();
    private       List<PathNode>             corridors = new ArrayList<>();
    private final Map<String,List<Object[]>> graph     = new HashMap<>();
    private final Map<String, double[]>      roomPxMap = new HashMap<>();

    // Main campus floor plans indexed by floor number (0–4).
    // Kovler floor plans: index 0 = Kovler floor 1, etc.
    private final Image[] floorImages  = new Image[5];
    private final Image[] kovlerImages = new Image[3];
    private       boolean mainBuilding = true;

    private Room           selectedFrom;
    private Room           selectedTo;
    private int            currentFloor = 1;
    private List<PathNode> currentPath  = null;
    private double         hoverX       = -1;
    private double         hoverY       = -1;

    // ── Canvas dimensions (portrait to match floor plan images) ──────────────
    private static final double CW = 700, CH = 950;

    // ── Category colours ──────────────────────────────────────────────────────
    private static final Map<String,String> CAT_CLR = Map.of(
        "office",    "#2563eb",
        "lab",       "#16a34a",
        "classroom", "#0891b2",
        "studio",    "#ea580c",
        "library",   "#7c3aed",
        "cafeteria", "#d97706",
        "auditorium","#be185d",
        "gym",       "#0f766e",
        "field",     "#65a30d"
    );
    private static final String DEF_CLR = "#6b7280";

    private static final double DOT_R     = 6;
    private static final double BIG_R     = 16;
    private static final double HIT_R     = 18;
    private static final double STAIR_W   = 0.30;  // weight penalty per stair crossing

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        try { allRooms = repo.findAll(); } catch (Exception e) { allRooms = new ArrayList<>(); }
        loadFloorPlanImages();
        computeRoomPositions();
        buildGraph();
        setupAutocomplete(fromField, fromList, true);
        setupAutocomplete(toField,   toList,   false);
        fromList.setVisible(false); fromList.setManaged(false);
        toList.setVisible(false);   toList.setManaged(false);

        mapCanvas.setOnMouseMoved(e -> { hoverX = e.getX(); hoverY = e.getY(); drawFloor(currentPath); });
        mapCanvas.setOnMouseExited(e -> { hoverX = -1; hoverY = -1; drawFloor(currentPath); });
        mapCanvas.setOnMouseClicked(e -> onCanvasClick(e.getX(), e.getY(), e.getButton()));

        setBuilding(true);
        setFloor(1);
    }

    // ── Room positions: mapX/mapY are (0-1) fractions of the canvas ─────────
    // Coordinates were entered at the room's door/hallway-entry point, not the
    // room's geometric center.  We apply a small nudge to push each dot ~25 px
    // away from the building's main corridor so it sits inside the room outline
    // rather than on the corridor wall.
    private void computeRoomPositions() {
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            double px = r.mapX * CW;
            double py = r.mapY * CH;
            py = nudgeAwayFromCorridor(py, r.building);
            roomPxMap.put(roomId(r), new double[]{ px, py });
        }
    }

    private double nudgeAwayFromCorridor(double py, String building) {
        if (building == null) return py;
        double nudge = 25.0;
        return switch (building) {
            case "Judd" -> {
                double corridor = 0.40 * CH;
                // Only nudge rooms within 55px of the corridor — they sit on the hallway wall.
                // Rooms further away are already clearly inside their space.
                if (Math.abs(py - corridor) < 55.0)
                    yield py <= corridor ? py - nudge : py + nudge;
                yield py;
            }
            case "Gordon Parks" -> {
                double corridor = 0.15 * CH;
                if (Math.abs(py - corridor) < 55.0)
                    yield py <= corridor ? py - nudge : py + nudge;
                yield py;
            }
            case "Blaine" ->
                // All Blaine rooms are stored at the hallway y — push south into room body.
                py + nudge;
            default -> py;
        };
    }

    // ── Floor selection ───────────────────────────────────────────────────────
    @FXML private void onFloor0() { setFloor(0); }
    @FXML private void onFloor1() { setFloor(1); }
    @FXML private void onFloor2() { setFloor(2); }
    @FXML private void onFloor3() { setFloor(3); }
    @FXML private void onFloor4() { setFloor(4); }

    private void setFloor(int fl) {
        currentFloor = fl;
        String on  = "-fx-background-color:#800000;-fx-text-fill:white;-fx-font-size:12;"
                   + "-fx-font-weight:bold;-fx-padding:5 14;-fx-background-radius:4;-fx-cursor:hand;";
        String off = "-fx-background-color:white;-fx-text-fill:#800000;-fx-font-size:12;"
                   + "-fx-font-weight:bold;-fx-border-color:#800000;-fx-border-width:1;"
                   + "-fx-border-radius:4;-fx-background-radius:4;-fx-padding:5 14;-fx-cursor:hand;";
        if (btnFloor0 != null) btnFloor0.setStyle(fl == 0 ? on : off);
        if (btnFloor1 != null) btnFloor1.setStyle(fl == 1 ? on : off);
        if (btnFloor2 != null) btnFloor2.setStyle(fl == 2 ? on : off);
        if (btnFloor3 != null) btnFloor3.setStyle(fl == 3 ? on : off);
        if (btnFloor4 != null) btnFloor4.setStyle(fl == 4 ? on : off);
        drawFloor(currentPath);
    }

    // ── Building toggle ───────────────────────────────────────────────────────
    @FXML private void onMain()   { setBuilding(true); }
    @FXML private void onKovler() { setBuilding(false); }

    private void setBuilding(boolean main) {
        mainBuilding = main;
        String on  = "-fx-background-color:#800000;-fx-text-fill:white;-fx-font-size:11;"
                   + "-fx-font-weight:bold;-fx-padding:4 12;-fx-background-radius:4;-fx-cursor:hand;";
        String off = "-fx-background-color:white;-fx-text-fill:#800000;-fx-font-size:11;"
                   + "-fx-font-weight:bold;-fx-border-color:#800000;-fx-border-width:1;"
                   + "-fx-border-radius:4;-fx-background-radius:4;-fx-padding:4 12;-fx-cursor:hand;";
        if (btnMain   != null) btnMain.setStyle(main  ? on : off);
        if (btnKovler != null) btnKovler.setStyle(!main ? on : off);
        // Kovler only has floors 1-3; jump to floor 1 if currently on an invalid floor
        if (!main && (currentFloor == 0 || currentFloor == 4)) setFloor(1);
        else drawFloor(currentPath);
    }

    // ── Filter rooms to the current view (main vs Kovler) ────────────────────
    private boolean roomMatchesView(Room r) {
        String bld = r.building != null ? r.building : "";
        boolean isKovler = bld.equals("Kovler") || bld.equals("Sunny");
        return mainBuilding ? !isKovler : isKovler;
    }

    // ── Graph construction ────────────────────────────────────────────────────
    //
    // Campus layout (y increases south, x increases east):
    //   Gordon Parks  y ≈ 0.09–0.26  (north wing, floors 1–3)
    //   Judd          y ≈ 0.30–0.65  (central block, floors 0–4)
    //   Blaine        y ≈ 0.67–0.86  (south wing, floors 1–4)
    //   Kovler        independent athletic center (floors 1–3)
    //
    // Each building-floor slice gets: west / center / east hallway nodes + stairwell(s).
    // Cross-building bridges at floor 1 connect the three main wings.
    //
    private void buildGraph() {
        corridors = new ArrayList<>();

        // ── Judd building: floors 0–4 ──────────────────────────────────────
        //
        // The visible white hallway network forms a rectangular loop plus a
        // south spur — matched to the actual corridor positions in the floor plans:
        //
        //   North ring    y ≈ 0.34  x 0.11 → 0.87   (below north offices)
        //   Main E-W      y ≈ 0.40  x 0.11 → 0.87   (U-High centre corridor)
        //   South spur    y ≈ 0.54  x 0.11 → 0.50   (serves Dining Hall / labs)
        //   West N-S      x ≈ 0.11  y 0.34 → 0.54
        //   East N-S      x ≈ 0.87  y 0.34 → 0.40
        //
        for (int f = 0; f <= 4; f++) {
            // north ring ──────────────────────────────────────────────────────
            corridors.add(new PathNode("j"+f+"_nw", 0.11, 0.34, f, "Judd NW Corridor"));
            corridors.add(new PathNode("j"+f+"_nc", 0.50, 0.34, f, "Judd North Corridor"));
            corridors.add(new PathNode("j"+f+"_ne", 0.87, 0.34, f, "Judd NE Corridor"));
            // main E-W corridor ───────────────────────────────────────────────
            corridors.add(new PathNode("j"+f+"_sw", 0.11, 0.40, f, "Judd West Stairwell"));
            corridors.add(new PathNode("j"+f+"_w",  0.14, 0.40, f, "Judd West Hallway"));
            corridors.add(new PathNode("j"+f+"_c",  0.50, 0.40, f, "Judd Center Hallway"));
            corridors.add(new PathNode("j"+f+"_e",  0.84, 0.40, f, "Judd East Hallway"));
            corridors.add(new PathNode("j"+f+"_se", 0.87, 0.40, f, "Judd East Stairwell"));
            // south spur (Dining Hall / south-facing rooms) ───────────────────
            corridors.add(new PathNode("j"+f+"_ws", 0.11, 0.54, f, "Judd West-South Hallway"));
            corridors.add(new PathNode("j"+f+"_cs", 0.50, 0.54, f, "Judd South Hallway"));
        }

        // ── Gordon Parks: floors 1–3 ────────────────────────────────────────
        for (int f = 1; f <= 3; f++) {
            corridors.add(new PathNode("gp"+f+"_s", 0.16, 0.20, f, "Gordon Parks Stairwell"));
            corridors.add(new PathNode("gp"+f+"_w", 0.22, 0.13, f, "Gordon Parks West"));
            corridors.add(new PathNode("gp"+f+"_c", 0.50, 0.14, f, "Gordon Parks Center"));
            corridors.add(new PathNode("gp"+f+"_e", 0.78, 0.13, f, "Gordon Parks East"));
        }

        // ── Blaine building: floors 1–4 ─────────────────────────────────────
        for (int f = 1; f <= 4; f++) {
            corridors.add(new PathNode("bl"+f+"_s", 0.13, 0.82, f, "Blaine Stairwell"));
            corridors.add(new PathNode("bl"+f+"_w", 0.20, 0.83, f, "Blaine West Hallway"));
            corridors.add(new PathNode("bl"+f+"_c", 0.55, 0.83, f, "Blaine Center Hallway"));
            corridors.add(new PathNode("bl"+f+"_e", 0.80, 0.83, f, "Blaine East Hallway"));
        }

        // ── Kovler athletic center: floors 1–3 ─────────────────────────────
        for (int f = 1; f <= 3; f++) {
            corridors.add(new PathNode("kv"+f+"_s", 0.32, 0.48, f, "Kovler Stairwell"));
            corridors.add(new PathNode("kv"+f+"_c", 0.50, 0.52, f, "Kovler Hallway"));
        }

        // ── Cross-building bridge nodes at floor 1 ──────────────────────────
        corridors.add(new PathNode("bridge_gp", 0.13, 0.27, 1, "Judd–Gordon Parks Passage"));
        corridors.add(new PathNode("bridge_bl", 0.35, 0.68, 1, "Judd–Blaine Passage"));
        corridors.add(new PathNode("bridge_kv", 0.37, 0.40, 1, "Kovler Entry Passage"));

        // Populate graph
        for (PathNode n : corridors) graph.put(n.id(), new ArrayList<>());
        for (Room r : allRooms)
            if (r.mapX != null && r.mapY != null) graph.put(roomId(r), new ArrayList<>());

        // ── Wire within-floor corridors ──────────────────────────────────────
        for (int f = 0; f <= 4; f++) {
            linkFloor("j"+f+"_nw","j"+f+"_nc","j"+f+"_ne");              // north ring E-W
            linkFloor("j"+f+"_sw","j"+f+"_w","j"+f+"_c","j"+f+"_e","j"+f+"_se"); // main E-W
            linkFloor("j"+f+"_ws","j"+f+"_cs");                           // south spur E-W
            linkFloor("j"+f+"_nw","j"+f+"_sw","j"+f+"_ws");              // west N-S
            linkFloor("j"+f+"_ne","j"+f+"_se");                           // east N-S
            linkFloor("j"+f+"_c", "j"+f+"_cs");                           // centre drop to south spur
        }
        for (int f = 1; f <= 3; f++)
            linkFloor("gp"+f+"_s","gp"+f+"_w","gp"+f+"_c","gp"+f+"_e");
        for (int f = 1; f <= 4; f++)
            linkFloor("bl"+f+"_s","bl"+f+"_w","bl"+f+"_c","bl"+f+"_e");
        for (int f = 1; f <= 3; f++)
            linkFloor("kv"+f+"_s","kv"+f+"_c");

        // ── Stair chains ─────────────────────────────────────────────────────
        for (int f = 0; f < 4; f++) {
            addEdge("j"+f+"_sw", "j"+(f+1)+"_sw", STAIR_W, true);
            addEdge("j"+f+"_se", "j"+(f+1)+"_se", STAIR_W, true);
        }
        for (int f = 1; f < 3; f++)
            addEdge("gp"+f+"_s", "gp"+(f+1)+"_s", STAIR_W, true);
        for (int f = 1; f < 4; f++)
            addEdge("bl"+f+"_s", "bl"+(f+1)+"_s", STAIR_W, true);
        for (int f = 1; f < 3; f++)
            addEdge("kv"+f+"_s", "kv"+(f+1)+"_s", STAIR_W, true);

        // ── Cross-building bridges at floor 1 ────────────────────────────────
        // Judd NW corridor → Gordon Parks (via the NW passage)
        addEdge("j1_nw",    "bridge_gp", euNodes("j1_nw",    "bridge_gp"), false);
        addEdge("bridge_gp","gp1_s",     euNodes("bridge_gp","gp1_s"),     false);
        // Judd south spur → Blaine (south passage)
        addEdge("j1_cs",    "bridge_bl", euNodes("j1_cs",    "bridge_bl"), false);
        addEdge("bridge_bl","bl1_s",     euNodes("bridge_bl","bl1_s"),     false);
        // Gordon Parks center → Kovler
        addEdge("gp1_c",    "bridge_kv", euNodes("gp1_c",    "bridge_kv"), false);
        addEdge("bridge_kv","kv1_c",     euNodes("bridge_kv","kv1_c"),     false);

        // ── Connect each room to its nearest same-floor corridor node ─────────
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            int rfl = r.floor != null ? r.floor : 1;
            PathNode best = null; double bestD = Double.MAX_VALUE;
            for (PathNode c : corridors) {
                if (c.floor() != rfl) continue;
                double d = euPt(r.mapX, r.mapY, c.x(), c.y());
                if (d < bestD) { bestD = d; best = c; }
            }
            if (best != null) addEdge(roomId(r), best.id(), bestD, false);
        }
    }

    // ── Graph helpers ─────────────────────────────────────────────────────────

    /** Wire a linear chain of corridor nodes on the same floor. */
    private void linkFloor(String... ids) {
        for (int i = 0; i < ids.length - 1; i++)
            addEdge(ids[i], ids[i+1], euNodes(ids[i], ids[i+1]), false);
    }

    /** Euclidean distance between two named corridor nodes (default 0.20 if either is missing). */
    private double euNodes(String a, String b) {
        PathNode na = cn(a), nb = cn(b);
        return (na == null || nb == null) ? 0.20 : euPt(na.x(), na.y(), nb.x(), nb.y());
    }

    private String roomId(Room r) { return "room_" + r.id; }

    private double euPt(double x1, double y1, double x2, double y2) {
        double dx = x2-x1, dy = y2-y1; return Math.sqrt(dx*dx + dy*dy);
    }
    private PathNode cn(String id) {
        for (PathNode n : corridors) if (n.id().equals(id)) return n; return null;
    }
    private void addEdge(String a, String b, double w, boolean stair) {
        graph.computeIfAbsent(a, k->new ArrayList<>()).add(new Object[]{b, w, stair});
        graph.computeIfAbsent(b, k->new ArrayList<>()).add(new Object[]{a, w, stair});
    }

    // ── Dijkstra ──────────────────────────────────────────────────────────────
    private List<PathNode> dijkstra(String s, String e) {
        Map<String,Double> d = new HashMap<>();
        Map<String,String> p = new HashMap<>();
        PriorityQueue<String> q = new PriorityQueue<>(
            Comparator.comparingDouble(id -> d.getOrDefault(id, Double.MAX_VALUE)));
        graph.keySet().forEach(id -> d.put(id, Double.MAX_VALUE));
        d.put(s, 0.0); q.add(s);
        while (!q.isEmpty()) {
            String u = q.poll();
            if (u.equals(e)) break;
            double du = d.getOrDefault(u, Double.MAX_VALUE);
            for (Object[] edge : graph.getOrDefault(u, List.of())) {
                String v = (String)edge[0]; double w = (double)edge[1];
                double alt = du + w;
                if (alt < d.getOrDefault(v, Double.MAX_VALUE)) {
                    d.put(v, alt); p.put(v, u); q.remove(v); q.add(v);
                }
            }
        }
        List<String> ids = new ArrayList<>();
        String cur = e;
        while (cur != null) { ids.add(cur); cur = p.get(cur); }
        Collections.reverse(ids);
        if (ids.isEmpty() || !ids.get(0).equals(s)) return List.of();
        return ids.stream().map(this::resolve).filter(Objects::nonNull).toList();
    }

    private PathNode resolve(String id) {
        if (id.startsWith("room_")) {
            int rid = Integer.parseInt(id.substring(5));
            for (Room r : allRooms) if (r.id == rid)
                return new PathNode(id, r.mapX!=null?r.mapX:0, r.mapY!=null?r.mapY:0,
                    r.floor!=null?r.floor:1, r.name);
        }
        return cn(id);
    }

    // ── Autocomplete ──────────────────────────────────────────────────────────
    private void setupAutocomplete(TextField field, ListView<String> list, boolean isFrom) {
        field.textProperty().addListener((obs, old, val) -> {
            if (val == null || val.isBlank()) {
                list.setVisible(false); list.setManaged(false);
                if (isFrom) selectedFrom = null; else selectedTo = null; return;
            }
            String lo = val.toLowerCase();
            List<String> m = allRooms.stream()
                .filter(r -> (r.name != null && r.name.toLowerCase().contains(lo))
                          || (r.roomNumber != null && r.roomNumber.toLowerCase().contains(lo)))
                .map(r -> r.name).limit(8).toList();
            if (m.isEmpty()) { list.setVisible(false); list.setManaged(false); }
            else { list.getItems().setAll(m); list.setVisible(true); list.setManaged(true); }
        });
        list.setOnMouseClicked(e -> {
            String sel = list.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            field.setText(sel); list.setVisible(false); list.setManaged(false);
            Room found = allRooms.stream().filter(r -> sel.equals(r.name)).findFirst().orElse(null);
            if (isFrom) selectedFrom = found; else selectedTo = found;
        });
    }

    // ── Public API: called from MapDashboardController ────────────────────────
    public void setDestination(Room r) {
        selectedTo = r;
        toField.setText(r.name != null ? r.name : "");
        toList.setVisible(false); toList.setManaged(false);
        fromField.requestFocus(); fromField.selectAll();
    }

    /** Preselect destination and, when a start room is supplied, draw the route immediately. */
    public void navigateRoute(Room from, Room to) {
        selectedTo = to;
        toField.setText(to.name != null ? to.name : "");
        toList.setVisible(false); toList.setManaged(false);
        if (from != null) {
            selectedFrom = from;
            fromField.setText(from.name != null ? from.name : "");
            fromList.setVisible(false); fromList.setManaged(false);
            onFindRoute();
        } else {
            fromField.requestFocus(); fromField.selectAll();
        }
    }

    // ── Swap / Clear ──────────────────────────────────────────────────────────
    @FXML
    private void onSwap() {
        Room tmp = selectedFrom; selectedFrom = selectedTo; selectedTo = tmp;
        String t = fromField.getText();
        fromField.setText(toField.getText()); toField.setText(t);
        fromList.setVisible(false); fromList.setManaged(false);
        toList.setVisible(false);   toList.setManaged(false);
        if (selectedFrom != null && selectedTo != null) onFindRoute();
        else { currentPath = null; drawFloor(null); }
    }

    @FXML
    private void onClear() {
        selectedFrom = null; selectedTo = null;
        fromField.clear(); toField.clear();
        fromList.setVisible(false); fromList.setManaged(false);
        toList.setVisible(false);   toList.setManaged(false);
        currentPath = null;
        directionsBox.getChildren().clear();
        statusLabel.setText("");
        drawFloor(null);
    }

    // ── Click-to-select on canvas ─────────────────────────────────────────────
    // Left-click: set destination (or origin if destination already chosen).
    // Right-click: always set origin.
    private void onCanvasClick(double cx, double cy, javafx.scene.input.MouseButton btn) {
        Room closest = null; double bestD = HIT_R * 2.5;
        for (Room r : allRooms) {
            int rfl = r.floor != null ? r.floor : 1;
            if (rfl != currentFloor || !roomMatchesView(r) || r.mapX == null || r.mapY == null) continue;
            double[] px = roomPxMap.get(roomId(r));
            if (px == null) continue;
            double dx = cx - px[0], dy = cy - px[1];
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d < bestD) { bestD = d; closest = r; }
        }
        if (closest == null) return;
        boolean setFrom = (btn == javafx.scene.input.MouseButton.SECONDARY)
                       || (selectedTo != null && selectedFrom == null);
        if (setFrom) {
            selectedFrom = closest;
            fromField.setText(closest.name != null ? closest.name : "");
            fromList.setVisible(false); fromList.setManaged(false);
        } else {
            selectedTo = closest;
            toField.setText(closest.name != null ? closest.name : "");
            toList.setVisible(false); toList.setManaged(false);
        }
        if (selectedFrom != null && selectedTo != null) onFindRoute();
        else drawFloor(currentPath);
    }

    // ── Find Route ────────────────────────────────────────────────────────────
    @FXML
    private void onFindRoute() {
        if (selectedFrom == null || selectedTo == null) {
            statusLabel.setText("Select both a start and destination."); return;
        }
        if (selectedFrom.id == selectedTo.id) {
            statusLabel.setText("Start and destination are the same."); return;
        }
        List<PathNode> path = dijkstra(roomId(selectedFrom), roomId(selectedTo));
        if (path.isEmpty()) {
            statusLabel.setText("No route found."); currentPath = null; drawFloor(null); return;
        }
        statusLabel.setText("");
        currentPath = path;
        setFloor(selectedFrom.floor != null ? selectedFrom.floor : 1);
        showDirections(path);
    }

    // ── Drawing ───────────────────────────────────────────────────────────────
    private void drawFloor(List<PathNode> path) {
        GraphicsContext gc = mapCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, CW, CH);
        int fl = currentFloor;

        // Background: real floor plan image or schematic placeholder
        Image bgImage = null;
        if (mainBuilding && fl >= 0 && fl < floorImages.length)
            bgImage = floorImages[fl];
        if (!mainBuilding && fl >= 1 && fl <= 3)
            bgImage = kovlerImages[fl - 1];

        if (bgImage != null) {
            gc.drawImage(bgImage, 0, 0, CW, CH);
        } else {
            drawSchematic(gc, fl);
        }

        // Build sets for path highlighting
        Set<String> pathIds  = new HashSet<>();
        Set<String> stairIds = new HashSet<>();
        if (path != null) {
            for (PathNode n : path) pathIds.add(n.id());
            for (int i = 0; i < path.size()-1; i++) {
                if (path.get(i).floor() != path.get(i+1).floor()) {
                    stairIds.add(path.get(i).id());
                    stairIds.add(path.get(i+1).id());
                }
            }
        }

        // ── Path rendering ────────────────────────────────────────────────────
        if (path != null && path.size() > 1) {
            // Phase 1: draw the path.
            // Corridor-to-corridor segments: straight lines (already inside hallways).
            // Room-to-corridor segments: L-shaped — exit the room perpendicular to the
            // hallway wall, then travel along the corridor.  This prevents the line from
            // cutting diagonally through other rooms.
            gc.setLineWidth(3.5);
            gc.setStroke(Color.web("#800000cc"));
            double[] prev = null;
            boolean  prevIsRoom = false;
            String   prevId     = null;
            for (PathNode n : path) {
                if (n.floor() != fl) { prev = null; prevIsRoom = false; prevId = null; continue; }
                double[] curr      = nodePx(n);
                boolean  currIsRoom = n.id().startsWith("room_");
                if (prev != null) {
                    if (prevIsRoom != currIsRoom) {
                        // One endpoint is a room, the other is a corridor node.
                        // Build the L-shape corner so the path hugs the hallway.
                        double[] room   = prevIsRoom ? prev : curr;
                        double[] corr   = prevIsRoom ? curr : prev;
                        String   corrId = prevIsRoom ? n.id() : prevId;
                        double[] corner = corridorCorner(room, corr, corrId);
                        gc.strokeLine(prev[0], prev[1], corner[0], corner[1]);
                        gc.strokeLine(corner[0], corner[1], curr[0], curr[1]);
                    } else {
                        gc.strokeLine(prev[0], prev[1], curr[0], curr[1]);
                    }
                }
                prev       = curr;
                prevIsRoom = currIsRoom;
                prevId     = n.id();
            }
            // Phase 2: mark stairwells (↕) and passage connectors (⇒)
            for (PathNode n : path) {
                if (n.floor() != fl) continue;
                String nid = n.id();
                boolean isStair = nid.endsWith("_sw") || nid.endsWith("_se")
                               || (nid.endsWith("_s") && !nid.startsWith("bridge_"));
                boolean isBridge = nid.startsWith("bridge_");
                if (!isStair && !isBridge) continue;
                double[] px = nodePx(n);
                double sr = 8.5;
                gc.setFill(Color.web(isStair ? "#800000ee" : "#1565C0ee"));
                gc.fillOval(px[0]-sr, px[1]-sr, sr*2, sr*2);
                gc.setStroke(Color.WHITE); gc.setLineWidth(1.5);
                gc.strokeOval(px[0]-sr, px[1]-sr, sr*2, sr*2);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("System", FontWeight.BOLD, 10));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(isStair ? "↕" : "⇒", px[0], px[1] + 3.5);
                gc.setTextAlign(TextAlignment.LEFT);
                gc.setFont(Font.font("System", 9));
                gc.setLineWidth(1);
            }
        }

        // Pending selection markers (shown before route is computed)
        if (path == null) {
            for (int si = 0; si < 2; si++) {
                Room pr = si == 0 ? selectedFrom : selectedTo;
                if (pr == null || pr.mapX == null || pr.mapY == null) continue;
                int rfl = pr.floor != null ? pr.floor : 1;
                if (rfl != fl || !roomMatchesView(pr)) continue;
                double[] ppx = roomPxMap.get(roomId(pr));
                if (ppx == null) continue;
                double rad = 11;
                gc.setFill(si == 0 ? Color.web("#22aa44bb") : Color.web("#cc2222bb"));
                gc.fillOval(ppx[0]-rad, ppx[1]-rad, rad*2, rad*2);
                gc.setStroke(Color.WHITE); gc.setLineWidth(2);
                gc.strokeOval(ppx[0]-rad, ppx[1]-rad, rad*2, rad*2);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("System", FontWeight.BOLD, 9));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(si == 0 ? "S" : "E", ppx[0], ppx[1] + 3.5);
                gc.setTextAlign(TextAlignment.LEFT);
            }
        }

        // Room dots — hovered room drawn last so its tooltip is on top
        String startId = (path!=null && !path.isEmpty()) ? path.get(0).id()             : null;
        String endId   = (path!=null && !path.isEmpty()) ? path.get(path.size()-1).id() : null;

        Room hoveredRoom = null; double[] hoveredPx = null;
        for (Room r : allRooms) {
            int rfl = r.floor != null ? r.floor : 1;
            if (rfl != fl || !roomMatchesView(r) || r.mapX == null || r.mapY == null) continue;
            String rid = roomId(r);
            double[] px = roomPxMap.get(rid);
            if (px == null) continue;
            if (isHovered(px[0], px[1])) { hoveredRoom = r; hoveredPx = px; continue; }
            drawDot(gc, px[0], px[1], r, pathIds.contains(rid), rid.equals(startId), rid.equals(endId), false);
        }
        if (hoveredRoom != null) {
            String rid = roomId(hoveredRoom);
            drawDot(gc, hoveredPx[0], hoveredPx[1], hoveredRoom,
                pathIds.contains(rid), rid.equals(startId), rid.equals(endId), true);
        }

        drawFloorBadge(gc, fl);
        drawLegend(gc);
    }

    // ── Schematic placeholder (shown when floor plan image is missing) ─────────
    private void drawSchematic(GraphicsContext gc, int fl) {
        gc.setFill(Color.web("#f0ede8"));
        gc.fillRect(0, 0, CW, CH);
        gc.setFill(Color.web("#ffffff"));
        gc.fillRoundRect(18, 18, CW - 36, CH - 36, 12, 12);
        gc.setStroke(Color.web("#800000")); gc.setLineWidth(2);
        gc.strokeRoundRect(18, 18, CW - 36, CH - 36, 12, 12);
        gc.setFill(Color.web("#800000"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 15));
        gc.fillText(mainBuilding ? "Lab Schools — Main Campus" : "Kovler Athletic Center", 36, 52);
        gc.setFill(Color.web("#aaaaaa"));
        gc.setFont(Font.font("System", 11));
        gc.fillText("Drop floor" + fl + ".png into ~/.lablife/floorplan/", 36, 76);
        gc.fillText("to see the real floor plan here.", 36, 93);
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Room dot ──────────────────────────────────────────────────────────────
    private void drawDot(GraphicsContext gc, double px, double py, Room r,
                         boolean onPath, boolean isStart, boolean isEnd, boolean hovered) {
        String clr   = CAT_CLR.getOrDefault(r.category != null ? r.category.toLowerCase() : "", DEF_CLR);
        double baseR = dotRadius(r);

        if (hovered) {
            // Outer hover ring scales with room size
            double hR = Math.max(BIG_R, baseR * 2.2);
            gc.setFill(Color.WHITE);
            gc.fillOval(px-hR, py-hR, hR*2, hR*2);
            gc.setStroke(Color.web(clr)); gc.setLineWidth(2.5);
            gc.strokeOval(px-hR, py-hR, hR*2, hR*2);
            gc.setFill(Color.web(clr));
            double innerR = Math.max(4.0, baseR * 0.7);
            gc.fillOval(px-innerR, py-innerR, innerR*2, innerR*2);
            drawTooltip(gc, px, py, r, clr, hR);
        } else {
            // Scale dot to category; start/end always at least 10 px so "S"/"E" fits
            double rad = (isStart || isEnd) ? Math.max(10.0, baseR + 2)
                       : onPath             ? baseR + 2
                       :                      baseR;
            Color fillClr = isStart ? Color.web("#22aa44")
                          : isEnd   ? Color.web("#cc2222")
                          : onPath  ? Color.web("#800000")
                                    : Color.web(clr, 0.85);
            gc.setFill(Color.web("#00000020"));
            gc.fillOval(px-rad+1, py-rad+1, rad*2, rad*2);
            gc.setFill(fillClr);
            gc.fillOval(px-rad, py-rad, rad*2, rad*2);
            if (isStart || isEnd) {
                gc.setStroke(Color.WHITE); gc.setLineWidth(2);
                gc.strokeOval(px-rad, py-rad, rad*2, rad*2);
                gc.setFill(Color.WHITE);
                int labelPt = (int) Math.max(7, rad * 0.75);
                gc.setFont(Font.font("System", FontWeight.BOLD, labelPt));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(isStart ? "S" : "E", px, py + labelPt * 0.4);
                gc.setTextAlign(TextAlignment.LEFT);
            } else {
                gc.setStroke(Color.web(clr, 0.4)); gc.setLineWidth(1);
                gc.strokeOval(px-rad, py-rad, rad*2, rad*2);
            }
        }
        gc.setLineWidth(1);
        gc.setFont(Font.font("System", 9));
    }

    // ── Category-based dot radius ─────────────────────────────────────────────
    // Larger rooms get bigger dots so they fill (and don't overflow) their drawn area.
    private double dotRadius(Room r) {
        if (r.category == null) return DOT_R;
        return switch (r.category.toLowerCase()) {
            case "gym"                        -> 13;
            case "auditorium"                 -> 11;
            case "cafeteria"                  -> 10;
            case "library", "studio"          -> 9;
            case "lab"                        -> 8;
            case "classroom", "meeting"       -> 7;
            case "office"                     -> 5;
            default                           -> DOT_R;
        };
    }

    // ── Tooltip ───────────────────────────────────────────────────────────────
    private void drawTooltip(GraphicsContext gc, double px, double py, Room r, String accentClr, double outerR) {
        double tw = 150, th = 48;
        double tx = Math.max(8, Math.min(px - tw/2, CW - tw - 8));
        double ty = py - outerR - th - 10;
        boolean above = ty > 8;
        if (!above) ty = py + outerR + 8;

        gc.setFill(Color.web("#00000022"));
        gc.fillRoundRect(tx+2, ty+2, tw, th, 7, 7);
        gc.setFill(Color.WHITE);
        gc.fillRoundRect(tx, ty, tw, th, 7, 7);
        gc.setFill(Color.web(accentClr));
        gc.fillRoundRect(tx, ty, 5, th, 7, 7);
        gc.fillRect(tx+2, ty, 3, th);
        gc.setStroke(Color.web("#d8d8d8")); gc.setLineWidth(1);
        gc.strokeRoundRect(tx, ty, tw, th, 7, 7);

        String name = r.name != null ? r.name : "Room";
        if (name.length() > 22) name = name.substring(0, 21) + "…";
        gc.setFill(Color.web("#1a1a1a"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 11));
        gc.fillText(name, tx+10, ty+18);

        String cat = r.category  != null ? r.category  : "";
        String num = r.roomNumber != null ? r.roomNumber : "";
        String sub = num.isEmpty() ? cat : (cat.isEmpty() ? num : num + " · " + cat);
        if (sub.length() > 24) sub = sub.substring(0, 23) + "…";
        gc.setFill(Color.web("#888888"));
        gc.setFont(Font.font("System", 9));
        gc.fillText(sub, tx+10, ty+33);

        gc.setFill(Color.WHITE);
        double ax = Math.max(px, tx+10); ax = Math.min(ax, tx+tw-10);
        if (above) {
            gc.fillPolygon(new double[]{ax-5,ax+5,ax}, new double[]{ty+th,ty+th,ty+th+7}, 3);
        } else {
            gc.fillPolygon(new double[]{ax-5,ax+5,ax}, new double[]{ty,ty,ty-7}, 3);
        }
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Floor badge ───────────────────────────────────────────────────────────
    private void drawFloorBadge(GraphicsContext gc, int fl) {
        String text = (mainBuilding ? "Level " : "Kovler L") + fl;
        gc.setFill(Color.web("#80000011"));
        gc.fillRoundRect(5, 5, 72, 24, 5, 5);
        gc.setStroke(Color.web("#80000055")); gc.setLineWidth(1);
        gc.strokeRoundRect(5, 5, 72, 24, 5, 5);
        gc.setFill(Color.web("#800000"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 11));
        gc.fillText(text, 12, 21);
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Legend ────────────────────────────────────────────────────────────────
    private void drawLegend(GraphicsContext gc) {
        double lx = CW - 158, ly = CH - 84;
        gc.setFill(Color.web("#ffffffee"));
        gc.fillRoundRect(lx-6, ly-18, 154, 90, 7, 7);
        gc.setStroke(Color.web("#cccccc")); gc.setLineWidth(0.8);
        gc.strokeRoundRect(lx-6, ly-18, 154, 90, 7, 7);

        gc.setFont(Font.font("System", FontWeight.BOLD, 9));
        gc.setFill(Color.web("#333333")); gc.fillText("Legend", lx, ly - 5);
        gc.setFont(Font.font("System", 9));

        gc.setStroke(Color.web("#800000")); gc.setLineWidth(3.5);
        gc.strokeLine(lx, ly+10, lx+18, ly+10);
        gc.setFill(Color.web("#333333")); gc.fillText("Route", lx+22, ly+14);

        gc.setFill(Color.web("#22aa44")); gc.fillOval(lx,    ly+24, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Start", lx+15, ly+33);

        gc.setFill(Color.web("#cc2222")); gc.fillOval(lx+74, ly+24, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("End",   lx+89, ly+33);

        gc.setFill(Color.web("#0891b2")); gc.fillOval(lx,    ly+44, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Classroom", lx+15, ly+54);

        gc.setFill(Color.web("#2563eb")); gc.fillOval(lx+74, ly+44, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Office",    lx+89, ly+54);

        gc.setFill(Color.web("#16a34a")); gc.fillOval(lx,    ly+62, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Lab",       lx+15, ly+72);

        gc.setFill(Color.web("#be185d")); gc.fillOval(lx+74, ly+62, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Auditorium",lx+89, ly+72);

        gc.setLineWidth(1);
    }

    // ── L-shape corner for room → corridor transitions ────────────────────────
    private double[] corridorCorner(double[] room, double[] corr, String corrId) {
        if (isOnVerticalCorridor(corrId)) {
            return new double[]{ corr[0], room[1] };
        } else {
            return new double[]{ room[0], corr[1] };
        }
    }

    private boolean isOnVerticalCorridor(String nodeId) {
        if (nodeId == null) return false;
        return nodeId.endsWith("_sw") || nodeId.endsWith("_se")
            || nodeId.endsWith("_nw") || nodeId.endsWith("_ne")
            || nodeId.endsWith("_ws")
            || (nodeId.endsWith("_s") && !nodeId.startsWith("bridge_"));
    }

    // ── Node → canvas pixel ───────────────────────────────────────────────────
    private double[] nodePx(PathNode n) {
        if (n.id().startsWith("room_")) {
            double[] p = roomPxMap.get(n.id());
            return p != null ? p : new double[]{ CW/2, CH/2 };
        }
        // Corridor node: normalized coordinates scale to canvas
        return new double[]{ n.x() * CW, n.y() * CH };
    }

    // ── Hover test ────────────────────────────────────────────────────────────
    private boolean isHovered(double px, double py) {
        if (hoverX < 0) return false;
        double dx = hoverX-px, dy = hoverY-py;
        return dx*dx + dy*dy <= HIT_R*HIT_R;
    }

    // ── Directions panel ──────────────────────────────────────────────────────
    private void showDirections(List<PathNode> path) {
        directionsBox.getChildren().clear();
        if (path == null || path.isEmpty()) return;

        // Collect all floors in the route so user knows what to look at
        Set<Integer> floors = new LinkedHashSet<>();
        for (PathNode n : path) floors.add(n.floor());

        for (String step : buildSteps(path)) {
            Label l = new Label(step); l.setWrapText(true);
            l.setStyle("-fx-font-size:12;-fx-text-fill:#333333;-fx-padding:5 8;"
                + "-fx-background-color:#f9f9f9;-fx-border-color:#eeeeee;-fx-border-width:0 0 1 0;");
            directionsBox.getChildren().add(l);
        }

        // Travel time + step count summary
        double td = 0; int fc = 0;
        for (int i = 0; i < path.size()-1; i++) {
            PathNode a = path.get(i), b = path.get(i+1);
            td += euPt(a.x(), a.y(), b.x(), b.y());
            if (a.floor() != b.floor()) fc++;
        }
        int est = Math.max(1, (int) Math.ceil(td / 0.15 + fc * 0.5));
        int stepCount = directionsBox.getChildren().size();
        String fcStr = fc == 0 ? "same floor" : fc + " floor change" + (fc != 1 ? "s" : "");
        Label tl = new Label("~" + est + " min  ·  " + stepCount + " steps  ·  " + fcStr);
        tl.setStyle("-fx-font-size:11;-fx-text-fill:#800000;-fx-font-weight:bold;-fx-padding:6 8 2 8;");
        directionsBox.getChildren().add(0, tl);

        // Floor hint if route spans multiple floors
        if (floors.size() > 1) {
            String floorList = floors.stream().map(Object::toString)
                .reduce((a, b) -> a + ", " + b).orElse("");
            Label hint = new Label("Use the floor buttons to see each level: " + floorList);
            hint.setWrapText(true);
            hint.setStyle("-fx-font-size:10;-fx-text-fill:#888888;-fx-padding:2 8 6 8;-fx-font-style:italic;");
            directionsBox.getChildren().add(1, hint);
        }
    }

    private List<String> buildSteps(List<PathNode> path) {
        List<String> s = new ArrayList<>();
        if (path.isEmpty()) return s;
        PathNode first = path.get(0), last = path.get(path.size()-1);
        s.add(numStr(1) + "Start at " + displayName(first) + "  [Floor " + first.floor() + "]");
        String prevB = buildingOf(first.id());
        PathNode prevDir = first;
        int stepNum = 2;
        for (int i = 1; i < path.size(); i++) {
            PathNode cur = path.get(i), prev = path.get(i-1);
            if (cur.floor() != prev.floor()) {
                String dir = cur.floor() > prev.floor() ? "up ↑" : "down ↓";
                s.add(numStr(stepNum++) + "Take stairs " + dir + "  →  Floor " + cur.floor());
                prevB = buildingOf(cur.id());
                prevDir = cur;
                continue;
            }
            if (cur.id().startsWith("bridge_")) {
                s.add(numStr(stepNum++) + "Walk through " + cur.label());
                prevDir = cur;
                continue;
            }
            String curB = buildingOf(cur.id());
            if (curB != null && !curB.equals(prevB) && prevB != null) {
                String dh = dirHint(prevDir, cur);
                String suffix = dh.isEmpty() ? "" : " heading " + dh;
                s.add(numStr(stepNum++) + "Enter " + curB + suffix + "  [Floor " + cur.floor() + "]");
                prevB = curB;
                prevDir = cur;
                continue;
            }
            prevB = curB;
            // Detect significant turn at corridor junctions and emit a direction step
            if (!cur.id().startsWith("room_") && i < path.size() - 1) {
                PathNode next = path.get(i + 1);
                if (next.floor() == cur.floor() && !next.id().startsWith("room_")) {
                    double inDx = cur.x() - prevDir.x(), inDy = cur.y() - prevDir.y();
                    double outDx = next.x() - cur.x(), outDy = next.y() - cur.y();
                    double cross  = inDx * outDy - inDy * outDx;
                    double inLen  = Math.sqrt(inDx*inDx + inDy*inDy);
                    double outLen = Math.sqrt(outDx*outDx + outDy*outDy);
                    if (inLen > 0.05 && outLen > 0.05 && Math.abs(cross) / (inLen * outLen) > 0.55) {
                        String turn = cross < 0 ? "Turn right" : "Turn left";
                        String dh   = dirHint(cur, next);
                        if (!dh.isEmpty()) {
                            s.add(numStr(stepNum++) + turn + " and head " + dh);
                            prevDir = cur;
                        }
                    }
                }
            }
        }
        s.add(numStr(stepNum) + "Arrive at " + displayName(last) + "  [Floor " + last.floor() + "]");
        return s;
    }

    private String numStr(int n) {
        String[] c = {"①","②","③","④","⑤","⑥","⑦","⑧","⑨","⑩","⑪","⑫","⑬","⑭","⑮"};
        return (n >= 1 && n <= c.length) ? c[n-1] + " " : n + ". ";
    }

    private String dirHint(PathNode from, PathNode to) {
        double dx = to.x() - from.x(), dy = to.y() - from.y();
        double adx = Math.abs(dx), ady = Math.abs(dy);
        if (adx < 0.02 && ady < 0.02) return "";
        if (adx > ady * 1.5) return dx > 0 ? "east →" : "west ←";
        if (ady > adx * 1.5) return dy > 0 ? "south ↓" : "north ↑";
        if (dx > 0)          return dy > 0 ? "southeast" : "northeast";
        return dy > 0 ? "southwest" : "northwest";
    }

    private String displayName(PathNode n) {
        String lbl = n.label();
        return lbl != null ? lbl : n.id();
    }

    private String buildingOf(String id) {
        if (id == null) return null;
        if (id.startsWith("room_")) {
            try {
                int rid = Integer.parseInt(id.substring(5));
                for (Room r : allRooms) if (r.id == rid) {
                    String b = r.building;
                    if (b == null) return null;
                    if (b.equals("Judd") || b.equals("Belfield")) return "Judd Hall";
                    if (b.equals("Gordon Parks"))                  return "Gordon Parks";
                    if (b.equals("Blaine"))                        return "Blaine";
                    if (b.equals("Kovler") || b.equals("Sunny"))   return "Kovler";
                    return b;
                }
            } catch (NumberFormatException ignored) {}
            return null;
        }
        if (id.startsWith("j"))   return "Judd Hall";
        if (id.startsWith("gp"))  return "Gordon Parks";
        if (id.startsWith("bl"))  return "Blaine";
        if (id.startsWith("kv"))  return "Kovler";
        return null;  // bridge nodes have no building label
    }

    // ── Load floor plan images ────────────────────────────────────────────────
    private void loadFloorPlanImages() {
        Path dir = Path.of(System.getProperty("user.home"), ".lablife", "floorplan");
        for (int i = 0; i <= 4; i++) {
            Path src = firstExisting(dir.resolve("floor" + i + ".png"), dir.resolve("floor" + i + ".jpg"));
            if (src != null) {
                try {
                    floorImages[i] = new Image(src.toUri().toString(), CW, CH, false, true);
                } catch (Exception ignored) {}
            }
        }
        for (int i = 1; i <= 3; i++) {
            Path src = firstExisting(dir.resolve("kovler" + i + ".png"), dir.resolve("kovler" + i + ".jpg"));
            if (src != null) {
                try {
                    kovlerImages[i - 1] = new Image(src.toUri().toString(), CW, CH, false, true);
                } catch (Exception ignored) {}
            }
        }
    }

    private Path firstExisting(Path... paths) {
        for (Path p : paths) if (Files.exists(p)) return p;
        return null;
    }
}
