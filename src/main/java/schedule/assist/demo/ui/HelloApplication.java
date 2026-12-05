package schedule.assist.demo.ui;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.repository.JsonTaskRepository;
import schedule.assist.demo.repository.TaskRepository;
import schedule.assist.demo.service.TaskManager;
import schedule.assist.demo.service.TaskServiceImpl;
import schedule.assist.demo.util.TimeUtils;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public class HelloApplication extends Application {

    public static final int SCREEN_W = 1400;
    public static final int SCREEN_H = 650;

    private static final double COMPACT_MAX_WIDTH   = 1199.0;
    private static final double STANDARD_MAX_WIDTH  = 1759.0;
    private static final double DESKTOP_MAX_WIDTH   = 2299.0;
    private static final double ULTRAWIDE_MAX_CONTENT = 2200.0;

    private final TaskRepository taskRepository = new JsonTaskRepository();

    private StackPane appRoot;
    private HBox workspaceContent;
    private ScrollPane boardScroll;
    private VBox sidebarPanel;
    private Button sidebarToggleBtn;
    private HBox searchBox;
    private Label weekRangeBadge;
    private HBox toastContainer;
    private SequentialTransition activeToastAnim;

    // Sidebar dynamic elements
    private Label totalTasksValue;
    private Label todayTasksValue;
    private Label conflictsValue;
    private VBox todayAgendaList;
    private VBox unscheduledSection;
    private VBox unscheduledList;

    private TaskServiceImpl taskService;
    private Week weekView;
    private boolean sidebarVisible = false;
    private Boolean userSidebarOverride = null;

    @Override
    public void start(Stage stage) {
        URL cssResource = getClass().getResource("/schedule/assist/demo/styles.css");
        String stylesheetUrl = cssResource != null ? cssResource.toExternalForm() : null;

        appRoot = new StackPane();
        appRoot.getStyleClass().add("app-root");

        weekView = new Week();

        taskService = new TaskServiceImpl(
                taskRepository,
                weekView,
                appRoot,
                stylesheetUrl,
                this::refreshSidebar,
                this::showToast
        );

        weekView.setOnAddForDay(day -> taskService.openCreateDialog(day));
        weekView.setOnAddAtTime((day, time) -> taskService.openCreateDialog(day, time));
        weekView.setOnTaskDropped((taskId, targetDay) -> taskService.moveTaskToDay(taskId, targetDay));

        BorderPane appShell = new BorderPane();
        appShell.getStyleClass().add("app-shell");
        appShell.setTop(buildTopBar());
        appShell.setCenter(buildWorkspace());

        toastContainer = new HBox();
        toastContainer.setPickOnBounds(false);
        toastContainer.setAlignment(Pos.BOTTOM_RIGHT);
        toastContainer.setPadding(new Insets(0, 24, 24, 0));
        StackPane.setAlignment(toastContainer, Pos.BOTTOM_RIGHT);

        appRoot.getChildren().addAll(appShell, toastContainer);

        // Compute balanced screen-aware initial window dimensions
        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double initW = Math.min(1680, visualBounds.getWidth() * 0.94);
        double initH = Math.min(960, visualBounds.getHeight() * 0.90);

        Scene scene = new Scene(appRoot, initW, initH);
        if (stylesheetUrl != null) {
            scene.getStylesheets().add(stylesheetUrl);
        }

        // Global shortcut: Ctrl+N creates a new task
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.N && e.isControlDown()) {
                e.consume();
                String today = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                taskService.openCreateDialog(today);
            }
        });

        // Responsive breakpoint listener
        scene.widthProperty().addListener((obs, oldW, newW) -> applyResponsiveLayout(newW.doubleValue()));

        // Load all existing persisted tasks (preserving 100% of existing data)
        taskService.loadInitialTasks();

        stage.setTitle("Schedule Assistant");
        stage.setMinWidth(Math.min(900, visualBounds.getWidth() * 0.85));
        stage.setMinHeight(Math.min(580, visualBounds.getHeight() * 0.85));
        stage.setScene(scene);

        // On compact laptop screens (<= 1440px wide), maximize cleanly so the 7-day grid has full room
        if (visualBounds.getWidth() <= 1440) {
            stage.setMaximized(true);
        } else {
            stage.centerOnScreen();
        }

        stage.show();
        applyResponsiveLayout(scene.getWidth());

        stage.setOnCloseRequest(e -> taskService.saveAll());
    }

    private HBox buildTopBar() {
        // Brand mark
        StackPane brandIcon = new StackPane(Icons.calendar(0.8, "#FFFFFF"));
        brandIcon.getStyleClass().add("brand-icon-box");

        Label brandTitle = new Label("Schedule Assistant");
        brandTitle.getStyleClass().add("brand-title");

        weekRangeBadge = new Label(weekView.getCurrentWeekRangeLabel());
        weekRangeBadge.getStyleClass().add("week-range-badge");

        HBox brandGroup = new HBox(10, brandIcon, brandTitle, weekRangeBadge);
        brandGroup.setAlignment(Pos.CENTER_LEFT);

        // Search input
        TextField searchInput = new TextField();
        searchInput.getStyleClass().add("search-input");
        searchInput.setPromptText("Search tasks, places, notes...");
        HBox.setHgrow(searchInput, Priority.ALWAYS);

        Button clearSearchBtn = new Button("✕");
        clearSearchBtn.getStyleClass().add("btn-ghost");
        clearSearchBtn.setVisible(false);
        clearSearchBtn.setManaged(false);
        clearSearchBtn.setOnAction(e -> searchInput.clear());

        searchBox = new HBox(6, Icons.search(0.65, "#64748B"), searchInput, clearSearchBtn);
        searchBox.getStyleClass().add("search-box");
        searchBox.setPrefWidth(250);
        searchBox.setMinWidth(160);
        searchBox.setMaxWidth(320);

        searchInput.focusedProperty().addListener((obs, oldF, focused) -> {
            if (focused) {
                if (!searchBox.getStyleClass().contains("search-box-focused")) {
                    searchBox.getStyleClass().add("search-box-focused");
                }
            } else {
                searchBox.getStyleClass().remove("search-box-focused");
            }
        });

        // Location filter pills (All / Campus / Home)
        ToggleGroup filterGroup = new ToggleGroup();
        ToggleButton allFilter = createFilterChip("All", "ALL", filterGroup, true);
        ToggleButton schoolFilter = createFilterChip("Campus", "SCHOOL", filterGroup, false);
        ToggleButton homeFilter = createFilterChip("Home", "HOME", filterGroup, false);

        HBox filterBar = new HBox(allFilter, schoolFilter, homeFilter);
        filterBar.getStyleClass().add("filter-group");

        Runnable applyFilters = () -> {
            String query = searchInput.getText() == null ? "" : searchInput.getText();
            boolean hasText = !query.isBlank();
            clearSearchBtn.setVisible(hasText);
            clearSearchBtn.setManaged(hasText);

            String place = "ALL";
            if (filterGroup.getSelectedToggle() != null && filterGroup.getSelectedToggle().getUserData() != null) {
                place = filterGroup.getSelectedToggle().getUserData().toString();
            }
            taskService.setFilter(query, place);
        };

        searchInput.textProperty().addListener((obs, o, n) -> applyFilters.run());
        filterGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null && oldT != null) {
                oldT.setSelected(true);
                return;
            }
            applyFilters.run();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Sidebar toggle
        sidebarToggleBtn = new Button("Overview");
        sidebarToggleBtn.setGraphic(Icons.sidebar(0.68, "#CBD5E1"));
        sidebarToggleBtn.setGraphicTextGap(7);
        sidebarToggleBtn.getStyleClass().add("btn-secondary");
        sidebarToggleBtn.setTooltip(new Tooltip("Toggle Today's Agenda & Overview panel"));
        sidebarToggleBtn.setOnAction(e -> {
            userSidebarOverride = !sidebarVisible;
            setSidebarVisible(userSidebarOverride);
        });

        AddTaskButton addBtn = new AddTaskButton(taskService);
        StopButton exitBtn = new StopButton(taskService);

        HBox rightActions = new HBox(8, sidebarToggleBtn, addBtn, exitBtn);
        rightActions.setAlignment(Pos.CENTER_RIGHT);

        HBox topBarInner = new HBox(14, brandGroup, searchBox, filterBar, spacer, rightActions);
        topBarInner.getStyleClass().add("top-bar-inner");
        topBarInner.setMaxWidth(ULTRAWIDE_MAX_CONTENT);
        HBox.setHgrow(topBarInner, Priority.ALWAYS);

        HBox topBar = new HBox(topBarInner);
        topBar.getStyleClass().add("top-bar");
        return topBar;
    }

    private ToggleButton createFilterChip(String label, String value, ToggleGroup group, boolean selected) {
        ToggleButton chip = new ToggleButton(label);
        chip.setUserData(value);
        chip.setToggleGroup(group);
        chip.setSelected(selected);
        chip.getStyleClass().add("filter-chip");
        return chip;
    }

    private StackPane buildWorkspace() {
        boardScroll = new ScrollPane(weekView.getWeekGrid());
        boardScroll.getStyleClass().add("board-scroll");
        boardScroll.setFitToHeight(true);
        boardScroll.setFitToWidth(true);
        boardScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        boardScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        HBox.setHgrow(boardScroll, Priority.ALWAYS);

        sidebarPanel = buildSidebarPanel();

        workspaceContent = new HBox(16, boardScroll, sidebarPanel);
        workspaceContent.setMaxWidth(ULTRAWIDE_MAX_CONTENT);
        workspaceContent.setMaxHeight(Double.MAX_VALUE);

        StackPane workspaceOuter = new StackPane(workspaceContent);
        workspaceOuter.getStyleClass().add("workspace-outer");
        StackPane.setAlignment(workspaceContent, Pos.CENTER);
        return workspaceOuter;
    }

    private VBox buildSidebarPanel() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar-panel");
        sidebar.setMinWidth(260);
        sidebar.setPrefWidth(290);
        sidebar.setMaxWidth(320);
        sidebar.setMaxHeight(Double.MAX_VALUE);

        // ── Weekly Overview Stats ──────────────────────────────────────
        Label statsHeader = new Label("WEEKLY OVERVIEW");
        statsHeader.getStyleClass().add("sidebar-section-title");

        totalTasksValue = new Label("0");
        totalTasksValue.getStyleClass().add("stat-value");
        VBox totalCard = buildStatCard(totalTasksValue, "Total Tasks");

        todayTasksValue = new Label("0");
        todayTasksValue.getStyleClass().add("stat-value");
        VBox todayCard = buildStatCard(todayTasksValue, "Today");

        conflictsValue = new Label("0");
        conflictsValue.getStyleClass().addAll("stat-value", "stat-value-ok");
        VBox conflictsCard = buildStatCard(conflictsValue, "Conflicts");

        HBox statsRow = new HBox(8, totalCard, todayCard, conflictsCard);
        HBox.setHgrow(totalCard, Priority.ALWAYS);
        HBox.setHgrow(todayCard, Priority.ALWAYS);
        HBox.setHgrow(conflictsCard, Priority.ALWAYS);

        // ── Today's Agenda ─────────────────────────────────────────────
        String todayName = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        Label agendaHeader = new Label("TODAY'S AGENDA (" + todayName.toUpperCase(Locale.ROOT) + ")");
        agendaHeader.getStyleClass().add("sidebar-section-title");

        todayAgendaList = new VBox(8);
        ScrollPane agendaScroll = new ScrollPane(todayAgendaList);
        agendaScroll.getStyleClass().add("day-scroll");
        agendaScroll.setFitToWidth(true);
        agendaScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        agendaScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(agendaScroll, Priority.ALWAYS);

        // ── Unscheduled Tasks Section (Drop Zone + List) ───────────────
        Label unscheduledHeader = new Label("UNSCHEDULED TASKS");
        unscheduledHeader.getStyleClass().add("sidebar-section-title");

        unscheduledList = new VBox(8);
        unscheduledSection = new VBox(8, unscheduledHeader, unscheduledList);
        unscheduledSection.setVisible(false);
        unscheduledSection.setManaged(false);

        // Allow dropping a task onto the unscheduled section to unschedule it
        unscheduledSection.setOnDragOver(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasContent(Task.TASK_ID_FORMAT) || db.hasString()) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        unscheduledSection.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            String id = db.hasContent(Task.TASK_ID_FORMAT)
                    ? String.valueOf(db.getContent(Task.TASK_ID_FORMAT))
                    : db.getString();
            if (id != null && !id.isBlank()) {
                taskService.moveTaskToDay(id, "");
                e.setDropCompleted(true);
            }
            e.consume();
        });

        // ── Quick Shortcuts Footer ─────────────────────────────────────
        Label tipsHeader = new Label("QUICK ACTIONS");
        tipsHeader.getStyleClass().add("sidebar-section-title");

        VBox shortcuts = new VBox(6,
                shortcutRow("Ctrl+N", "Create a new task"),
                shortcutRow("2× Click", "Edit task details"),
                shortcutRow("Drag", "Move task to another day"),
                shortcutRow("Right-Click", "Edit, Copy, or Delete")
        );

        sidebar.getChildren().addAll(
                statsHeader,
                statsRow,
                agendaHeader,
                agendaScroll,
                unscheduledSection,
                tipsHeader,
                shortcuts
        );
        return sidebar;
    }

    private VBox buildStatCard(Label valueLabel, String caption) {
        Label lbl = new Label(caption);
        lbl.getStyleClass().add("stat-label");
        VBox card = new VBox(2, valueLabel, lbl);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox shortcutRow(String keyText, String description) {
        Label kbd = new Label(keyText);
        kbd.getStyleClass().add("kbd-badge");
        Label desc = new Label(description);
        desc.getStyleClass().add("stat-label");
        HBox row = new HBox(8, kbd, desc);
        row.getStyleClass().add("shortcut-row");
        return row;
    }

    private void refreshSidebar() {
        if (taskService == null || totalTasksValue == null) return;
        TaskManager mgr = taskService.getTaskManager();
        List<TaskModel> all = mgr.getAll();
        String todayName = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        List<TaskModel> todayTasks = mgr.getTasksForDay(todayName);

        int conflictTaskCount = 0;
        for (TaskModel t : all) {
            if (mgr.hasConflict(t)) {
                conflictTaskCount++;
            }
        }

        totalTasksValue.setText(String.valueOf(all.size()));
        todayTasksValue.setText(String.valueOf(todayTasks.size()));
        conflictsValue.setText(String.valueOf(conflictTaskCount));
        conflictsValue.getStyleClass().removeAll("stat-value-warning", "stat-value-ok");
        conflictsValue.getStyleClass().add(conflictTaskCount > 0 ? "stat-value-warning" : "stat-value-ok");

        // Today's Agenda list
        todayAgendaList.getChildren().clear();
        if (todayTasks.isEmpty()) {
            Label empty = new Label("No tasks scheduled for today.");
            empty.getStyleClass().add("day-empty-title");
            todayAgendaList.getChildren().add(empty);
        } else {
            for (TaskModel model : todayTasks) {
                todayAgendaList.getChildren().add(createAgendaRow(model));
            }
        }

        // Unscheduled tasks (never lose any unscheduled task!)
        List<TaskModel> unscheduled = mgr.getUnscheduledTasks();
        unscheduledList.getChildren().clear();
        boolean hasUnscheduled = !unscheduled.isEmpty();
        unscheduledSection.setVisible(hasUnscheduled);
        unscheduledSection.setManaged(hasUnscheduled);
        if (hasUnscheduled) {
            for (TaskModel model : unscheduled) {
                Task card = new Task(model, false);
                card.onEdit = () -> taskService.openEditDialog(model);
                card.onCopy = () -> taskService.copyTask(model);
                card.onDelete = () -> taskService.deleteTaskById(model.getId());
                unscheduledList.getChildren().add(card);
            }
            // Auto-reveal sidebar if there are unscheduled tasks and user hasn't explicitly hidden it
            if (userSidebarOverride == null && !sidebarVisible) {
                setSidebarVisible(true);
            }
        }
    }

    private HBox createAgendaRow(TaskModel model) {
        boolean isHome = model.getPlaceofTask().toLowerCase(Locale.ROOT).contains("home");

        Label timeLbl = new Label(TimeUtils.normalizeDisplay(model.getTimeOfTask()));
        timeLbl.getStyleClass().addAll("task-time-pill", isHome ? "task-time-home" : "task-time-school");
        timeLbl.setMinWidth(Region.USE_PREF_SIZE);

        Label titleLbl = new Label(model.getTitleTask());
        titleLbl.getStyleClass().add("task-title");
        titleLbl.setStyle("-fx-font-size: 12.5px;");
        titleLbl.setWrapText(true);

        Label placeLbl = new Label(model.getPlaceofTask());
        placeLbl.getStyleClass().add("task-note-preview");

        VBox textCol = new VBox(2, titleLbl, placeLbl);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        HBox row = new HBox(10, timeLbl, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("agenda-item");
        row.setOnMouseClicked(e -> taskService.openEditDialog(model));
        return row;
    }

    private void applyResponsiveLayout(double width) {
        if (appRoot == null || width <= 0) return;

        appRoot.getStyleClass().removeAll("bp-compact", "bp-standard", "bp-desktop", "bp-ultrawide");

        boolean autoShowSidebar;
        if (width <= COMPACT_MAX_WIDTH) {
            appRoot.getStyleClass().add("bp-compact");
            searchBox.setPrefWidth(175);
            weekRangeBadge.setVisible(false);
            weekRangeBadge.setManaged(false);
            autoShowSidebar = false;
        } else if (width <= STANDARD_MAX_WIDTH) {
            appRoot.getStyleClass().add("bp-standard");
            searchBox.setPrefWidth(240);
            weekRangeBadge.setVisible(true);
            weekRangeBadge.setManaged(true);
            autoShowSidebar = false;
        } else if (width <= DESKTOP_MAX_WIDTH) {
            appRoot.getStyleClass().add("bp-desktop");
            searchBox.setPrefWidth(280);
            weekRangeBadge.setVisible(true);
            weekRangeBadge.setManaged(true);
            autoShowSidebar = true;
        } else {
            appRoot.getStyleClass().add("bp-ultrawide");
            searchBox.setPrefWidth(310);
            weekRangeBadge.setVisible(true);
            weekRangeBadge.setManaged(true);
            autoShowSidebar = true;
        }

        // Prevent column squishing on narrow windows by enabling horizontal scroll below 1160px
        double availableBoardW = width - (sidebarVisible ? 330 : 40);
        boolean fitWidth = availableBoardW >= 1160;
        boardScroll.setFitToWidth(fitWidth);

        if (userSidebarOverride == null) {
            boolean hasUnscheduled = taskService != null
                    && !taskService.getTaskManager().getUnscheduledTasks().isEmpty();
            setSidebarVisible(autoShowSidebar || hasUnscheduled);
        }

        // Adapt sidebar width subtly on ultrawide monitors for balanced proportions
        if (width >= DESKTOP_MAX_WIDTH + 1) {
            sidebarPanel.setPrefWidth(320);
        } else {
            sidebarPanel.setPrefWidth(285);
        }
    }

    private void setSidebarVisible(boolean visible) {
        this.sidebarVisible = visible;
        sidebarPanel.setVisible(visible);
        sidebarPanel.setManaged(visible);
        sidebarToggleBtn.getStyleClass().remove("btn-secondary-active");
        if (visible) {
            sidebarToggleBtn.getStyleClass().add("btn-secondary-active");
        }
        // Recalculate horizontal scroll fit when sidebar toggles
        if (appRoot.getScene() != null) {
            double availableBoardW = appRoot.getScene().getWidth() - (visible ? 330 : 40);
            boardScroll.setFitToWidth(availableBoardW >= 1160);
        }
    }

    private void showToast(String message, boolean isWarning) {
        if (toastContainer == null || message == null || message.isBlank()) return;
        if (activeToastAnim != null) {
            activeToastAnim.stop();
        }

        Label msgLabel = new Label(message);
        msgLabel.getStyleClass().add("toast-text");

        HBox banner = new HBox(8, msgLabel);
        banner.getStyleClass().add("toast-banner");
        if (isWarning) {
            banner.getStyleClass().add("toast-warning");
        }
        banner.setOpacity(0);

        toastContainer.getChildren().setAll(banner);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(160), banner);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        PauseTransition hold = new PauseTransition(Duration.millis(2600));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(220), banner);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> toastContainer.getChildren().clear());

        activeToastAnim = new SequentialTransition(fadeIn, hold, fadeOut);
        activeToastAnim.play();
    }
}