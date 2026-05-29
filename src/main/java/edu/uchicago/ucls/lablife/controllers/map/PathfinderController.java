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

    private static final double DOT_R = 6;
    private static final double BIG_R = 16;
    private static final double HIT_R = 18;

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

        setBuilding(true);
        setFloor(1);
    }

    // ── Room positions: mapX/mapY are already (0-1) fractions of the canvas ──
    private void computeRoomPositions() {
        for (Room r : allRooms) {
            if (r.mapX == null || r.mapY == null) continue;
            roomPxMap.put(roomId(r), new double[]{ r.mapX * CW, r.mapY * CH });
        }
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
    private void buildGraph() {
        // Corridor waypoints: normalized (0-1) coordinates, same reference frame as mapX/mapY
        int[]      fls = {0,0, 1,1, 2,2, 3,3, 4,4, 1,1, 1,1, 2,2, 3,3, 1,1};
        double[][] nxy = {
            {0.15,0.50},{0.12,0.30},   // floor 0: be0_hall, be0_stairs
            {0.15,0.24},{0.12,0.30},   // floor 1: be1_hall, be1_stairs
            {0.15,0.53},{0.12,0.30},   // floor 2: be2_hall, be2_stairs
            {0.15,0.74},{0.12,0.30},   // floor 3: be3_hall, be3_stairs
            {0.15,0.40},{0.12,0.30},   // floor 4: be4_hall, be4_stairs
            {0.25,0.30},{0.33,0.30},   // corridor_mid, corridor_east
            {0.43,0.36},{0.43,0.44},   // gp1_hall, gp1_stairs
            {0.43,0.51},{0.43,0.44},   // gp2_hall, gp2_stairs
            {0.43,0.44},{0.43,0.44},   // gp3_hall, gp3_stairs
            {0.72,0.50},{0.81,0.56}    // kv_entry, kv_hall
        };
        String[] ids = {
            "be0_hall","be0_stairs",
            "be1_hall","be1_stairs",
            "be2_hall","be2_stairs",
            "be3_hall","be3_stairs",
            "be4_hall","be4_stairs",
            "corridor_mid","corridor_east",
            "gp1_hall","gp1_stairs",
            "gp2_hall","gp2_stairs",
            "gp3_hall","gp3_stairs",
            "kv_entry","kv_hall"
        };
        String[] lbs = {
            "Judd Hall","Judd Stairwell",
            "Judd Hall","Judd Stairwell",
            "Judd Hall","Judd Stairwell",
            "Judd Hall","Judd Stairwell",
            "Judd Hall","Judd Stairwell",
            "Belfield Connector","Belfield Connector",
            "Gordon Parks Hall","Gordon Parks Stairwell",
            "Gordon Parks Hall","Gordon Parks Stairwell",
            "Gordon Parks Hall","Gordon Parks Stairwell",
            "Kovler Entry","Kovler Hall"
        };
        List<PathNode> list = new ArrayList<>();
        for (int i = 0; i < ids.length; i++)
            list.add(new PathNode(ids[i], nxy[i][0], nxy[i][1], fls[i], lbs[i]));
        corridors = list;

        for (PathNode n : corridors) graph.put(n.id(), new ArrayList<>());
        for (Room r : allRooms) if (r.mapX != null && r.mapY != null) graph.put(roomId(r), new ArrayList<>());

        // Judd Hall stairwell chain: floors 0–4
        addEdge("be0_hall","be0_stairs",    cd("be0_hall","be0_stairs"),     false);
        addEdge("be0_stairs","be1_stairs",  0.25,                            true);
        addEdge("be1_hall","be1_stairs",    cd("be1_hall","be1_stairs"),     false);
        addEdge("be1_stairs","be2_stairs",  0.25,                            true);
        addEdge("be2_stairs","be2_hall",    cd("be2_stairs","be2_hall"),     false);
        addEdge("be2_stairs","be3_stairs",  0.25,                            true);
        addEdge("be3_stairs","be3_hall",    cd("be3_stairs","be3_hall"),     false);
        addEdge("be3_stairs","be4_stairs",  0.25,                            true);
        addEdge("be4_stairs","be4_hall",    cd("be4_stairs","be4_hall"),     false);
        // Belfield connector (floor 1)
        addEdge("be1_stairs","corridor_mid", cd("be1_stairs","corridor_mid"),false);
        addEdge("corridor_mid","corridor_east",cd("corridor_mid","corridor_east"),false);
        addEdge("corridor_east","gp1_hall", cd("corridor_east","gp1_hall"),  false);
        // Gordon Parks stairwell chain: floors 1–3
        addEdge("gp1_hall","gp1_stairs",    cd("gp1_hall","gp1_stairs"),     false);
        addEdge("gp1_stairs","gp2_stairs",  0.25,                            true);
        addEdge("gp2_stairs","gp2_hall",    cd("gp2_stairs","gp2_hall"),     false);
        addEdge("gp2_stairs","gp3_stairs",  0.25,                            true);
        addEdge("gp3_stairs","gp3_hall",    cd("gp3_stairs","gp3_hall"),     false);
        // Kovler (connected at floor 1 via Gordon Parks)
        addEdge("gp1_hall","kv_entry",      cd("gp1_hall","kv_entry"),       false);
        addEdge("kv_entry","kv_hall",       cd("kv_entry","kv_hall"),        false);

        // Connect each room to its nearest corridor node on the same floor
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

    private String roomId(Room r) { return "room_" + r.id; }

    private double euPt(double x1, double y1, double x2, double y2) {
        double dx = x2-x1, dy = y2-y1; return Math.sqrt(dx*dx + dy*dy);
    }
    private double cd(String a, String b) {
        PathNode na = cn(a), nb = cn(b);
        return (na==null || nb==null) ? 0.25 : euPt(na.x(), na.y(), nb.x(), nb.y());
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
                .filter(r -> r.name != null && r.name.toLowerCase().contains(lo))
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

        // Path lines connecting all nodes (room + corridor) on this floor
        if (path != null && path.size() > 1) {
            gc.setLineWidth(4);
            gc.setStroke(Color.web("#800000bb"));
            double[] prev = null;
            for (PathNode n : path) {
                if (n.floor() != fl) { prev = null; continue; }
                double[] px = nodePx(n);
                if (prev != null) gc.strokeLine(prev[0], prev[1], px[0], px[1]);
                prev = px;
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
        String clr = CAT_CLR.getOrDefault(r.category != null ? r.category.toLowerCase() : "", DEF_CLR);
        if (hovered) {
            gc.setFill(Color.WHITE);
            gc.fillOval(px-BIG_R, py-BIG_R, BIG_R*2, BIG_R*2);
            gc.setStroke(Color.web(clr)); gc.setLineWidth(2.5);
            gc.strokeOval(px-BIG_R, py-BIG_R, BIG_R*2, BIG_R*2);
            gc.setFill(Color.web(clr));
            gc.fillOval(px-4, py-4, 8, 8);
            drawTooltip(gc, px, py, r, clr);
        } else {
            double rad = onPath ? DOT_R + 1.5 : DOT_R;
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
                gc.setFont(Font.font("System", FontWeight.BOLD, 7));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(isStart ? "S" : "E", px, py+2.5);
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
    private void drawTooltip(GraphicsContext gc, double px, double py, Room r, String accentClr) {
        double tw = 150, th = 48;
        double tx = Math.max(8, Math.min(px - tw/2, CW - tw - 8));
        double ty = py - BIG_R - th - 10;
        boolean above = ty > 8;
        if (!above) ty = py + BIG_R + 8;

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
        for (String step : buildSteps(path)) {
            Label l = new Label(step); l.setWrapText(true);
            l.setStyle("-fx-font-size:12;-fx-text-fill:#333333;-fx-padding:4 6;"
                + "-fx-background-color:#f9f9f9;-fx-border-color:#eeeeee;-fx-border-width:0 0 1 0;");
            directionsBox.getChildren().add(l);
        }
        double td = 0; int fc = 0;
        for (int i = 0; i < path.size()-1; i++) {
            PathNode a = path.get(i), b = path.get(i+1);
            td += euPt(a.x(), a.y(), b.x(), b.y());
            if (a.floor() != b.floor()) fc++;
        }
        int est = Math.max(1, (int)Math.ceil(td/0.15 + fc*0.5));
        Label tl = new Label("Est. ~" + est + " min");
        tl.setStyle("-fx-font-size:11;-fx-text-fill:#800000;-fx-font-weight:bold;-fx-padding:6 6 2 6;");
        directionsBox.getChildren().add(0, tl);
    }

    private List<String> buildSteps(List<PathNode> path) {
        List<String> s = new ArrayList<>();
        if (path.isEmpty()) return s;
        PathNode first = path.get(0), last = path.get(path.size()-1);
        s.add("Start at " + displayName(first) + " (Floor " + first.floor() + ")");
        String prevB = buildingOf(first.id());
        for (int i = 1; i < path.size(); i++) {
            PathNode cur = path.get(i), prev = path.get(i-1);
            if (cur.floor() != prev.floor()) {
                s.add("Take stairs " + (cur.floor() > prev.floor() ? "up" : "down")
                    + " to Floor " + cur.floor());
                continue;
            }
            String curB = buildingOf(cur.id());
            if (curB != null && !curB.equals(prevB)) { s.add("Walk into " + curB); prevB = curB; }
        }
        s.add("Arrive at " + displayName(last) + " (Floor " + last.floor() + ")");
        return s;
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
                    return (b != null && (b.equals("Belfield")||b.equals("Judd")||b.equals("Blaine")))
                        ? "Judd Hall" : b;
                }
            } catch (NumberFormatException ignored) {}
        }
        if (id.startsWith("be") || id.startsWith("corridor")) return "Judd Hall";
        if (id.startsWith("gp")) return "Gordon Parks";
        if (id.startsWith("kv")) return "Kovler";
        return null;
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
