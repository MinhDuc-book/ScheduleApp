package schedule.assist.demo.ui;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.Duration;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.service.ScheduleConflictDetector;
import schedule.assist.demo.service.TaskManager;
import schedule.assist.demo.util.TimeUtils;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Stable, responsive modal editor supporting Create, Edit, and Copy Task flows.
 * Performs live scheduling conflict checks excluding the currently edited task itself,
 * preserves user input during conflict warnings, and never corrupts the overlay stack.
 */
public class TaskEditor {

    public enum Mode {
        CREATE,
        EDIT,
        COPY
    }

    public record EditorSubmission(
            String title,
            String time,
            String place,
            String note,
            String dayOfWeek,
            boolean allowConflict
    ) {}

    private static final String[] QUICK_TIMES = {"08:00", "09:50", "10:00", "13:30", "14:00", "16:20", "20:00"};
    private static final String[] QUICK_PLACES = {"Home", "GĐ3", "GĐ4"};

    private final Mode mode;
    private final TaskModel initialModel;
    private final String excludeTaskId;
    private final TaskManager taskManager;
    private final StackPane modalHost;
    private final String stylesheetUrl;

    private final Consumer<EditorSubmission> onSave;
    private final Runnable onDelete;
    private final Runnable onRequestCopy;
    private final Runnable onClosed;

    private StackPane overlay;
    private boolean closing = false;

    private TextField titleField;
    private TextField timeField;
    private TextField placeField;
    private TextArea noteArea;
    private ToggleGroup dayToggleGroup;
    private VBox conflictBanner;
    private Label conflictMessageLabel;
    private HBox errorBanner;
    private Label errorMessageLabel;

    public TaskEditor(
            Mode mode,
            TaskModel initialModel,
            TaskManager taskManager,
            StackPane modalHost,
            String stylesheetUrl,
            Consumer<EditorSubmission> onSave,
            Runnable onDelete,
            Runnable onRequestCopy,
            Runnable onClosed
    ) {
        this.mode = mode;
        this.initialModel = initialModel;
        this.excludeTaskId = (mode == Mode.EDIT && initialModel != null) ? initialModel.getId() : null;
        this.taskManager = taskManager;
        this.modalHost = modalHost;
        this.stylesheetUrl = stylesheetUrl;
        this.onSave = onSave;
        this.onDelete = onDelete;
        this.onRequestCopy = onRequestCopy;
        this.onClosed = onClosed;
    }

    public void show() {
        Region backdrop = new Region();
        backdrop.getStyleClass().add("modal-backdrop");
        backdrop.setOnMouseClicked(e -> closeModal());

        VBox modalCard = buildModalCard();
        modalCard.setOnMouseClicked(e -> e.consume());

        // Responsive modal width & clean height clamping for shorter screens (e.g. 1366x768)
        modalCard.prefWidthProperty().bind(Bindings.createDoubleBinding(() -> {
            double hostW = modalHost.getWidth();
            if (hostW <= 0) return 520.0;
            return Math.max(360.0, Math.min(540.0, hostW - 48.0));
        }, modalHost.widthProperty()));
        modalCard.setMaxWidth(560);
        modalCard.setMaxHeight(Region.USE_PREF_SIZE);

        ScrollPane modalScroll = new ScrollPane(modalCard);
        modalScroll.getStyleClass().add("board-scroll");
        modalScroll.setFitToWidth(true);
        modalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        modalScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        modalScroll.setPrefHeight(Region.USE_COMPUTED_SIZE);
        modalScroll.maxWidthProperty().bind(modalCard.prefWidthProperty().add(4));
        modalScroll.maxHeightProperty().bind(Bindings.createDoubleBinding(() -> {
            double hostH = modalHost.getHeight();
            double cardH = modalCard.prefHeight(modalCard.getPrefWidth());
            double maxAllowed = (hostH <= 0) ? 680.0 : Math.max(360.0, hostH - 48.0);
            return (cardH > 0) ? Math.min(maxAllowed, cardH + 6.0) : maxAllowed;
        }, modalHost.heightProperty(), modalCard.heightProperty(), conflictBanner.visibleProperty(), errorBanner.visibleProperty()));

        StackPane centerHolder = new StackPane(modalScroll);
        centerHolder.setPickOnBounds(false);
        centerHolder.setPadding(new Insets(16));
        StackPane.setAlignment(modalScroll, Pos.CENTER);

        overlay = new StackPane(backdrop, centerHolder);
        overlay.setAlignment(Pos.CENTER);
        overlay.prefWidthProperty().bind(modalHost.widthProperty());
        overlay.prefHeightProperty().bind(modalHost.heightProperty());

        // Escape cancels cleanly without saving invalid/unintended changes
        overlay.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                e.consume();
                closeModal();
            } else if (e.getCode() == KeyCode.ENTER && e.isControlDown()) {
                e.consume();
                attemptSave();
            }
        });

        overlay.setOpacity(0);
        modalHost.getChildren().add(overlay);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(150), overlay);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        refreshConflictBanner();
        Platform.runLater(() -> {
            if (mode == Mode.COPY) {
                timeField.requestFocus();
                timeField.selectAll();
            } else {
                titleField.requestFocus();
                titleField.positionCaret(titleField.getText().length());
            }
        });
    }

    private VBox buildModalCard() {
        String headingText = switch (mode) {
            case CREATE -> "Create New Task";
            case EDIT   -> "Edit Task";
            case COPY   -> "Copy Task";
        };
        String subtitleText = switch (mode) {
            case CREATE -> "Schedule a task on your weekly board.";
            case EDIT   -> "Update details or reschedule to another day and time.";
            case COPY   -> "Creates an independent copy. Adjust day or time if needed to avoid conflicts.";
        };

        Label titleHeading = new Label(headingText);
        titleHeading.getStyleClass().add("modal-title");
        Label subtitle = new Label(subtitleText);
        subtitle.getStyleClass().add("modal-subtitle");
        subtitle.setWrapText(true);

        VBox headerText = new VBox(3, titleHeading, subtitle);
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("btn-icon-subtle");
        closeBtn.setOnAction(e -> closeModal());

        HBox header = new HBox(12, headerText, headerSpacer, closeBtn);
        header.setAlignment(Pos.TOP_LEFT);

        // ── Inline Error Banner ────────────────────────────────────────
        errorMessageLabel = new Label();
        errorMessageLabel.getStyleClass().add("error-banner-text");
        errorMessageLabel.setWrapText(true);
        errorBanner = new HBox(8, errorMessageLabel);
        errorBanner.getStyleClass().add("error-banner");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);

        // ── Live Scheduling Conflict Banner ────────────────────────────
        Label conflictTitle = new Label("Scheduling Conflict Detected");
        conflictTitle.getStyleClass().add("conflict-banner-title");
        HBox conflictHeader = new HBox(7, Icons.alertTriangle(0.65, "#FCD34D"), conflictTitle);
        conflictHeader.setAlignment(Pos.CENTER_LEFT);

        conflictMessageLabel = new Label();
        conflictMessageLabel.getStyleClass().add("conflict-banner-text");
        conflictMessageLabel.setWrapText(true);

        conflictBanner = new VBox(4, conflictHeader, conflictMessageLabel);
        conflictBanner.getStyleClass().add("conflict-banner");
        conflictBanner.setVisible(false);
        conflictBanner.setManaged(false);

        // ── Form Fields ────────────────────────────────────────────────
        titleField = new TextField(initialModel != null ? initialModel.getTitleTask() : "");
        titleField.getStyleClass().add("form-input");
        titleField.setPromptText("e.g., Operating Systems, Team Meeting");
        titleField.setOnAction(e -> attemptSave());
        titleField.textProperty().addListener((obs, o, n) -> {
            clearError();
            refreshConflictBanner();
        });

        // Day selector toggle pills
        dayToggleGroup = new ToggleGroup();
        FlowPane dayPills = new FlowPane(6, 6);
        String initialDay = initialModel != null ? TaskManager.normalizeDay(initialModel.getDayOfWeek()) : "";

        for (String day : TaskManager.DAYS_OF_WEEK) {
            ToggleButton pill = new ToggleButton(day);
            pill.setUserData(day);
            pill.setToggleGroup(dayToggleGroup);
            pill.getStyleClass().add("day-pill");
            if (day.equalsIgnoreCase(initialDay)) {
                pill.setSelected(true);
            }
            dayPills.getChildren().add(pill);
        }
        ToggleButton unscheduledPill = new ToggleButton("Unscheduled");
        unscheduledPill.setUserData("");
        unscheduledPill.setToggleGroup(dayToggleGroup);
        unscheduledPill.getStyleClass().add("day-pill");
        if (initialDay.isBlank()) {
            unscheduledPill.setSelected(true);
        }
        dayPills.getChildren().add(unscheduledPill);

        // Prevent deselecting all day toggles
        dayToggleGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null && oldToggle != null) {
                oldToggle.setSelected(true);
                return;
            }
            clearError();
            refreshConflictBanner();
        });

        // Time input + quick time chips
        timeField = new TextField(initialModel != null ? initialModel.getTimeOfTask() : "10:00");
        timeField.getStyleClass().add("form-input");
        timeField.setPromptText("HH:mm (e.g., 09:50 or 14:00)");
        timeField.setOnAction(e -> attemptSave());
        timeField.textProperty().addListener((obs, o, n) -> {
            clearError();
            refreshConflictBanner();
        });

        FlowPane timeChips = new FlowPane(6, 6);
        for (String preset : QUICK_TIMES) {
            Button chip = new Button(preset);
            chip.getStyleClass().add("quick-chip");
            chip.setFocusTraversable(false);
            chip.setOnAction(e -> {
                timeField.setText(preset);
                timeField.positionCaret(preset.length());
            });
            timeChips.getChildren().add(chip);
        }
        VBox timeGroup = new VBox(6, timeField, timeChips);

        // Place input + quick place chips
        placeField = new TextField(initialModel != null ? initialModel.getPlaceofTask() : "");
        placeField.getStyleClass().add("form-input");
        placeField.setPromptText("e.g., GĐ4, Home, Room 406");
        placeField.setOnAction(e -> attemptSave());

        FlowPane placeChips = new FlowPane(6, 6);
        for (String placePreset : QUICK_PLACES) {
            Button chip = new Button(placePreset);
            chip.getStyleClass().add("quick-chip");
            chip.setFocusTraversable(false);
            chip.setOnAction(e -> {
                placeField.setText(placePreset);
                placeField.positionCaret(placePreset.length());
            });
            placeChips.getChildren().add(chip);
        }
        VBox placeGroup = new VBox(6, placeField, placeChips);

        // Note textarea
        noteArea = new TextArea(initialModel != null ? initialModel.getNoteOfTask() : "");
        noteArea.getStyleClass().add("form-textarea");
        noteArea.setPromptText("Optional notes, links, preparation steps...");
        noteArea.setWrapText(true);
        noteArea.setPrefRowCount(3);
        noteArea.setMinHeight(78);
        noteArea.setMaxHeight(130);

        // ── Footer Action Bar ──────────────────────────────────────────
        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(6, 0, 0, 0));

        if (mode == Mode.EDIT) {
            DeleteTaskButton deleteBtn = new DeleteTaskButton();
            deleteBtn.setGraphic(Icons.trash(0.55, "#FCA5A5"));
            deleteBtn.setGraphicTextGap(6);
            deleteBtn.setOnAction(e -> {
                closeModal();
                if (onDelete != null) onDelete.run();
            });

            Button copyBtn = new Button("Copy Task");
            copyBtn.setGraphic(Icons.copy(0.55, "#E2E8F0"));
            copyBtn.setGraphicTextGap(6);
            copyBtn.getStyleClass().add("btn-secondary");
            copyBtn.setOnAction(e -> {
                closeModal();
                if (onRequestCopy != null) onRequestCopy.run();
            });

            Region footerSpacer = new Region();
            HBox.setHgrow(footerSpacer, Priority.ALWAYS);
            footer.getChildren().addAll(deleteBtn, copyBtn, footerSpacer);
        }

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> closeModal());

        String saveLabel = switch (mode) {
            case CREATE -> "Create Task";
            case EDIT   -> "Save Changes";
            case COPY   -> "Save Copy";
        };
        Button saveBtn = new Button(saveLabel);
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> attemptSave());

        footer.getChildren().addAll(cancelBtn, saveBtn);

        VBox card = new VBox(12,
                header,
                errorBanner,
                conflictBanner,
                labeledSection("Title *", titleField),
                labeledSection("Day of Week", dayPills),
                labeledSection("Time (HH:mm) *", timeGroup),
                labeledSection("Location / Place", placeGroup),
                labeledSection("Notes", noteArea),
                footer
        );
        card.getStyleClass().add("modal-card");
        return card;
    }

    private VBox labeledSection(String labelText, javafx.scene.Node content) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("form-label");
        return new VBox(5, lbl, content);
    }

    private String getSelectedDay() {
        if (dayToggleGroup == null || dayToggleGroup.getSelectedToggle() == null) {
            return "";
        }
        Object data = dayToggleGroup.getSelectedToggle().getUserData();
        return data == null ? "" : data.toString();
    }

    private void refreshConflictBanner() {
        if (timeField == null || conflictBanner == null) return;
        String enteredTime = timeField.getText() == null ? "" : timeField.getText().trim();
        String selectedDay = getSelectedDay();

        timeField.getStyleClass().removeAll("form-input-warning", "form-input-error");

        if (!TimeUtils.isValidTime(enteredTime) || selectedDay.isBlank()) {
            conflictBanner.setVisible(false);
            conflictBanner.setManaged(false);
            return;
        }

        List<TaskModel> conflicts = taskManager.findConflicts(excludeTaskId, selectedDay, enteredTime);
        if (conflicts.isEmpty()) {
            conflictBanner.setVisible(false);
            conflictBanner.setManaged(false);
        } else {
            String summary = ScheduleConflictDetector.formatConflictSummary(
                    titleField.getText(), enteredTime, selectedDay, conflicts
            );
            conflictMessageLabel.setText(summary + " Change the day or time, or confirm on save.");
            conflictBanner.setVisible(true);
            conflictBanner.setManaged(true);
            timeField.getStyleClass().add("form-input-warning");
        }
    }

    private void showError(String message) {
        errorMessageLabel.setText(message);
        errorBanner.setVisible(true);
        errorBanner.setManaged(true);
    }

    private void clearError() {
        if (errorBanner != null) {
            errorBanner.setVisible(false);
            errorBanner.setManaged(false);
        }
        if (titleField != null) titleField.getStyleClass().remove("form-input-error");
        if (timeField != null) timeField.getStyleClass().remove("form-input-error");
    }

    private void attemptSave() {
        if (closing) return;

        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        String time = timeField.getText() == null ? "" : timeField.getText().trim();
        String place = placeField.getText() == null ? "" : placeField.getText().trim();
        String note = noteArea.getText() == null ? "" : noteArea.getText().trim();
        String day = getSelectedDay();

        if (title.isEmpty()) {
            showError("Please enter a task title.");
            titleField.getStyleClass().add("form-input-error");
            titleField.requestFocus();
            return;
        }

        if (!TimeUtils.isValidTime(time)) {
            showError("Please enter a valid 24-hour time in HH:mm format (e.g., 09:50 or 20:00).");
            timeField.getStyleClass().add("form-input-error");
            timeField.requestFocus();
            return;
        }

        List<TaskModel> conflicts = taskManager.findConflicts(excludeTaskId, day, time);
        if (!conflicts.isEmpty()) {
            boolean proceedAnyway = showConflictConfirmationDialog(title, time, day, conflicts);
            if (!proceedAnyway) {
                // Keep editor open and stable; NEVER reset the user's selected time!
                refreshConflictBanner();
                timeField.requestFocus();
                return;
            }
            closeModal();
            if (onSave != null) {
                onSave.accept(new EditorSubmission(title, time, place, note, day, true));
            }
            return;
        }

        closeModal();
        if (onSave != null) {
            onSave.accept(new EditorSubmission(title, time, place, note, day, false));
        }
    }

    private boolean showConflictConfirmationDialog(
            String title,
            String time,
            String day,
            List<TaskModel> conflicts
    ) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        Window owner = modalHost.getScene() != null ? modalHost.getScene().getWindow() : null;
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle("Scheduling Conflict");
        alert.setHeaderText("Time slot already occupied on " + day + " at " + TimeUtils.normalizeDisplay(time));
        alert.setContentText(
                ScheduleConflictDetector.formatConflictSummary(title, time, day, conflicts)
                        + "\n\nWould you like to keep editing to pick another time, or save anyway?"
        );

        ButtonType keepEditingBtn = new ButtonType("Keep Editing", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType saveAnywayBtn = new ButtonType("Save Anyway", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(keepEditingBtn, saveAnywayBtn);

        if (stylesheetUrl != null) {
            alert.getDialogPane().getStylesheets().add(stylesheetUrl);
        }
        Button defaultBtn = (Button) alert.getDialogPane().lookupButton(keepEditingBtn);
        if (defaultBtn != null) {
            defaultBtn.setDefaultButton(true);
        }

        Optional<ButtonType> choice = alert.showAndWait();
        return choice.isPresent() && choice.get() == saveAnywayBtn;
    }

    public void closeModal() {
        if (closing) return;
        closing = true;
        if (overlay == null) {
            if (onClosed != null) onClosed.run();
            return;
        }
        FadeTransition fadeOut = new FadeTransition(Duration.millis(120), overlay);
        fadeOut.setFromValue(overlay.getOpacity());
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> {
            modalHost.getChildren().remove(overlay);
            if (onClosed != null) onClosed.run();
        });
        fadeOut.play();
    }
}