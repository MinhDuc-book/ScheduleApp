# Sequence Diagram: Application Startup, Smart Data Load & Save/Exit

This diagram traces the complete application startup flow from `Launcher.main()` through smart `my_tasks.json` path resolution, backward-compatible lazy UUID migration, initial time-grid rendering, and clean shutdown persistence via `StopButton` or window close.

```mermaid
sequenceDiagram
    actor User
    participant Launcher
    participant App as HelloApplication
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Repo as JsonTaskRepository
    participant DM as DataManager
    participant FS as File System (my_tasks.json)
    participant Week as Week

    User->>Launcher: Launch application (JAR / Maven / EXE)
    Launcher->>App: Application.launch(HelloApplication.class)
    App->>App: Load styles.css & construct TopBar, Week, Sidebar, ToastContainer
    App->>App: Read Screen.getPrimary().getVisualBounds() & compute initial size
    App->>Service: loadInitialTasks()
    Service->>Manager: loadAll()
    Manager->>Repo: loadAll()
    Repo->>DM: loadTasks()
    DM->>DM: resolveDefaultPath()

    alt ./my_tasks.json exists & non-empty
        DM-->>DM: Use ./my_tasks.json
    else ./demo/my_tasks.json exists & non-empty
        DM-->>DM: Use ./demo/my_tasks.json
    else Parent of JAR/classes has non-empty my_tasks.json
        DM-->>DM: Use parent/my_tasks.json
    else No existing data file found
        DM-->>DM: Default to ./my_tasks.json
    end

    DM->>FS: Read UTF-8 JSON content
    alt File exists & valid JSON
        FS-->>DM: JSON array of TaskModel entries
        DM->>DM: gson.fromJson(reader, ArrayList<TaskModel>)
        loop For each loaded TaskModel
            DM->>DM: model.getId() (lazy UUID if legacy entry lacks id)
        end
        DM-->>Repo: List<TaskModel>
    else Missing, empty, or malformed JSON
        DM-->>Repo: Empty ArrayList<>
    end

    Repo-->>Manager: List<TaskModel>
    Manager-->>Service: Populated in-memory task list
    Service->>Service: refreshUI(null)
    loop For each day in Mon..Sun
        Service->>Manager: getTasksForDay(day)
        Service->>Manager: hasConflict(model)
        Service->>Service: buildCard(model)
    end
    Service->>Week: renderTasks(cardsByDay, null, false)
    Week->>Week: layoutAllTimelines() (07:00-20:00 grid + cards)
    Service->>App: onDataChanged -> refreshSidebar()
    App->>App: stage.show() & applyResponsiveLayout(sceneWidth)

    Note over User,FS: Clean Shutdown (StopButton or Window Close)

    alt User clicks Save & Exit (StopButton)
        User->>App: Click "Save & Exit"
        App->>Service: saveAll()
    else User closes OS window
        User->>App: Stage CloseRequest
        App->>Service: saveAll()
    end

    Service->>Manager: saveAll()
    Manager->>Repo: saveAll(tasks)
    Repo->>DM: saveTasks(tasks)
    DM->>DM: resolveDefaultPath()
    DM->>FS: Write UTF-8 JSON to my_tasks.json.tmp
    DM->>FS: Atomic move my_tasks.json.tmp -> my_tasks.json
    opt StopButton triggered
        App->>App: Platform.exit()
    end
```
