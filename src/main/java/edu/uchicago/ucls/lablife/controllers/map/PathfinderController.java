package edu.uchicago.ucls.lablife.controllers.map;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.image.Image;
import javafx.scene.text.TextAlignment;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class PathfinderController implements Initializable {

    // ── FXML ─────────────────────────────────────────────────────────────────
    @FXML private Canvas           mapCanvas;
    @FXML private VBox             directionsBox;
    @FXML private TextField        fromField;
    @FXML private TextField        toField;
    @FXML private ListView<String> fromList;
    @FXML private ListView<String> toList;
    @FXML private Label            statusLabel;
    @FXML private Button           btnFloor1;
    @FXML private Button           btnFloor2;
    @FXML private Button           btnFloor3;

    // ── Data types ────────────────────────────────────────────────────────────
    record PathNode(String id, double x, double y, int floor, String label) {}

    // ── State ─────────────────────────────────────────────────────────────────
    private final RoomRepository           repo      = new RoomRepository();
    private       List<Room>               allRooms  = new ArrayList<>();
    private       List<PathNode>           corridors = new ArrayList<>();
    private final Map<String,List<Object[]>> graph   = new HashMap<>();
    private final Map<String, double[]>    roomPxMap = new HashMap<>();  // precomputed positions

    // Floor plan images — loaded from ~/.lablife/floorplan/floor{N}.png if present
    private final Image[] floorImages = new Image[3];
    private       boolean imageMode   = false;

    private Room           selectedFrom;
    private Room           selectedTo;
    private int            currentFloor = 1;
    private List<PathNode> currentPath  = null;
    private double         hoverX       = -1;
    private double         hoverY       = -1;

    // ── Canvas dimensions ─────────────────────────────────────────────────────
    private static final double CW = 700, CH = 430;

    // ── Building pixel bounds ─────────────────────────────────────────────────
    // Judd Hall  – main historic building (left, large)
    private static final int JD_X1 = 22,  JD_Y1 = 42,  JD_X2 = 335, JD_Y2 = 388;
    // Belfield   – small corner connector between Judd and Gordon Parks
    private static final int BE_X1 = 335, BE_Y1 = 155, BE_X2 = 380, BE_Y2 = 275;
    // Gordon Parks Arts Center (right of Belfield)
    private static final int GP_X1 = 380, GP_Y1 = 58,  GP_X2 = 548, GP_Y2 = 388;
    // Kovler Athletic Center (across Kenwood Ave, floor 1 only)
    private static final int KV_X1 = 596, KV_Y1 = 78,  KV_X2 = 672, KV_Y2 = 388;

    // Kenwood Ave separator x
    private static final int KENWOOD_X = 572;

    // ── Stairwell pixel centres ───────────────────────────────────────────────
    // Judd Hall – 3 stairwells, each connecting floors 1–3
    // Based on actual Judd Hall layout: NW corner, centre-north, east (near Belfield)
    private static final double[] J_STAIR_NW  = {68,  75};   // FL1–3
    private static final double[] J_STAIR_CN  = {190, 75};   // FL1–3
    private static final double[] J_STAIR_E   = {308, 215};  // FL1–3, near Belfield link
    // Gordon Parks – 1 stairwell connecting floors 1–2 (south end)
    private static final double[] GP_STAIR    = {430, 350};  // FL1–2

    // ── Category accent colours ───────────────────────────────────────────────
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

    // ── Corridor schematic pixel positions ────────────────────────────────────
    // Used when the path line passes through a corridor waypoint
    private static final Map<String,double[]> CORR_PX = Map.ofEntries(
        Map.entry("be1_hall",      new double[]{178, 215}),  // Judd F1 main hall
        Map.entry("be1_stairs",    J_STAIR_NW),
        Map.entry("be2_hall",      new double[]{178, 215}),
        Map.entry("be2_stairs",    J_STAIR_NW),
        Map.entry("be3_hall",      new double[]{178, 215}),
        Map.entry("be3_stairs",    J_STAIR_NW),
        Map.entry("corridor_mid",  new double[]{357, 215}),  // Belfield connector
        Map.entry("corridor_east", new double[]{383, 215}),  // GP entrance from Belfield
        Map.entry("gp1_hall",      new double[]{464, 223}),
        Map.entry("gp1_stairs",    GP_STAIR),
        Map.entry("gp2_hall",      new double[]{464, 223}),
        Map.entry("gp2_stairs",    GP_STAIR),
        Map.entry("kv_entry",      new double[]{600, 234}),
        Map.entry("kv_hall",       new double[]{634, 234})
    );

    // ── Dot sizes ─────────────────────────────────────────────────────────────
    private static final double DOT_R   = 6;   // normal radius
    private static final double BIG_R   = 16;  // expanded on hover
    private static final double HIT_R   = 18;  // hover detection radius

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

        // Hover events
        mapCanvas.setOnMouseMoved(e -> {
            hoverX = e.getX(); hoverY = e.getY();
            drawFloor(currentPath);
        });
        mapCanvas.setOnMouseExited(e -> {
            hoverX = -1; hoverY = -1;
            drawFloor(currentPath);
        });

        setFloor(1);
    }

    // ── Precompute room pixel positions ───────────────────────────────────────
    private void computeRoomPositions() {
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            roomPxMap.put(roomId(r), computePx(r));
        }
    }

    private double[] computePx(Room r) {
        double mx = r.mapX, my = r.mapY;
        // When a real floor plan image is loaded, coordinates map directly to canvas pixels.
        // Room mapX/mapY values will need to be recalibrated to the actual image once received.
        if (imageMode) return new double[]{ mx * CW, my * CH };
        String bld = r.building != null ? r.building : "";
        return switch (bld) {
            case "Belfield", "Judd" -> new double[]{
                lerp(JD_X1 + 35, JD_X2 - 35, (mx - 0.09) / 0.21),
                lerp(JD_Y1 + 35, JD_Y2 - 35, (my - 0.18) / 0.64)
            };
            case "Gordon Parks" -> new double[]{
                lerp(GP_X1 + 22, GP_X2 - 22, (mx - 0.40) / 0.07),
                lerp(GP_Y1 + 30, GP_Y2 - 30, (my - 0.27) / 0.30)
            };
            case "Kovler" -> new double[]{
                lerp(KV_X1 + 12, KV_X2 - 12, (mx - 0.79) / 0.04),
                lerp(KV_Y1 + 40, KV_Y2 - 40, (my - 0.53) / 0.06)
            };
            case "Jackman" -> new double[]{CW - 40, 80};
            default        -> new double[]{CW / 2, CH / 2};
        };
    }

    // ── Floor selection ───────────────────────────────────────────────────────
    @FXML private void onFloor1() { setFloor(1); }
    @FXML private void onFloor2() { setFloor(2); }
    @FXML private void onFloor3() { setFloor(3); }

    private void setFloor(int fl) {
        currentFloor = fl;
        String on  = "-fx-background-color:#800000;-fx-text-fill:white;-fx-font-size:12;"
                   + "-fx-font-weight:bold;-fx-padding:5 16;-fx-background-radius:4;-fx-cursor:hand;";
        String off = "-fx-background-color:white;-fx-text-fill:#800000;-fx-font-size:12;"
                   + "-fx-font-weight:bold;-fx-border-color:#800000;-fx-border-width:1;"
                   + "-fx-border-radius:4;-fx-background-radius:4;-fx-padding:5 16;-fx-cursor:hand;";
        btnFloor1.setStyle(fl == 1 ? on : off);
        btnFloor2.setStyle(fl == 2 ? on : off);
        btnFloor3.setStyle(fl == 3 ? on : off);
        drawFloor(currentPath);
    }

    // ── Graph ─────────────────────────────────────────────────────────────────
    private void buildGraph() {
        int[] fls  = {1,1,2,2,3,3,1,1,1,1,2,2,1,1};
        double[][] nxy = {
            {0.15,0.24},{0.12,0.30},{0.15,0.53},{0.12,0.30},
            {0.15,0.74},{0.12,0.30},{0.25,0.30},{0.33,0.30},
            {0.43,0.36},{0.43,0.44},{0.43,0.51},{0.43,0.44},
            {0.72,0.50},{0.81,0.56}
        };
        String[] ids = {"be1_hall","be1_stairs","be2_hall","be2_stairs",
                        "be3_hall","be3_stairs","corridor_mid","corridor_east",
                        "gp1_hall","gp1_stairs","gp2_hall","gp2_stairs",
                        "kv_entry","kv_hall"};
        String[] lbs = {"Judd Hall","Judd Stairwell A","Judd Hall","Judd Stairwell A",
                        "Judd Hall","Judd Stairwell A","Belfield Connector","Belfield Connector",
                        "Gordon Parks Hall","Gordon Parks Stairwell","Gordon Parks Hall",
                        "Gordon Parks Stairwell","Kovler Entry","Kovler Hall"};
        List<PathNode> list = new ArrayList<>();
        for (int i = 0; i < ids.length; i++)
            list.add(new PathNode(ids[i], nxy[i][0], nxy[i][1], fls[i], lbs[i]));
        corridors = list;

        for (PathNode n : corridors) graph.put(n.id(), new ArrayList<>());
        for (Room r : allRooms) if (r.mapX != null && r.mapY != null) graph.put(roomId(r), new ArrayList<>());

        addEdge("be1_hall","be1_stairs",   dist("be1_hall","be1_stairs"),      false);
        addEdge("be1_stairs","be2_stairs", 0.25,                               true);
        addEdge("be2_stairs","be2_hall",   dist("be2_stairs","be2_hall"),      false);
        addEdge("be2_stairs","be3_stairs", 0.25,                               true);
        addEdge("be3_stairs","be3_hall",   dist("be3_stairs","be3_hall"),      false);
        addEdge("be1_stairs","corridor_mid",dist("be1_stairs","corridor_mid"), false);
        addEdge("corridor_mid","corridor_east",dist("corridor_mid","corridor_east"),false);
        addEdge("corridor_east","gp1_hall",dist("corridor_east","gp1_hall"),   false);
        addEdge("gp1_hall","gp1_stairs",   dist("gp1_hall","gp1_stairs"),      false);
        addEdge("gp1_stairs","gp2_stairs", 0.25,                               true);
        addEdge("gp2_stairs","gp2_hall",   dist("gp2_stairs","gp2_hall"),      false);
        addEdge("gp1_hall","kv_entry",     dist("gp1_hall","kv_entry"),        false);
        addEdge("kv_entry","kv_hall",      dist("kv_entry","kv_hall"),         false);

        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            int rfl = r.floor != null ? r.floor : 1;
            PathNode best = null; double bestD = Double.MAX_VALUE;
            for (PathNode c : corridors) {
                if (c.floor() != rfl) continue;
                double d = eu(r.mapX, r.mapY, c.x(), c.y());
                if (d < bestD) { bestD = d; best = c; }
            }
            if (best != null) addEdge(roomId(r), best.id(), bestD, false);
        }
    }

    private String roomId(Room r) { return "room_" + r.id; }
    private double eu(double x1,double y1,double x2,double y2) {
        double dx=x2-x1,dy=y2-y1; return Math.sqrt(dx*dx+dy*dy);
    }
    private double dist(String a, String b) {
        PathNode na=cn(a), nb=cn(b);
        return (na==null||nb==null) ? 0.25 : eu(na.x(),na.y(),nb.x(),nb.y());
    }
    private PathNode cn(String id) {
        for (PathNode n : corridors) if (n.id().equals(id)) return n; return null;
    }
    private void addEdge(String a,String b,double w,boolean stair) {
        graph.computeIfAbsent(a,k->new ArrayList<>()).add(new Object[]{b,w,stair});
        graph.computeIfAbsent(b,k->new ArrayList<>()).add(new Object[]{a,w,stair});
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
                    d.put(v,alt); p.put(v,u); q.remove(v); q.add(v);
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
        field.textProperty().addListener((obs,old,val) -> {
            if (val == null || val.isBlank()) {
                list.setVisible(false); list.setManaged(false);
                if (isFrom) selectedFrom=null; else selectedTo=null; return;
            }
            String lo = val.toLowerCase();
            List<String> m = allRooms.stream()
                .filter(r -> r.name!=null && r.name.toLowerCase().contains(lo))
                .map(r->r.name).limit(8).toList();
            if (m.isEmpty()) { list.setVisible(false); list.setManaged(false); }
            else { list.getItems().setAll(m); list.setVisible(true); list.setManaged(true); }
        });
        list.setOnMouseClicked(e -> {
            String sel = list.getSelectionModel().getSelectedItem();
            if (sel==null) return;
            field.setText(sel); list.setVisible(false); list.setManaged(false);
            Room found = allRooms.stream().filter(r->sel.equals(r.name)).findFirst().orElse(null);
            if (isFrom) selectedFrom=found; else selectedTo=found;
        });
    }

    // ── Public API (called from MapDashboardController via Get Directions) ───
    public void setDestination(Room r) {
        selectedTo = r;
        toField.setText(r.name != null ? r.name : "");
        toList.setVisible(false);
        toList.setManaged(false);
        fromField.requestFocus();
        fromField.selectAll();
    }

    // ── Find Route ────────────────────────────────────────────────────────────
    @FXML
    private void onFindRoute() {
        if (selectedFrom==null || selectedTo==null) {
            statusLabel.setText("Select both a start and destination."); return;
        }
        if (selectedFrom.id == selectedTo.id) {
            statusLabel.setText("Start and destination are the same."); return;
        }
        List<PathNode> path = dijkstra(roomId(selectedFrom), roomId(selectedTo));
        if (path.isEmpty()) {
            statusLabel.setText("No route found."); currentPath=null; drawFloor(null); return;
        }
        statusLabel.setText("");
        currentPath = path;
        int startFl = selectedFrom.floor!=null ? selectedFrom.floor : 1;
        setFloor(startFl);
        showDirections(path);
    }

    // ── Drawing ───────────────────────────────────────────────────────────────
    private void drawFloor(List<PathNode> path) {
        GraphicsContext gc = mapCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, CW, CH);

        int fl = currentFloor;

        if (imageMode && floorImages[fl - 1] != null) {
            // Real floor plan: draw as background, room dots overlay on top
            gc.drawImage(floorImages[fl - 1], 0, 0, CW, CH);
        } else {
            // Schematic fallback while floor plan is pending
            gc.setFill(Color.web("#e8e5e0"));
            gc.fillRect(0, 0, CW, CH);
        }

        // Collect path node ids on this floor for highlighting
        Set<String> pathIds  = new HashSet<>();
        Set<String> stairIds = new HashSet<>();
        int nextFloor = -1;
        if (path != null) {
            for (PathNode n : path) pathIds.add(n.id());
            for (int i=0; i<path.size()-1; i++) {
                if (path.get(i).floor() != path.get(i+1).floor()) {
                    stairIds.add(path.get(i).id());
                    stairIds.add(path.get(i+1).id());
                    if (path.get(i).floor() == fl) nextFloor = path.get(i+1).floor();
                }
            }
        }

        if (!imageMode) {
            // ── Draw buildings (schematic mode only) ──────────────────────────
            drawBuilding(gc, JD_X1, JD_Y1, JD_X2-JD_X1, JD_Y2-JD_Y1, "#ffffff", "#800000",
                         "Judd Hall", "Historic Campus · 1362 E 59th St");
            drawBelfield(gc);
            if (fl <= 2) {
                drawBuilding(gc, GP_X1, GP_Y1, GP_X2-GP_X1, GP_Y2-GP_Y1, "#fffaf0", "#800000",
                             "Gordon Parks", "Arts Center");
            }
            if (fl == 1) {
                gc.setStroke(Color.web("#b0a898")); gc.setLineWidth(2.5);
                gc.setLineDashes(8, 5);
                gc.strokeLine(KENWOOD_X, 30, KENWOOD_X, CH - 20);
                gc.setLineDashes();
                gc.setFill(Color.web("#888880"));
                gc.setFont(Font.font("System", 8));
                gc.save(); gc.translate(KENWOOD_X - 8, CH/2 + 32); gc.rotate(-90);
                gc.fillText("Kenwood Ave", 0, 0); gc.restore();
                drawBuilding(gc, KV_X1, KV_Y1, KV_X2-KV_X1, KV_Y2-KV_Y1, "#f0f5ff", "#800000",
                             "Kovler", "Athletic Center");
            }
            drawPendingNote(gc, fl);
        }

        // ── Interior hallway lines (schematic only) ───────────────────────
        if (!imageMode) drawHallways(gc, fl);

        // ── Stairwell markers ──────────────────────────────────────────────
        drawStairMarkers(gc, fl, stairIds, nextFloor);

        // ── Path lines (drawn under dots) ─────────────────────────────────
        if (path != null && path.size() > 1) {
            gc.setLineWidth(3.5);
            gc.setStroke(Color.web("#800000"));
            List<double[]> segment = new ArrayList<>();
            for (PathNode n : path) {
                if (n.floor() != fl) { segment.clear(); continue; }
                double[] px = nodePx(n);
                segment.add(px);
                if (segment.size() >= 2) {
                    double[] a = segment.get(segment.size()-2), b = segment.get(segment.size()-1);
                    gc.strokeLine(a[0], a[1], b[0], b[1]);
                }
            }
        }

        // ── Room dots ─────────────────────────────────────────────────────
        String startId = (path!=null&&!path.isEmpty()) ? path.get(0).id() : null;
        String endId   = (path!=null&&!path.isEmpty()) ? path.get(path.size()-1).id() : null;

        // Draw non-hovered dots first, hovered dot last (stays on top)
        Room hoveredRoom = null; double[] hoveredPx = null;

        for (Room r : allRooms) {
            int rfl = r.floor!=null ? r.floor : 1;
            if (rfl != fl) continue;
            if (r.mapX==null || r.mapY==null) continue;
            String rid = roomId(r);
            double[] px = roomPxMap.get(rid);
            if (px==null) continue;
            boolean onPath  = pathIds.contains(rid);
            boolean isStart = rid.equals(startId);
            boolean isEnd   = rid.equals(endId);
            boolean hovered = isHovered(px[0], px[1]);
            if (hovered) { hoveredRoom=r; hoveredPx=px; continue; } // draw last
            drawDot(gc, px[0], px[1], r, onPath, isStart, isEnd, false);
        }

        // Draw hovered room on top
        if (hoveredRoom != null) {
            String rid = roomId(hoveredRoom);
            boolean onPath  = pathIds.contains(rid);
            boolean isStart = rid.equals(startId);
            boolean isEnd   = rid.equals(endId);
            drawDot(gc, hoveredPx[0], hoveredPx[1], hoveredRoom, onPath, isStart, isEnd, true);
        }

        // ── Floor label + legend ───────────────────────────────────────────
        drawFloorBadge(gc, fl);
        drawLegend(gc);
    }

    // ── Building shapes ───────────────────────────────────────────────────────
    private void drawBuilding(GraphicsContext gc, int x, int y, int w, int h,
                              String fill, String border, String title, String sub) {
        // Shadow
        gc.setFill(Color.web("#00000015"));
        gc.fillRoundRect(x+3, y+3, w, h, 10, 10);
        // Fill
        gc.setFill(Color.web(fill));
        gc.fillRoundRect(x, y, w, h, 10, 10);
        // Border
        gc.setStroke(Color.web(border)); gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, w, h, 10, 10);
        // Title
        gc.setFill(Color.web("#800000"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 12));
        gc.fillText(title, x+10, y+18);
        // Subtitle
        gc.setFill(Color.web("#999999"));
        gc.setFont(Font.font("System", 9));
        gc.fillText(sub, x+10, y+30);
        gc.setFont(Font.font("System", 9));
    }

    private void drawBelfield(GraphicsContext gc) {
        // Small connector between Judd and Gordon Parks
        gc.setFill(Color.web("#fffbe8"));
        gc.fillRect(BE_X1, BE_Y1, BE_X2-BE_X1, BE_Y2-BE_Y1);
        gc.setStroke(Color.web("#c0a030")); gc.setLineWidth(1.5);
        gc.strokeRect(BE_X1, BE_Y1, BE_X2-BE_X1, BE_Y2-BE_Y1);
        // Label rotated
        gc.setFill(Color.web("#806020"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 8));
        gc.save();
        gc.translate(BE_X1 + (BE_X2-BE_X1)/2.0 + 4, (BE_Y1+BE_Y2)/2.0 + 18);
        gc.rotate(-90);
        gc.fillText("Belfield", 0, 0);
        gc.restore();
        gc.setFont(Font.font("System", 9));
    }

    // ── Hallway lines (suggested corridors within buildings) ─────────────────
    private void drawHallways(GraphicsContext gc, int fl) {
        gc.setStroke(Color.web("#d8d0c8")); gc.setLineWidth(1);
        // Judd Hall – main E-W corridor at mid-height
        double jMidY = (JD_Y1 + JD_Y2) / 2.0;
        gc.strokeLine(JD_X1+15, jMidY, JD_X2-15, jMidY);
        // Judd Hall – N-S corridors at each stair position
        gc.strokeLine(J_STAIR_NW[0], JD_Y1+15, J_STAIR_NW[0], JD_Y2-15);
        gc.strokeLine(J_STAIR_CN[0], JD_Y1+15, J_STAIR_CN[0], jMidY);
        gc.strokeLine(J_STAIR_E[0],  JD_Y1+15, J_STAIR_E[0],  JD_Y2-15);
        if (fl <= 2) {
            // Gordon Parks – main N-S corridor
            double gpMidX = (GP_X1 + GP_X2) / 2.0;
            gc.strokeLine(gpMidX, GP_Y1+15, gpMidX, GP_Y2-15);
            gc.strokeLine(GP_X1+15, GP_STAIR[1], GP_X2-15, GP_STAIR[1]);
        }
        gc.setLineWidth(1);
    }

    // ── Stairwell markers ─────────────────────────────────────────────────────
    private void drawStairMarkers(GraphicsContext gc, int fl,
                                  Set<String> stairIds, int nextFloor) {
        // Judd Hall stairs – present on floors 1-3
        boolean juddA = stairIds.stream().anyMatch(id -> id.startsWith("be") && id.contains("stairs"));
        drawStairIcon(gc, J_STAIR_NW[0], J_STAIR_NW[1], "FL 1–3", juddA, nextFloor);
        drawStairIcon(gc, J_STAIR_CN[0], J_STAIR_CN[1], "FL 1–3", false, -1);
        drawStairIcon(gc, J_STAIR_E[0],  J_STAIR_E[1],  "FL 1–3", false, -1);
        // Gordon Parks stairs – floors 1-2 only
        if (fl <= 2) {
            boolean gpA = stairIds.stream().anyMatch(id -> id.startsWith("gp") && id.contains("stairs"));
            drawStairIcon(gc, GP_STAIR[0], GP_STAIR[1], "FL 1–2", gpA, nextFloor);
        }
    }

    private void drawStairIcon(GraphicsContext gc, double cx, double cy,
                               String label, boolean active, int nextFloor) {
        double r = 10;
        // Circle background
        gc.setFill(active ? Color.web("#fff3cd") : Color.web("#ececec"));
        gc.fillOval(cx-r, cy-r, r*2, r*2);
        gc.setStroke(active ? Color.web("#cc8800") : Color.web("#aaaaaa"));
        gc.setLineWidth(active ? 2 : 1);
        gc.strokeOval(cx-r, cy-r, r*2, r*2);
        // Stair zigzag lines inside
        gc.setStroke(active ? Color.web("#cc8800") : Color.web("#888888"));
        gc.setLineWidth(1);
        for (double yy = cy-5; yy <= cy+3; yy += 4) {
            gc.strokeLine(cx-4, yy, cx+4, yy+2);
        }
        // Label below
        gc.setFill(active ? Color.web("#cc8800") : Color.web("#999999"));
        gc.setFont(Font.font("System", active ? FontWeight.BOLD : FontWeight.NORMAL, 7));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, cx, cy + r + 9);
        // Floor-change indicator
        if (active && nextFloor > 0) {
            String arrow = nextFloor > currentFloor ? "▲ FL " + nextFloor : "▼ FL " + nextFloor;
            gc.setFill(Color.web("#cc8800ee"));
            gc.fillRoundRect(cx-22, cy-r-20, 44, 16, 4, 4);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("System", FontWeight.BOLD, 8));
            gc.fillText(arrow, cx, cy-r-9);
        }
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Room dot ──────────────────────────────────────────────────────────────
    private void drawDot(GraphicsContext gc, double px, double py,
                         Room r, boolean onPath, boolean isStart, boolean isEnd, boolean hovered) {
        String clr = CAT_CLR.getOrDefault(
            r.category!=null ? r.category.toLowerCase() : "", DEF_CLR);

        if (hovered) {
            // Expanded ring
            gc.setFill(Color.WHITE);
            gc.fillOval(px-BIG_R, py-BIG_R, BIG_R*2, BIG_R*2);
            gc.setStroke(Color.web(clr)); gc.setLineWidth(2.5);
            gc.strokeOval(px-BIG_R, py-BIG_R, BIG_R*2, BIG_R*2);
            // Small dot centre
            gc.setFill(Color.web(clr));
            gc.fillOval(px-4, py-4, 8, 8);
            // Tooltip
            drawTooltip(gc, px, py, r, clr);
        } else {
            double rad = onPath ? DOT_R + 1.5 : DOT_R;
            Color fillClr = isStart   ? Color.web("#22aa44")
                          : isEnd     ? Color.web("#cc2222")
                          : onPath    ? Color.web("#800000")
                                      : Color.web(clr, 0.85);
            // Shadow
            gc.setFill(Color.web("#00000020"));
            gc.fillOval(px-rad+1, py-rad+1, rad*2, rad*2);
            // Dot
            gc.setFill(fillClr);
            gc.fillOval(px-rad, py-rad, rad*2, rad*2);
            // White ring for start/end
            if (isStart || isEnd) {
                gc.setStroke(Color.WHITE); gc.setLineWidth(2);
                gc.strokeOval(px-rad, py-rad, rad*2, rad*2);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("System", FontWeight.BOLD, 7));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(isStart?"S":"E", px, py+2.5);
                gc.setTextAlign(TextAlignment.LEFT);
            } else {
                gc.setStroke(Color.web(clr, 0.4)); gc.setLineWidth(1);
                gc.strokeOval(px-rad, py-rad, rad*2, rad*2);
            }
        }
        gc.setLineWidth(1);
        gc.setFont(Font.font("System", 9));
    }

    // ── Tooltip ───────────────────────────────────────────────────────────────
    private void drawTooltip(GraphicsContext gc, double px, double py,
                             Room r, String accentClr) {
        double tw = 140, th = 46;
        double tx = Math.max(8, Math.min(px - tw/2, CW - tw - 8));
        double ty = py - BIG_R - th - 10;
        boolean above = ty > 8;
        if (!above) ty = py + BIG_R + 8;

        // Shadow
        gc.setFill(Color.web("#00000022"));
        gc.fillRoundRect(tx+2, ty+2, tw, th, 7, 7);
        // Background
        gc.setFill(Color.WHITE);
        gc.fillRoundRect(tx, ty, tw, th, 7, 7);
        // Accent left bar
        gc.setFill(Color.web(accentClr));
        gc.fillRoundRect(tx, ty, 5, th, 7, 7);
        gc.fillRect(tx+2, ty, 3, th);
        // Border
        gc.setStroke(Color.web("#d8d8d8")); gc.setLineWidth(1);
        gc.strokeRoundRect(tx, ty, tw, th, 7, 7);

        // Room name
        String name = r.name!=null ? r.name : "Room";
        if (name.length() > 20) name = name.substring(0,19) + "…";
        gc.setFill(Color.web("#1a1a1a"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 11));
        gc.fillText(name, tx+10, ty+17);

        // Sub-line: number · category
        String cat = r.category!=null ? r.category : "";
        String num = r.roomNumber!=null ? r.roomNumber : "";
        String sub = num.isEmpty() ? cat : (cat.isEmpty() ? num : num + " · " + cat);
        if (sub.length() > 22) sub = sub.substring(0,21)+"…";
        gc.setFill(Color.web("#888888"));
        gc.setFont(Font.font("System", 9));
        gc.fillText(sub, tx+10, ty+30);

        // Arrow pointer
        gc.setFill(Color.WHITE);
        double ax = Math.max(px, tx+10); ax = Math.min(ax, tx+tw-10);
        if (above) {
            double[] xs={ax-5,ax+5,ax}, ys={ty+th,ty+th,ty+th+7};
            gc.fillPolygon(xs,ys,3);
            gc.setStroke(Color.web("#d8d8d8")); gc.setLineWidth(1);
        } else {
            double[] xs={ax-5,ax+5,ax}, ys={ty,ty,ty-7};
            gc.fillPolygon(xs,ys,3);
        }
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Floor badge (top-left) ────────────────────────────────────────────────
    private void drawFloorBadge(GraphicsContext gc, int fl) {
        gc.setFill(Color.web("#80000011"));
        gc.fillRoundRect(5, 5, 58, 24, 5, 5);
        gc.setStroke(Color.web("#80000055")); gc.setLineWidth(1);
        gc.strokeRoundRect(5, 5, 58, 24, 5, 5);
        gc.setFill(Color.web("#800000"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 11));
        gc.fillText("Floor " + fl, 12, 21);
        gc.setFont(Font.font("System", 9));
        gc.setLineWidth(1);
    }

    // ── Legend ────────────────────────────────────────────────────────────────
    private void drawLegend(GraphicsContext gc) {
        double lx = CW-156, ly = CH-82;
        gc.setFill(Color.web("#ffffffee"));
        gc.fillRoundRect(lx-6, ly-18, 152, 88, 7, 7);
        gc.setStroke(Color.web("#cccccc")); gc.setLineWidth(0.8);
        gc.strokeRoundRect(lx-6, ly-18, 152, 88, 7, 7);

        gc.setFont(Font.font("System", FontWeight.BOLD, 9));
        gc.setFill(Color.web("#333333")); gc.fillText("Legend", lx, ly-5);
        gc.setFont(Font.font("System", 9));

        gc.setStroke(Color.web("#800000")); gc.setLineWidth(3);
        gc.strokeLine(lx, ly+10, lx+18, ly+10);
        gc.setFill(Color.web("#333333")); gc.fillText("Route", lx+22, ly+14);

        gc.setFill(Color.web("#22aa44")); gc.fillOval(lx, ly+24, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("Start", lx+15, ly+33);

        gc.setFill(Color.web("#cc2222")); gc.fillOval(lx+72, ly+24, 11, 11);
        gc.setFill(Color.web("#333333")); gc.fillText("End", lx+87, ly+33);

        gc.setFill(Color.web("#fffbe8")); gc.fillRect(lx, ly+44, 14, 14);
        gc.setStroke(Color.web("#c0a030")); gc.setLineWidth(1);
        gc.strokeRect(lx, ly+44, 14, 14);
        gc.setFill(Color.web("#333333")); gc.fillText("Belfield", lx+18, ly+54);

        gc.setFill(Color.web("#ececec")); gc.fillOval(lx+72, ly+44, 14, 14);
        gc.setFill(Color.web("#333333")); gc.fillText("Stairs", lx+90, ly+54);

        gc.setLineWidth(1);
    }

    // ── Node pixel position ───────────────────────────────────────────────────
    // Resolves any path node (room or corridor) to canvas pixel [x,y]
    private double[] nodePx(PathNode n) {
        if (n.id().startsWith("room_")) {
            double[] p = roomPxMap.get(n.id());
            return p != null ? p : new double[]{200,200};
        }
        double[] p = CORR_PX.get(n.id());
        return p != null ? p : new double[]{200,200};
    }

    // ── Hover test ────────────────────────────────────────────────────────────
    private boolean isHovered(double px, double py) {
        if (hoverX < 0) return false;
        double dx=hoverX-px, dy=hoverY-py;
        return dx*dx+dy*dy <= HIT_R*HIT_R;
    }

    // ── Directions ────────────────────────────────────────────────────────────
    private void showDirections(List<PathNode> path) {
        directionsBox.getChildren().clear();
        if (path==null||path.isEmpty()) return;
        for (String step : buildSteps(path)) {
            Label l = new Label(step); l.setWrapText(true);
            l.setStyle("-fx-font-size:12;-fx-text-fill:#333333;-fx-padding:4 6;"
                + "-fx-background-color:#f9f9f9;-fx-border-color:#eeeeee;-fx-border-width:0 0 1 0;");
            directionsBox.getChildren().add(l);
        }
        double td=0; int fc=0;
        for (int i=0;i<path.size()-1;i++) {
            PathNode a=path.get(i), b=path.get(i+1);
            td += eu(a.x(),a.y(),b.x(),b.y());
            if (a.floor()!=b.floor()) fc++;
        }
        int est = Math.max(1,(int)Math.ceil(td/0.15 + fc*0.5));
        Label tl = new Label("Est. ~"+est+" min");
        tl.setStyle("-fx-font-size:11;-fx-text-fill:#800000;-fx-font-weight:bold;-fx-padding:6 6 2 6;");
        directionsBox.getChildren().add(0, tl);
    }

    private List<String> buildSteps(List<PathNode> path) {
        List<String> s = new ArrayList<>();
        if (path.isEmpty()) return s;
        PathNode first=path.get(0), last=path.get(path.size()-1);
        s.add("Start at " + displayName(first) + " (Floor "+first.floor()+")");
        String prevB = buildingOf(first.id());
        for (int i=1;i<path.size();i++) {
            PathNode cur=path.get(i), prev=path.get(i-1);
            if (cur.floor()!=prev.floor()) {
                s.add("Take stairs " + (cur.floor()>prev.floor()?"up":"down")
                    + " to Floor "+cur.floor()); continue;
            }
            String curB = buildingOf(cur.id());
            if (curB!=null && !curB.equals(prevB)) { s.add("Walk into "+curB); prevB=curB; }
        }
        s.add("Arrive at " + displayName(last) + " (Floor "+last.floor()+")");
        return s;
    }

    private String displayName(PathNode n) {
        // Show "Judd Hall" instead of "Belfield" in directions
        String lbl = n.label();
        return lbl != null ? lbl : n.id();
    }

    private String buildingOf(String id) {
        if (id==null) return null;
        if (id.startsWith("be")||id.startsWith("corridor")||id.startsWith("room_")) {
            if (id.startsWith("room_")) {
                try {
                    int rid=Integer.parseInt(id.substring(5));
                    for (Room r : allRooms) if (r.id==rid) {
                        String b = r.building;
                        return (b!=null && (b.equals("Belfield")||b.equals("Judd"))) ? "Judd Hall" : b;
                    }
                } catch (NumberFormatException ignored) {}
            }
            return "Judd Hall";
        }
        if (id.startsWith("gp")) return "Gordon Parks";
        if (id.startsWith("kv")) return "Kovler";
        return null;
    }

    // ── Floor plan image loading ──────────────────────────────────────────────
    // Drop floor1.png / floor2.png / floor3.png into ~/.lablife/floorplan/
    // and the pathfinder will use them automatically on next launch.
    private void loadFloorPlanImages() {
        Path dir = Path.of(System.getProperty("user.home"), ".lablife", "floorplan");
        boolean anyLoaded = false;
        for (int i = 1; i <= 3; i++) {
            Path png = dir.resolve("floor" + i + ".png");
            Path jpg = dir.resolve("floor" + i + ".jpg");
            Path src = Files.exists(png) ? png : Files.exists(jpg) ? jpg : null;
            if (src != null) {
                try {
                    floorImages[i - 1] = new Image(src.toUri().toString(), CW, CH, true, true);
                    anyLoaded = true;
                } catch (Exception ignored) {}
            }
        }
        imageMode = anyLoaded;
    }

    // ── Schematic pending note ────────────────────────────────────────────────
    // Shown in the bottom-left corner while the real floor plan is not yet added.
    private void drawPendingNote(GraphicsContext gc, int fl) {
        String line1 = "Schematic view — Floor " + fl;
        String line2 = "Add floor" + fl + ".png to ~/.lablife/floorplan/";
        String line3 = "to switch to the real floor plan";

        double bx = 10, by = CH - 56, bw = 310, bh = 50;
        gc.setFill(Color.web("#ffffffcc"));
        gc.fillRoundRect(bx, by, bw, bh, 6, 6);
        gc.setStroke(Color.web("#cccccc")); gc.setLineWidth(0.8);
        gc.strokeRoundRect(bx, by, bw, bh, 6, 6);

        gc.setFill(Color.web("#800000"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 10));
        gc.fillText(line1, bx + 10, by + 16);

        gc.setFill(Color.web("#555555"));
        gc.setFont(Font.font("System", 9));
        gc.fillText(line2, bx + 10, by + 30);
        gc.fillText(line3, bx + 10, by + 42);
        gc.setLineWidth(1);
        gc.setFont(Font.font("System", 9));
    }

    private double lerp(double a, double b, double t) {
        return a + Math.max(0.0,Math.min(1.0,t))*(b-a);
    }
}
