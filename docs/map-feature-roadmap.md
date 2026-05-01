# Map Feature Roadmap — Steps to Reach the User Stories

## Context

Today the Map screen is just a "Coming Soon" placeholder ([map-view.fxml](../src/main/resources/edu/uchicago/ucls/lablife/fxml/map-view.fxml) + [MapController.java](../src/main/java/edu/uchicago/ucls/lablife/controllers/MapController.java)). The 15 user stories cover **search, filtering, photo viewing, room tapping, multi-floor navigation, routing (incl. accessible routes), favorites, reporting, and a guest mode** — plus one outlier ("sort assignments by class") that actually belongs to the Planner, not the Map.

This is a roadmap, not a single-PR plan. It sequences the work into 7 phases that each ship a usable slice and build on the previous one. CLAUDE.md says "Only work on one controller and its corresponding fxml at once when prompted," so each phase is scoped accordingly.

The plan reuses the conventions already established in the codebase (see "Reused patterns" below) rather than introducing new infrastructure.

## Reused patterns (don't reinvent)

- **JSON persistence** under `~/.lablife/`, Gson with `setPrettyPrinting()` — see [AssignmentCompletionController.java:41-42](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/AssignmentCompletionController.java#L41-L42) (`GSON`, `SAVE_FILE`). SQLite is in `pom.xml` but unused; stay JSON.
- **POJO records for Gson** — public-field classes like [HomeworkRecord.java](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/HomeworkRecord.java) and [ScheduleRecord.java](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/ScheduleRecord.java).
- **Scene-swap navigation** on a single Stage — `(Stage) rootPane.getScene().getWindow(); stage.setScene(new Scene(root, w, h))`. See [MapController.java:22-23](../src/main/java/edu/uchicago/ucls/lablife/controllers/MapController.java#L22-L23).
- **Back-callback** for nested screens — `setOnBack(Runnable)` in [RecurringScheduleController.java:86](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/RecurringScheduleController.java#L86).
- **Header style** — maroon `#800000` HBox with "LabLife / <section>" labels (every existing FXML uses this).
- **Card style** — see [TodayDashboardController.java:68-98](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/TodayDashboardController.java#L68-L98) for the white card with colored left border.

## Story → Phase mapping

| Phase | User stories addressed |
|------|------|
| 1 — Data foundation | (precursor to all) |
| 2 — Search & filter list view | search by room number, search by teacher, filter by room type, which floor a room is on |
| 3 — Floorplan + clickable rooms | tap a room on a map, view photos, important locations highlighted, nearby landmarks |
| 4 — Favorites & reporting | save favorite locations, report incorrect room/photo |
| 5 — Routing | shortest route, step-by-step directions, accessible routes |
| 6 — Guest mode | simple guest map view |
| 7 — Planner side-quest | sort assignments by class *(belongs to Planner, not Map)* |

## Phase 1 — Data foundation

**Goal:** make rooms a real object the rest of the work can build on.

- Add `src/main/java/edu/uchicago/ucls/lablife/model/Room.java` as a public-field POJO matching the [HomeworkRecord](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/HomeworkRecord.java) style. Fields: `id`, `number` ("213"), `name` ("Chem Lab 2"), `floor` (int), `type` (String enum: CLASSROOM/OFFICE/LAB/BATHROOM/COMMON), `teacher`, `description`, `photoPath`, `x`, `y` (floorplan coords as int/double), `important` (boolean — library/gym/counselor highlight), `accessibilityNotes`.
- Add a tiny `RoomRepository` helper (single class, not a controller) that wraps load/save against `~/.lablife/rooms.json`, mirroring [AssignmentCompletionController.SAVE_FILE](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/AssignmentCompletionController.java#L42).
- Ship a seed file at `src/main/resources/edu/uchicago/ucls/lablife/data/rooms.json` that the repo copies into `~/.lablife/` on first run if absent. (No new directory exists today — this introduces `data/` under resources.)
- No UI changes in this phase. Verification: write a one-off test (or `main`) that loads the seed and prints room count.

**Files touched:** `model/Room.java` (new), `controllers/RoomRepository.java` (new), `resources/.../data/rooms.json` (new). No FXML.

## Phase 2 — Replace "coming soon" with a searchable list

**Goal:** ship the search/filter stories before doing any actual cartography.

- Replace the body of [map-view.fxml](../src/main/resources/edu/uchicago/ucls/lablife/fxml/map-view.fxml) with: TextField search box, ComboBox for type filter, ComboBox for floor filter, ListView (or TableView) of `Room`. Detail pane on the right shows the selected room's name, number, floor, teacher, description, photo (if `photoPath` set).
- Fill in [MapController.java](../src/main/java/edu/uchicago/ucls/lablife/controllers/MapController.java): wire `RoomRepository` load, expose an `ObservableList<Room>` filtered live as the user types (search matches `number` OR `teacher` OR `name`). Filter chains type + floor.
- Photos: if `photoPath` is null, show a grey placeholder. Photos can live in `src/main/resources/edu/uchicago/ucls/lablife/images/rooms/` (introduces `images/` resource dir for the first time).
- Stories shipped: **search by room number, search by teacher, filter by room type, which floor a room is on**, partial **view photos** (still detail-pane only, not yet on a map).

**Files touched:** `MapController.java`, `map-view.fxml`. Per CLAUDE.md, this is one controller-FXML pair and stays within scope.

## Phase 3 — Floorplan canvas with clickable rooms

**Goal:** introduce the actual map.

- New screen `floor-map.fxml` + `FloorMapController.java` under `controllers/map/` (analogous to `controllers/planner/` subpackage). Open from the search list via a "View on Map" button on the detail pane. Use the existing `setOnBack(Runnable)` pattern for return navigation.
- Render: `StackPane` with floorplan PNG as background `ImageView`, plus a `Pane` overlay where each room becomes a `Circle` (or `Rectangle`) positioned at `(room.x, room.y)`. Click → popover with photo, number, name, teacher.
- Highlight `important == true` rooms with a different color/icon (Ikonli is already in `pom.xml`). This also handles **nearby landmarks** — landmarks are just `Room`s with type `COMMON` and `important=true`.
- Floor selector ComboBox at the top swaps the floorplan image and re-filters dots.
- Floorplan PNGs go in `resources/.../images/floorplans/floor1.png` etc. Placeholders are fine until real plans exist.
- Stories shipped: **tap a room on a map, view photos, important locations highlighted, nearby landmarks** (subsumed by `important` flag).

**Files touched:** `floor-map.fxml` (new), `FloorMapController.java` (new), and one button added to `map-view.fxml`/`MapController.java` to navigate to it.

## Phase 4 — Favorites & reporting

**Goal:** small, isolated additions that match standalone stories.

- **Favorites:** add a star toggle button to the room detail pane. Persist a `Set<String>` of room IDs to `~/.lablife/favorites.json`. Add a "★ Favorites" filter chip in the list view.
- **Report incorrect:** small "Report" button on the detail pane → modal with reason TextArea + Submit. Append to `~/.lablife/reports.json`. (No backend; this is a local log the user/maintainer can read out — keep scope honest.)
- Stories shipped: **save favorite locations, report incorrect room/photo**.

**Files touched:** `MapController.java` + `map-view.fxml` (favorites filter), plus a new `room-report.fxml` + `RoomReportController.java` for the modal. The modal counts as its own controller-FXML pair.

## Phase 5 — Routing (the hard one)

**Goal:** directions, shortest path, accessible variant. This phase is the largest and may itself split into sub-phases.

- Extend `Room` graph with `Edge` connections. New `Edge` POJO: `fromId`, `toId`, `distance`, `accessible` (false for stairs-only edges). Hallway junctions can be modeled as `Room`s with type `HALLWAY` (hidden from search).
- Add stair/elevator special edges spanning floors. Elevator edges have `accessible=true`; stair edges do not.
- Implement Dijkstra in a `Pathfinder` class. Two modes: `shortest` and `shortestAccessible` (filters out `accessible=false` edges).
- Routing UI: "Directions" button in the map view → modal with two room pickers (From / To) + accessibility toggle. Result renders as (a) a polyline highlighted on the floorplan, (b) a step list ("Go to 2nd floor via elevator near library", "Turn right at the gym", …) generated from edge metadata.
- "Current location" for the exchange-student story: in v1 use a "Set current room" button (no GPS indoors). Future expansion can add Bluetooth/QR check-in.
- Stories shipped: **step-by-step directions, shortest route, accessible routes**.

**Files touched:** `model/Edge.java`, `controllers/map/Pathfinder.java`, `controllers/map/RoutingController.java` + `routing.fxml` (new modal), updates to `FloorMapController.java` to render the path overlay.

## Phase 6 — Guest mode

**Goal:** stripped-down read-only map.

- Reuse `FloorMapController` with a `boolean guestMode` flag set via FXMLLoader controller factory or a static toggle. In guest mode: hide favorites star, hide report button, hide planner navigation, show only search + map + directions.
- Add a "Guest View" entry in `App.java` (e.g., a CLI flag `--guest`, or a button on the dashboard) so the alternate boot path is reachable.
- Story shipped: **simple guest map view**.

**Files touched:** `App.java`, plus minor flag plumbing in `FloorMapController`/`MapController`.

## Phase 7 — Planner side-quest (NOT map)

**Goal:** address the one user story that doesn't belong to Map.

- Add a "Sort by Class" option to [AssignmentCompletionController](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/AssignmentCompletionController.java) — its TableView already exists; add a `Comparator.comparing(HomeworkRecord::subject)` and a UI control (ComboBox or column-sort) to switch between "Due Date" and "Class". Note that [AssessmentCalendarController.java:84](../src/main/java/edu/uchicago/ucls/lablife/controllers/planner/AssessmentCalendarController.java#L84) already sorts by due date — same pattern, different comparator.
- Stories shipped: **sort assignments by class**.

**Files touched:** `AssignmentCompletionController.java` + `assignment-completion.fxml`.

## Verification (per phase)

- **Phase 1**: temporary `main` prints loaded room count > 0; `~/.lablife/rooms.json` exists after first run.
- **Phase 2**: launch the app, click Map, type a room number → list narrows; type a teacher name → list narrows; switch type filter → list narrows.
- **Phase 3**: dots appear on the floorplan at expected positions; clicking opens the right room; floor selector swaps the image; `important` rooms are visually distinct.
- **Phase 4**: starring a room persists across app restart; submitting a report appends a JSON entry.
- **Phase 5**: pick rooms on different floors → polyline drawn; toggle accessible → polyline reroutes via elevator; step list reads sensibly.
- **Phase 6**: launch in guest mode → no favorites/report controls visible.
- **Phase 7**: switch sort to "Class" → assignment list groups by subject.

Each phase ends with `mvn -q compile` clean, the app launching from `today-dashboard`, and a manual click-through of the new feature.

## Out of scope (for now)

- Real indoor positioning ("current location" in user story 2 is solved via manual room selection in v1).
- A backend for crowdsourced reports — phase 4 keeps it local.
- Real floorplan PNGs and a real room dataset — placeholders unblock all phases; production data is a content task, not a code task.
- SQLite migration — JSON keeps phase boundaries small; revisit only if the dataset grows past what JSON handles comfortably.
