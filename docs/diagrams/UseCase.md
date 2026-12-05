# Use Case Diagram

This diagram models the system boundary, primary and secondary actors, all verified user-facing and system-level use cases, and `<<include>>` / `<<extend>>` relationships in **Schedule Assistant**.

## Actors

- **Primary Actor — User**: The person interacting with the JavaFX desktop interface (mouse, drag-and-drop, keyboard shortcuts).
- **Secondary Actor — Local File System (`my_tasks.json`)**: External storage read on startup and updated atomically on mutations and exit via `DataManager`.
- **Secondary Actor — System Clock & Display**: Provides current date/time (`LocalDate.now()`, `LocalTime.now()`) for week-range calculation, `Today` highlighting, and the current-time indicator line, as well as screen dimensions (`Screen.getPrimary()`) for responsive sizing.

## System Use Case Diagram

```mermaid
flowchart LR
    User(["User\n(Primary Actor)"])
    FS(["Local File System\n(my_tasks.json)\n(Secondary Actor)"])
    SysEnv(["System Clock & Display\n(Secondary Actor)"])

    subgraph Boundary["Schedule Assistant Desktop Application"]
        direction TB

        subgraph Lifecycle["Application Lifecycle & Persistence"]
            UC_Launch(["Launch Application & Load Tasks"])
            UC_ResolvePath(["Resolve Active JSON Path & Lazy UUID Migration"])
            UC_Persist(["Persist Tasks Atomically to JSON"])
            UC_Exit(["Save & Exit Application"])
        end

        subgraph Board["Weekly Hourly Time-Grid & Navigation"]
            UC_ViewGrid(["View Weekly 07:00-20:00 Time-Grid"])
            UC_InspectCard(["Inspect Task Details & Note Tooltip"])
            UC_Search(["Search Tasks by Keyword"])
            UC_FilterPlace(["Filter Tasks by Location (All / Campus / Home)"])
            UC_ToggleSidebar(["Toggle Overview Sidebar & View Agenda/Stats"])
            UC_Responsive(["Adapt Layout to Window & Monitor Resolution"])
        end

        subgraph TaskCRUD["Task Management & Scheduling"]
            UC_Create(["Create Task\n(+ New Task / Ctrl+N / Day + / Grid 2x Click)"])
            UC_Edit(["Edit Task\n(Card 2x Click / Edit Icon / Menu / Agenda)"])
            UC_Copy(["Copy Task\n(Copy Icon / Menu / Edit Modal)"])
            UC_Delete(["Delete Task\n(Trash Icon / Menu / Edit Modal)"])
            UC_DragMove(["Move Task via Drag-and-Drop\n(Day Column or Unscheduled Zone)"])
        end

        subgraph Validation["Validation, Conflict Handling & Feedback"]
            UC_Validate(["Validate Title & 24h HH:mm Time"])
            UC_CheckConflict(["Detect Scheduling Conflicts\n(Minute-Normalized, Self-Excluded)"])
            UC_ResolveConflict(["Resolve Conflict Warning\n(Keep Editing / Adjust Time / Save or Move Anyway)"])
            UC_Toast(["Show Toast Notification & Highlight Card"])
        end
    end

    %% Primary Actor -> Use Cases
    User --> UC_Launch
    User --> UC_Exit
    User --> UC_ViewGrid
    User --> UC_InspectCard
    User --> UC_Search
    User --> UC_FilterPlace
    User --> UC_ToggleSidebar
    User --> UC_Responsive
    User --> UC_Create
    User --> UC_Edit
    User --> UC_Copy
    User --> UC_Delete
    User --> UC_DragMove

    %% <<include>> relationships
    UC_Launch -.->|"<<include>>"| UC_ResolvePath
    UC_Launch -.->|"<<include>>"| UC_ViewGrid
    UC_Exit -.->|"<<include>>"| UC_Persist

    UC_Create -.->|"<<include>>"| UC_Validate
    UC_Create -.->|"<<include>>"| UC_CheckConflict
    UC_Create -.->|"<<include>>"| UC_Persist
    UC_Create -.->|"<<include>>"| UC_Toast

    UC_Edit -.->|"<<include>>"| UC_Validate
    UC_Edit -.->|"<<include>>"| UC_CheckConflict
    UC_Edit -.->|"<<include>>"| UC_Persist
    UC_Edit -.->|"<<include>>"| UC_Toast

    UC_Copy -.->|"<<include>>"| UC_CheckConflict
    UC_Copy -.->|"<<include>>"| UC_Persist
    UC_Copy -.->|"<<include>>"| UC_Toast

    UC_Delete -.->|"<<include>>"| UC_Persist
    UC_Delete -.->|"<<include>>"| UC_Toast

    UC_DragMove -.->|"<<include>>"| UC_CheckConflict
    UC_DragMove -.->|"<<include>>"| UC_Persist
    UC_DragMove -.->|"<<include>>"| UC_Toast

    %% <<extend>> relationships
    UC_ResolveConflict -.->|"<<extend>>\n[conflict found]"| UC_Create
    UC_ResolveConflict -.->|"<<extend>>\n[conflict found]"| UC_Edit
    UC_ResolveConflict -.->|"<<extend>>\n[occupied slot]"| UC_Copy
    UC_ResolveConflict -.->|"<<extend>>\n[target occupied]"| UC_DragMove
    UC_Copy -.->|"<<extend>>\n[from Edit footer]"| UC_Edit
    UC_Delete -.->|"<<extend>>\n[from Edit footer]"| UC_Edit

    %% Secondary Actor connections
    UC_ResolvePath --> FS
    UC_Persist --> FS
    UC_ViewGrid --> SysEnv
    UC_Responsive --> SysEnv
```

## Feature-to-Use-Case Mapping

| Use Case | Source Code Entry Points |
| :--- | :--- |
| **Launch Application & Load Tasks** | `Launcher.main()`, `HelloApplication.start()`, `TaskServiceImpl.loadInitialTasks()` |
| **Resolve Active JSON Path & Lazy UUID Migration** | `DataManager.resolveDefaultPath()`, `DataManager.loadTasks()`, `TaskModel.getId()` |
| **View Weekly 07:00-20:00 Time-Grid** | `Week.buildBoard()`, `Week.layoutAllTimelines()`, `Week.layoutDayColumn()` |
| **Inspect Task Details & Note Tooltip** | `Task.updateNoteVisuals()`, `Task.updateCardTooltip()` |
| **Search & Location Filter** | `HelloApplication.buildTopBar()`, `TaskServiceImpl.setFilter()`, `TaskServiceImpl.matchesFilter()` |
| **Toggle Overview Sidebar & Agenda** | `HelloApplication.buildSidebarPanel()`, `HelloApplication.refreshSidebar()`, `HelloApplication.setSidebarVisible()` |
| **Adapt Layout to Monitor Resolution** | `HelloApplication.applyResponsiveLayout()`, `Week.applyEqualDayColumnWidths()` |
| **Create / Edit / Copy / Delete Task** | `AddTaskButton`, `Week`, `Task`, `TaskEditor`, `DeleteTaskButton`, `TaskServiceImpl`, `TaskManager` |
| **Move Task via Drag-and-Drop** | `Task` (`Dragboard`), `Week` (day column drop target), `HelloApplication` (unscheduled drop target), `TaskServiceImpl.moveTaskToDay()` |
| **Conflict Detection & Resolution** | `ScheduleConflictDetector`, `TimeUtils.isSameTimeSlot()`, `TaskEditor.refreshConflictBanner()`, `TaskEditor.showConflictConfirmationDialog()`, `TaskServiceImpl.moveTaskToDay()` |
| **Toast & Card Highlight** | `HelloApplication.showToast()`, `Week.scrollToAndHighlightTask()`, `Task.flashHighlight()` |
| **Save & Exit Application** | `StopButton`, `HelloApplication` `stage.setOnCloseRequest()`, `TaskManager.saveAll()`, `DataManager.saveTasks()` |
