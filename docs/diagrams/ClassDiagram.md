# Class Diagram

This document describes the verified object-oriented structure of **Schedule Assistant** across its four packages (`model`, `repository`, `service`, `util`, and `ui`). To keep every class readable on GitHub, the diagrams are organized into:

1. [Layered Architecture Overview](#1-layered-architecture-overview)
2. [Domain, Service, Repository & Utility Classes](#2-domain-service-repository--utility-classes)
3. [JavaFX UI Layer Classes](#3-javafx-ui-layer-classes)

---

## 1. Layered Architecture Overview

```mermaid
classDiagram
    direction TB

    namespace ui {
        class Launcher
        class HelloApplication
        class Week
        class Task
        class TaskEditor
        class Icons
        class AddTaskButton
        class DeleteTaskButton
        class StopButton
    }

    namespace service {
        class TaskService
        class TaskServiceImpl
        class TaskManager
        class ScheduleConflictDetector
    }

    namespace repository {
        class TaskRepository
        class JsonTaskRepository
    }

    namespace model {
        class TaskModel
    }

    namespace util {
        class DataManager
        class TimeUtils
    }

    Launcher ..> HelloApplication : launches
    HelloApplication *-- Week
    HelloApplication *-- TaskServiceImpl
    HelloApplication *-- JsonTaskRepository
    HelloApplication *-- AddTaskButton
    HelloApplication *-- StopButton
    TaskService <|.. TaskServiceImpl
    TaskServiceImpl *-- TaskManager
    TaskServiceImpl --> Week
    TaskServiceImpl ..> Task
    TaskServiceImpl ..> TaskEditor
    TaskServiceImpl ..> ScheduleConflictDetector
    TaskEditor --> TaskManager
    TaskEditor *-- DeleteTaskButton
    TaskManager --> TaskRepository
    TaskManager "1" o-- "0..*" TaskModel
    TaskManager ..> ScheduleConflictDetector
    TaskManager ..> TimeUtils
    TaskRepository <|.. JsonTaskRepository
    JsonTaskRepository ..> DataManager
    DataManager ..> TaskModel
    ScheduleConflictDetector ..> TaskModel
    ScheduleConflictDetector ..> TimeUtils
    Week "1" o-- "0..*" Task
    Week ..> TimeUtils
    Task ..> TaskModel
    Task ..> Icons
```

---

## 2. Domain, Service, Repository & Utility Classes

```mermaid
classDiagram
    direction TB

    class TaskModel {
        -String id
        -String titleTask
        -String timeOfTask
        -String placeofTask
        -String noteOfTask
        -String dayOfWeek
        -double layoutX
        -double layoutY
        +TaskModel()
        +TaskModel(title, time, place, note, dayOfWeek, x, y)
        +TaskModel(id, title, time, place, note, dayOfWeek, x, y)
        +getId() String
        +copyWithNewId() TaskModel
        +equals(Object) boolean
        +hashCode() int
    }

    class TaskRepository {
        <<interface>>
        +loadAll() List~TaskModel~
        +saveAll(List~TaskModel~ tasks) void
    }

    class JsonTaskRepository {
        -Path filePath
        +JsonTaskRepository()
        +JsonTaskRepository(Path filePath)
        +loadAll() List~TaskModel~
        +saveAll(List~TaskModel~ tasks) void
    }

    class DataManager {
        <<utility>>
        -String FILE_NAME$
        -Gson gson$
        +resolveDefaultPath()$ Path
        -hasNonEmptyTaskData(Path)$ boolean
        +saveTasks(List~TaskModel~)$ void
        +saveTasks(List~TaskModel~, Path)$ void
        +loadTasks()$ List~TaskModel~
        +loadTasks(Path)$ List~TaskModel~
    }

    class TimeUtils {
        <<utility>>
        +parseToMinutes(String)$ int
        +isValidTime(String)$ boolean
        +sortKey(String)$ int
        +normalizeDisplay(String)$ String
        +isSameTimeSlot(String, String)$ boolean
        +legacyLayoutY(String)$ double
    }

    class ScheduleConflictDetector {
        <<utility>>
        +findConflicts(TaskModel, Collection~TaskModel~)$ List~TaskModel~
        +findConflicts(String, String, String, Collection~TaskModel~)$ List~TaskModel~
        +hasConflict(TaskModel, Collection~TaskModel~)$ boolean
        +formatConflictSummary(String, String, String, List~TaskModel~)$ String
    }

    class TaskManager {
        +List~String~ DAYS_OF_WEEK$
        -TaskRepository repository
        -List~TaskModel~ tasks
        +TaskManager(TaskRepository)
        +loadAll() List~TaskModel~
        +getAll() List~TaskModel~
        +findById(String) Optional~TaskModel~
        +getTasksForDay(String) List~TaskModel~
        +getUnscheduledTasks() List~TaskModel~
        +findConflicts(String, String, String) List~TaskModel~
        +hasConflict(TaskModel) boolean
        +createTask(title, time, place, note, dayOfWeek, allowConflict) SaveResult
        +updateTask(taskId, title, time, place, note, dayOfWeek, allowConflict) SaveResult
        +moveTaskToDay(taskId, targetDay, allowConflict) SaveResult
        +prepareCopy(String sourceTaskId) Optional~TaskModel~
        +duplicateTask(String sourceTaskId, boolean allowConflict) SaveResult
        +deleteTask(String taskId) boolean
        +saveAll() void
        +normalizeDay(String)$ String
    }

    class SaveResult {
        <<record>>
        +boolean saved
        +TaskModel task
        +List~TaskModel~ conflicts
        +String errorMessage
        +success(TaskModel)$ SaveResult
        +conflict(TaskModel, List~TaskModel~)$ SaveResult
        +error(String)$ SaveResult
    }

    class TaskService {
        <<interface>>
        +createTask() Task
        +openCreateDialog(String defaultDay) void
        +openCreateDialog(String defaultDay, String defaultTime) void
        +openEditDialog(TaskModel model) void
        +copyTask(TaskModel source) void
        +moveTaskToDay(String taskId, String targetDay) void
        +loadTask(TaskModel model) void
        +deleteTask(Task task) void
        +deleteTaskById(String taskId) void
        +saveAll() void
        +getAll() List~Task~
        +getTaskManager() TaskManager
        +setFilter(String searchQuery, String placeFilter) void
        +refreshUI(String highlightTaskId) void
    }

    class TaskServiceImpl {
        -TaskManager taskManager
        -Week weekView
        -StackPane modalHost
        -String stylesheetUrl
        -Runnable onDataChanged
        -BiConsumer~String, Boolean~ onToast
        -List~Task~ renderedTasks
        -String searchQuery
        -String placeFilter
        -boolean editorOpen
        +loadInitialTasks() void
        -openEditDialogWithOverrideDay(TaskModel, String) void
        -buildCard(TaskModel) Task
        -matchesFilter(TaskModel) boolean
    }

    TaskRepository <|.. JsonTaskRepository
    JsonTaskRepository ..> DataManager
    DataManager ..> TaskModel

    TaskManager *-- SaveResult
    TaskManager --> "1" TaskRepository : repository
    TaskManager "1" o-- "0..*" TaskModel : tasks
    TaskManager ..> ScheduleConflictDetector
    TaskManager ..> TimeUtils
    ScheduleConflictDetector ..> TaskModel
    ScheduleConflictDetector ..> TimeUtils

    TaskService <|.. TaskServiceImpl
    TaskServiceImpl *-- "1" TaskManager : taskManager
    TaskServiceImpl ..> ScheduleConflictDetector
    TaskServiceImpl ..> TimeUtils
```

---

## 3. JavaFX UI Layer Classes

```mermaid
classDiagram
    direction TB

    class Application {
        <<JavaFX>>
    }
    class VBox {
        <<JavaFX>>
    }
    class Button {
        <<JavaFX>>
    }

    class Launcher {
        +main(String[] args)$ void
    }

    class HelloApplication {
        -TaskRepository taskRepository
        -StackPane appRoot
        -HBox workspaceContent
        -ScrollPane boardScroll
        -VBox sidebarPanel
        -Button sidebarToggleBtn
        -HBox toastContainer
        -TaskServiceImpl taskService
        -Week weekView
        -boolean sidebarVisible
        -Boolean userSidebarOverride
        +start(Stage stage) void
        -buildTopBar() HBox
        -buildWorkspace() StackPane
        -buildSidebarPanel() VBox
        -refreshSidebar() void
        -applyResponsiveLayout(double width) void
        -setSidebarVisible(boolean visible) void
        -showToast(String message, boolean isWarning) void
    }

    class Week {
        +String[] DAY_NAMES$
        +int START_HOUR$
        +int END_HOUR$
        -VBox boardShell
        -GridPane headerGrid
        -GridPane bodyGrid
        -ScrollPane verticalScroll
        -Pane timeAxisPane
        -Map~String, Pane~ dayTimelinePanes
        -Map~String, Label~ dayCountLabels
        -Map~String, List~Task~~ currentTasksByDay
        -double currentHourHeight
        +getWeekGrid() Region
        +getCurrentWeekRangeLabel() String
        +renderTasks(Map, String, boolean) void
        +timeToY(String timeStr) double
        -yToSnappedTime(double y) String
        -layoutAllTimelines() void
        -layoutDayColumn(String, double) void
        -applyEqualDayColumnWidths(double) void
        -scrollToAndHighlightTask(String) void
    }

    class Task {
        +DataFormat TASK_ID_FORMAT$
        #String taskId
        #String titleTask
        #String timeOfTask
        #String placeofTask
        #String noteOfTask
        #String dayOfWeek
        +Runnable onEdit
        +Runnable onCopy
        +Runnable onDelete
        +Runnable onSnap
        +boolean isEditing
        +Task()
        +Task(TaskModel model, boolean hasConflict)
        +updateFromModel(TaskModel, boolean) void
        +setConflictState(boolean) void
        +flashHighlight() void
        +toModel() TaskModel
    }

    class TaskEditor {
        -Mode mode
        -TaskModel initialModel
        -String excludeTaskId
        -TaskManager taskManager
        -StackPane modalHost
        -String stylesheetUrl
        -StackPane overlay
        -boolean closing
        -TextField titleField
        -TextField timeField
        -TextField placeField
        -TextArea noteArea
        -ToggleGroup dayToggleGroup
        -VBox conflictBanner
        -HBox errorBanner
        +show() void
        +closeModal() void
        -buildModalCard() VBox
        -refreshConflictBanner() void
        -attemptSave() void
        -showConflictConfirmationDialog(...) boolean
    }

    class Mode {
        <<enumeration>>
        CREATE
        EDIT
        COPY
    }

    class EditorSubmission {
        <<record>>
        +String title
        +String time
        +String place
        +String note
        +String dayOfWeek
        +boolean allowConflict
    }

    class AddTaskButton {
        +AddTaskButton(TaskService taskService)
    }

    class DeleteTaskButton {
        +DeleteTaskButton()
    }

    class StopButton {
        +StopButton(TaskService taskService)
    }

    class Icons {
        <<utility>>
        +calendar(double, String)$ Node
        +edit(double, String)$ Node
        +copy(double, String)$ Node
        +trash(double, String)$ Node
        +clock(double, String)$ Node
        +mapPin(double, String)$ Node
        +home(double, String)$ Node
        +alertTriangle(double, String)$ Node
        +search(double, String)$ Node
        +sidebar(double, String)$ Node
        +note(double, String)$ Node
    }

    class HelloController {
        <<legacy unused>>
        -Label welcomeText
        #onHelloButtonClick() void
    }

    Application <|-- HelloApplication
    VBox <|-- Task
    Button <|-- AddTaskButton
    Button <|-- DeleteTaskButton
    Button <|-- StopButton

    Launcher ..> HelloApplication : Application.launch()
    HelloApplication *-- "1" Week
    HelloApplication *-- "1" AddTaskButton
    HelloApplication *-- "1" StopButton
    HelloApplication ..> Icons
    HelloApplication ..> Task : unscheduled cards
    Week "1" o-- "0..*" Task : positioned cards
    Task ..> Icons
    TaskEditor *-- Mode
    TaskEditor *-- EditorSubmission
    TaskEditor *-- "0..1" DeleteTaskButton
    TaskEditor ..> Icons
```

> **Note on Legacy Files:** `HelloController` (`src/main/java/schedule/assist/demo/ui/HelloController.java`) and `hello-view.fxml` (`src/main/resources/schedule/assist/demo/hello-view.fxml`) remain in the repository from initial JavaFX project scaffolding and are not invoked at runtime.
