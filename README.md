# Schedule Assistant

A desktop weekly scheduling application built with **Java 25** and **JavaFX 21** for organizing recurring weekly classes, study blocks, and personal tasks on an interactive `07:00 – 20:00` time-grid calendar.

---

## Overview

**Schedule Assistant** helps students and individuals manage a 7-day weekly timetable (`Mon` – `Sun`) with instant visual clarity. Tasks are positioned proportionally along an hourly grid rather than stacked arbitrarily, color-coded by location (`Campus` vs. `Home`), protected by real-time scheduling conflict detection, and persisted automatically in local UTF-8 JSON storage.

### Intended Users
- University students managing lectures, lab sessions, and home study schedules.
- Individuals looking for a lightweight, offline, fast desktop weekly planner without external accounts or cloud dependencies.

---

## Technology Stack

All technologies listed below are verified directly against [pom.xml](pom.xml) and [module-info.java](src/main/java/module-info.java):

| Category | Technology / Library | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Java (OpenJDK / Temurin) | 25 | Core application runtime and compiler target |
| **UI Framework** | JavaFX (`javafx-controls`, `javafx-fxml`, `javafx-graphics`, `javafx-base`) | 21.0.6 | Desktop UI layout, controls, CSS styling, animations, drag-and-drop |
| **UI Styling** | JavaFX CSS (`styles.css`) + SVGPath (`Icons.java`) | — | Dark slate design system, responsive breakpoints, resolution-independent icons |
| **Serialization** | Google Gson (`com.google.code.gson:gson`) | 2.10.1 | Pretty-printed UTF-8 JSON persistence (`my_tasks.json`) |
| **Build & Packaging** | Apache Maven (`mvnw` / `mvnw.cmd`), `maven-compiler-plugin`, `maven-shade-plugin`, `javafx-maven-plugin` | Wrapper 3.8.5 / Shade 3.4.1 | Compilation, runnable shaded JAR (`demo-1.0-SNAPSHOT.jar`), and `jpackage` image support |
| **Declared Libraries** | ControlsFX (`11.2.1`), FormsFX (`11.6.0`), Ikonli JavaFX (`12.3.1`), JUnit Jupiter (`5.12.1`, test scope) | See `pom.xml` | Declared in Maven/module descriptor (core UI currently uses native JavaFX controls and custom SVG icons) |

---

## Key Features

### Weekly Hourly Schedule Board
- **07:00 – 20:00 Time-Grid**: Tasks are placed accurately at their scheduled clock time (e.g., `09:50`, `13:30`, `16:20`, `20:00`) alongside a synchronized `TIME` axis with solid hourly lines and dashed 30-minute lines.
- **Current Day & Time Indicator**: Highlights today's column with a `Today` pill and draws a live current-time blue indicator line when within `07:00 – 21:00`.
- **Automatic Overlap Lane Layout**: When two or more tasks occupy the same or closely spaced time slots, cards automatically divide into side-by-side lanes so no task is hidden.
- **Location Color Coding**: Automatically distinguishes `Home` tasks (violet accent + home icon) from `Campus` / other locations (cyan accent + map-pin icon).

### Full Task Lifecycle Management
- **Create Tasks** via `+ New Task`, `Ctrl+N`, per-day `+` header buttons, or double-clicking any empty time slot on the grid (auto-snapped to the nearest 30 minutes).
- **Edit Tasks** via double-click, card Edit button, right-click context menu, or clicking any entry in the sidebar's `Today's Agenda`.
- **Copy Tasks** via card Copy button, right-click context menu, or the Edit modal footer — creates an independent record with a new UUID while preserving all fields and enforcing conflict checks.
- **Delete Tasks** via card Trash button, right-click context menu, or the Edit modal footer.
- **Drag-and-Drop Rescheduling**: Drag cards across day columns (`Mon` – `Sun`) or onto the sidebar's `Unscheduled Tasks` section.

### Conflict Detection & Data Safety
- **Minute-Normalized Conflict Detection**: Treats equivalent formats (such as `9:50` and `09:50`) as the same slot and reports single or multiple conflicting tasks simultaneously.
- **Self-Conflict Prevention**: Explicitly excludes the currently edited task by its unique UUID so editing a task without changing its time never triggers a false warning.
- **Non-Destructive Conflict Warnings**: Displays a live inline amber banner inside the editor and a confirmation dialog on save (`Keep Editing` vs. `Save Anyway`) or drag-move (`Adjust Time`, `Move Anyway`, `Cancel`) without resetting user input.
- **Atomic UTF-8 JSON Persistence**: Saves immediately on every change and on exit using temporary-file replacement (`my_tasks.json.tmp` → `my_tasks.json`), with smart path resolution across working directories and lazy UUID migration for legacy JSON files.

### Navigation, Filtering & Multi-Monitor Responsiveness
- **Live Search & Location Filters**: Instant search across title, location, notes, time, and day, paired with `All` / `Campus` / `Home` filter chips (non-destructive view filtering).
- **Collapsible Overview Sidebar**: Displays weekly statistics (`Total Tasks`, `Today`, `Conflicts`), clickable `Today's Agenda`, `Unscheduled Tasks` drop zone, and keyboard shortcut hints.
- **4-Tier Responsive Breakpoints**: Adapts smoothly from compact windows (`<= 1199px`) and `1366×768` laptops to `1920×1080`, `2560×1440`, and `3440×1440` ultrawide displays (centered `2200px` max content width).
- **Toast Notifications**: Non-blocking bottom-right confirmation banners after create, edit, copy, move, and delete actions.

---

## Project Structure

```text
demo/
├── pom.xml                                       # Maven configuration, dependencies, shade & JavaFX plugins
├── mvnw / mvnw.cmd                               # Maven Wrapper scripts
├── my_tasks.json                                 # Local UTF-8 JSON task storage
├── README.md                                     # Main project overview and entry guide (this file)
├── HowToUse.md                                   # End-user manual
├── Chart.md                                      # Central index of all architectural Mermaid diagrams
├── docs/
│   └── diagrams/
│       ├── UseCase.md                            # System use case diagram
│       ├── ClassDiagram.md                       # Object-oriented class diagrams
│       ├── sequence/                             # Feature execution sequence diagrams
│       └── state/                                # Entity & UI state machine diagrams
└── src/main/
    ├── java/
    │   ├── module-info.java                      # Java Platform Module System (JPMS) descriptor
    │   └── schedule/assist/demo/
    │       ├── model/
    │       │   └── TaskModel.java                # Serializable task entity (UUID + schedule & metadata)
    │       ├── repository/
    │       │   ├── TaskRepository.java           # Storage abstraction interface
    │       │   └── JsonTaskRepository.java       # JSON repository delegating to DataManager
    │       ├── service/
    │       │   ├── ScheduleConflictDetector.java # Stateless conflict detection & message formatting
    │       │   ├── TaskManager.java              # Headless domain service (CRUD, copy, sort, persistence)
    │       │   ├── TaskService.java              # UI-facing service contract
    │       │   └── TaskServiceImpl.java          # Coordinates TaskManager, UI dialogs, filtering, and toasts
    │       ├── ui/
    │       │   ├── Launcher.java                 # Shaded JAR entry point (invokes Application.launch)
    │       │   ├── HelloApplication.java         # Main JavaFX Application, toolbar, sidebar, breakpoints
    │       │   ├── Week.java                     # 7-day hourly time-grid (07:00 – 20:00) & drag targets
    │       │   ├── Task.java                     # Task card component, context menu, drag source
    │       │   ├── TaskEditor.java               # Create / Edit / Copy modal with live conflict banner
    │       │   ├── Icons.java                    # Vector SVGPath icon factory
    │       │   ├── AddTaskButton.java            # Primary "+ New Task" toolbar button
    │       │   ├── DeleteTaskButton.java         # Modal "Delete" button
    │       │   ├── StopButton.java               # "Save & Exit" toolbar button
    │       │   └── HelloController.java          # Unused legacy FXML template controller
    │       └── util/
    │           ├── DataManager.java              # Smart path resolution & atomic UTF-8 JSON I/O
    │           └── TimeUtils.java                # HH:mm parsing, validation, normalization & comparison
    └── resources/schedule/assist/demo/
        ├── styles.css                            # Complete JavaFX CSS design system
        └── hello-view.fxml                       # Unused legacy FXML template
```

---

## Installation and Execution

### Prerequisites
- **JDK 25** (matching `<source>25</source>` and `<target>25</target>` in `pom.xml`), with `JAVA_HOME` pointing to your JDK 25 installation.
- **Internet connection** on first build to download Maven dependencies (handled automatically by the bundled Maven Wrapper `mvnw.cmd` / `mvnw`).
- **Windows, macOS, or Linux** desktop environment capable of running JavaFX 21.

### Build the Project

Run from inside the `demo` directory:

**Windows (PowerShell):**
```powershell
cd D:\AAMduwccc\project\Java\ScheduleAssistant\demo
.\mvnw.cmd clean package
```

**macOS / Linux:**
```bash
cd /path/to/ScheduleAssistant/demo
./mvnw clean package
```

This compiles all classes and produces the executable shaded JAR at `target/demo-1.0-SNAPSHOT.jar`.

### Run the Application

Choose one of the following verified methods from the `demo` directory:

1. **Run via JavaFX Maven Plugin:**
   ```powershell
   .\mvnw.cmd javafx:run
   ```
2. **Run the Packaged Shaded JAR:**
   ```powershell
   java -jar target\demo-1.0-SNAPSHOT.jar
   ```
3. **Run the Pre-Built Windows App Image (if generated via `jpackage`):**
   Launch `release_folder\ScheduleAssistant\ScheduleAssistant.exe`.

> **Data Storage Note:** On startup, `DataManager.resolveDefaultPath()` automatically locates an existing non-empty `my_tasks.json` in the current working directory, in `./demo/my_tasks.json`, or in the parent directory of the compiled JAR/classes.

---

## Documentation Navigation

- **[HowToUse.md](HowToUse.md)** — Complete step-by-step user manual covering every UI control, task workflow, conflict handling, search/filtering, keyboard shortcuts, and troubleshooting.
- **[Chart.md](Chart.md)** — Central architecture diagram hub linking to:
  - [Use Case Diagram](docs/diagrams/UseCase.md)
  - [Class Diagram](docs/diagrams/ClassDiagram.md)
  - [Sequence Diagrams](Chart.md#3-sequence-diagrams) (7 end-to-end feature execution flows)
  - [State Machine Diagrams](Chart.md#4-state-machine-diagrams) (4 lifecycle & UI state machines)

---

## Contribution and Maintenance

1. **Respect Layer Boundaries**:
   - Keep pure scheduling rules and persistence logic inside `model`, `repository`, `util`, and headless `TaskManager` / `ScheduleConflictDetector`.
   - Keep JavaFX layout and presentation inside `ui` and [styles.css](src/main/resources/schedule/assist/demo/styles.css).
2. **Preserve Backward-Compatible Storage**:
   - Do not rename existing Gson field names in `TaskModel` (`titleTask`, `timeOfTask`, `placeofTask`, `noteOfTask`, `dayOfWeek`, `layoutX`, `layoutY`, `id`) without implementing a safe migration.
3. **Keep Documentation Synchronized**:
   - When adding or modifying features, update `HowToUse.md`, the relevant Mermaid diagrams under `docs/diagrams/`, and the index in `Chart.md`.
