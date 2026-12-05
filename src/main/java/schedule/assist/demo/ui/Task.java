package schedule.assist.demo.ui;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.util.TimeUtils;

public class Task extends VBox {

    public static final DataFormat TASK_ID_FORMAT = new DataFormat("application/x-schedule-task-id");

    protected String taskId;
    protected String titleTask   = "Event";
    protected String timeOfTask  = "10:00";
    protected String placeofTask = "GĐ3";
    protected String noteOfTask  = "Note";
    protected String dayOfWeek   = "";

    public Label titleLabel;
    public Label timeLabel;
    public Label placeLabel;
    private Label notePreviewLabel;
    private HBox noteRow;
    private Label conflictBadge;
    private HBox actionBar;
    private HBox timeBadge;
    private HBox placeRow;
    private Tooltip cardTooltip;

    public Runnable onEdit   = () -> {};
    public Runnable onCopy   = () -> {};
    public Runnable onDelete = () -> {};
    public Runnable onSnap   = () -> {};
    public boolean isEditing = false;

    public Task() {
        this(new TaskModel(), false);
    }

    public Task(TaskModel model, boolean hasConflict) {
        buildUI();
        updateFromModel(model, hasConflict);
    }

    public String getTaskId()      { return taskId; }
    public String getTitleTask()   { return titleTask; }
    public String getTimeOfTask()  { return timeOfTask; }
    public String getNoteOfTask()  { return noteOfTask; }
    public String getPlaceofTask() { return placeofTask; }
    public String getDayOfWeek()   { return dayOfWeek; }

    public void setTitleTask(String t) {
        this.titleTask = t != null ? t : "";
        titleLabel.setText(this.titleTask);
    }

    public void setTimeOfTask(String t) {
        this.timeOfTask = t != null ? t : "";
        timeLabel.setText(TimeUtils.normalizeDisplay(this.timeOfTask));
    }

    public void setPlaceofTask(String p) {
        this.placeofTask = p != null ? p : "";
        updatePlaceVisuals();
    }

    public void setNoteOfTask(String n) {
        this.noteOfTask = n != null ? n : "";
        updateNoteVisuals();
    }

    public void setDayOfWeek(String d) {
        this.dayOfWeek = d != null ? d : "";
    }

    public void updateFromModel(TaskModel model, boolean hasConflict) {
        this.taskId = model.getId();
        setTitleTask(model.getTitleTask());
        setTimeOfTask(model.getTimeOfTask());
        setPlaceofTask(model.getPlaceofTask());
        setNoteOfTask(model.getNoteOfTask());
        setDayOfWeek(model.getDayOfWeek());
        setConflictState(hasConflict);
        updateCardTooltip(hasConflict);
    }

    public void setConflictState(boolean hasConflict) {
        this.getStyleClass().remove("task-card-conflict");
        if (hasConflict) {
            this.getStyleClass().add("task-card-conflict");
        }
        conflictBadge.setVisible(hasConflict);
        conflictBadge.setManaged(hasConflict);
    }

    public void flashHighlight() {
        if (!this.getStyleClass().contains("task-card-highlight")) {
            this.getStyleClass().add("task-card-highlight");
        }
        PauseTransition pause = new PauseTransition(Duration.millis(1800));
        pause.setOnFinished(e -> this.getStyleClass().remove("task-card-highlight"));
        pause.play();
    }

    private boolean isHomePlace() {
        return placeofTask != null && placeofTask.toLowerCase().contains("home");
    }

    private void buildUI() {
        this.getStyleClass().add("task-card");
        this.setMaxWidth(Double.MAX_VALUE);
        this.setMinWidth(0);

        // ── Top row: time pill + quick action buttons ──────────────────
        timeLabel = new Label();
        timeLabel.setMinWidth(Region.USE_PREF_SIZE);
        timeBadge = new HBox(4, timeLabel);
        timeBadge.setAlignment(Pos.CENTER_LEFT);
        timeBadge.setMinWidth(Region.USE_PREF_SIZE);
        timeBadge.getStyleClass().add("task-time-pill");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button editBtn = new Button();
        editBtn.setGraphic(Icons.edit(0.50, "#94A3B8"));
        editBtn.getStyleClass().add("btn-icon-subtle");
        editBtn.setTooltip(new Tooltip("Edit Task"));
        editBtn.setFocusTraversable(false);
        editBtn.setOnAction(e -> {
            e.consume();
            onEdit.run();
        });

        Button copyBtn = new Button();
        copyBtn.setGraphic(Icons.copy(0.50, "#94A3B8"));
        copyBtn.getStyleClass().addAll("btn-icon-subtle", "btn-icon-copy");
        copyBtn.setTooltip(new Tooltip("Copy Task"));
        copyBtn.setFocusTraversable(false);
        copyBtn.setOnAction(e -> {
            e.consume();
            onCopy.run();
        });

        Button deleteBtn = new Button();
        deleteBtn.setGraphic(Icons.trash(0.50, "#94A3B8"));
        deleteBtn.getStyleClass().addAll("btn-icon-subtle", "btn-icon-danger");
        deleteBtn.setTooltip(new Tooltip("Delete Task"));
        deleteBtn.setFocusTraversable(false);
        deleteBtn.setOnAction(e -> {
            e.consume();
            onDelete.run();
        });

        actionBar = new HBox(1, editBtn, copyBtn, deleteBtn);
        actionBar.setAlignment(Pos.CENTER_RIGHT);
        actionBar.setMinWidth(Region.USE_PREF_SIZE);
        actionBar.setOpacity(0.65);

        HBox topRow = new HBox(4, timeBadge, spacer, actionBar);
        topRow.setAlignment(Pos.CENTER_LEFT);

        // ── Title ──────────────────────────────────────────────────────
        titleLabel = new Label();
        titleLabel.getStyleClass().add("task-title");
        titleLabel.setWrapText(true);
        titleLabel.setMaxWidth(Double.MAX_VALUE);

        // ── Place row ──────────────────────────────────────────────────
        placeLabel = new Label();
        placeLabel.getStyleClass().add("task-place");
        placeLabel.setWrapText(true);
        placeRow = new HBox(6);
        placeRow.setAlignment(Pos.CENTER_LEFT);

        // ── Optional note preview row ──────────────────────────────────
        notePreviewLabel = new Label();
        notePreviewLabel.getStyleClass().add("task-note-preview");
        notePreviewLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(notePreviewLabel, Priority.ALWAYS);
        noteRow = new HBox(5, Icons.note(0.48, "#64748B"), notePreviewLabel);
        noteRow.setAlignment(Pos.CENTER_LEFT);
        noteRow.setVisible(false);
        noteRow.setManaged(false);

        // ── Conflict badge (shown only if slot conflicts) ──────────────
        conflictBadge = new Label("Time conflict");
        conflictBadge.setGraphic(Icons.alertTriangle(0.5, "#FCD34D"));
        conflictBadge.setGraphicTextGap(5);
        conflictBadge.getStyleClass().add("task-conflict-badge");
        conflictBadge.setVisible(false);
        conflictBadge.setManaged(false);

        this.getChildren().setAll(topRow, titleLabel, placeRow, noteRow, conflictBadge);

        // ── Hover emphasis on action bar ───────────────────────────────
        this.setOnMouseEntered(e -> actionBar.setOpacity(1.0));
        this.setOnMouseExited(e -> actionBar.setOpacity(0.55));

        // ── Context Menu (Right-click) ─────────────────────────────────
        ContextMenu contextMenu = new ContextMenu();
        MenuItem editItem = new MenuItem("Edit Task");
        editItem.setOnAction(e -> onEdit.run());

        MenuItem copyItem = new MenuItem("Copy Task");
        copyItem.setOnAction(e -> onCopy.run());

        MenuItem deleteItem = new MenuItem("Delete Task");
        deleteItem.setOnAction(e -> onDelete.run());

        contextMenu.getItems().addAll(editItem, copyItem, new SeparatorMenuItem(), deleteItem);

        this.setOnContextMenuRequested(e -> {
            contextMenu.show(this, e.getScreenX(), e.getScreenY());
            e.consume();
        });

        // ── Double-click to edit ───────────────────────────────────────
        this.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                e.consume();
                onEdit.run();
            }
        });

        // ── Native Drag-and-Drop to reschedule across day columns ──────
        this.setOnDragDetected(e -> {
            if (taskId == null || taskId.isBlank()) return;
            Dragboard db = this.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(TASK_ID_FORMAT, taskId);
            content.putString(taskId);
            db.setContent(content);

            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            db.setDragView(this.snapshot(params, null), e.getX(), e.getY());
            this.setOpacity(0.5);
            e.consume();
        });

        this.setOnDragDone(e -> {
            this.setOpacity(1.0);
            e.consume();
        });

        cardTooltip = new Tooltip();
        cardTooltip.setWrapText(true);
        cardTooltip.setMaxWidth(320);
        cardTooltip.setShowDelay(Duration.millis(450));
        Tooltip.install(this, cardTooltip);
    }

    private void updatePlaceVisuals() {
        boolean home = isHomePlace();
        this.getStyleClass().removeAll("task-card-home", "task-card-school");
        this.getStyleClass().add(home ? "task-card-home" : "task-card-school");

        timeBadge.getStyleClass().removeAll("task-time-home", "task-time-school");
        timeBadge.getStyleClass().add(home ? "task-time-home" : "task-time-school");

        String iconColor = home ? "#C4B5FD" : "#67E8F9";
        placeLabel.setText(placeofTask.isBlank() ? "No location" : placeofTask);
        placeRow.getChildren().setAll(
                home ? Icons.home(0.52, iconColor) : Icons.mapPin(0.52, iconColor),
                placeLabel
        );
    }

    private void updateNoteVisuals() {
        String trimmed = noteOfTask == null ? "" : noteOfTask.trim();
        boolean hasMeaningfulNote = !trimmed.isEmpty() && !trimmed.equalsIgnoreCase("Note");
        if (hasMeaningfulNote) {
            String firstLine = trimmed.split("\\R")[0];
            if (firstLine.length() > 42) {
                firstLine = firstLine.substring(0, 39) + "...";
            }
            notePreviewLabel.setText(firstLine);
        }
        noteRow.setVisible(hasMeaningfulNote);
        noteRow.setManaged(hasMeaningfulNote);
    }

    private void updateCardTooltip(boolean hasConflict) {
        StringBuilder sb = new StringBuilder();
        sb.append(titleTask).append("\n");
        sb.append("Time: ").append(TimeUtils.normalizeDisplay(timeOfTask));
        if (!dayOfWeek.isBlank()) {
            sb.append(" (").append(dayOfWeek).append(")");
        }
        if (!placeofTask.isBlank()) {
            sb.append("\nPlace: ").append(placeofTask);
        }
        if (!noteOfTask.isBlank()) {
            sb.append("\nNote: ").append(noteOfTask);
        }
        if (hasConflict) {
            sb.append("\n\nWarning: Shares this time slot with another task.");
        }
        sb.append("\n\nDouble-click to edit • Drag to move day • Right-click for menu");
        cardTooltip.setText(sb.toString());
    }

    public TaskModel toModel() {
        return new TaskModel(
                taskId,
                titleTask,
                timeOfTask,
                placeofTask,
                noteOfTask,
                dayOfWeek,
                this.getLayoutX(),
                this.getLayoutY()
        );
    }
}