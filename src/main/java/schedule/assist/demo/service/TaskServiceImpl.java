package schedule.assist.demo.service;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.repository.TaskRepository;
import schedule.assist.demo.ui.Task;
import schedule.assist.demo.ui.TaskEditor;
import schedule.assist.demo.ui.Week;
import schedule.assist.demo.util.TimeUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

public class TaskServiceImpl implements TaskService {

    private final TaskManager taskManager;
    private final Week weekView;
    private final StackPane modalHost;
    private final String stylesheetUrl;
    private final Runnable onDataChanged;
    private final BiConsumer<String, Boolean> onToast;

    private final List<Task> renderedTasks = new ArrayList<>();
    private String searchQuery = "";
    private String placeFilter = "ALL"; // ALL, SCHOOL, HOME
    private boolean editorOpen = false;

    public TaskServiceImpl(
            TaskRepository repository,
            Week weekView,
            StackPane modalHost,
            String stylesheetUrl,
            Runnable onDataChanged,
            BiConsumer<String, Boolean> onToast
    ) {
        this.taskManager = new TaskManager(repository);
        this.weekView = weekView;
        this.modalHost = modalHost;
        this.stylesheetUrl = stylesheetUrl;
        this.onDataChanged = onDataChanged != null ? onDataChanged : () -> {};
        this.onToast = onToast != null ? onToast : (msg, warn) -> {};
    }

    public void loadInitialTasks() {
        taskManager.loadAll();
        refreshUI(null);
    }

    @Override
    public Task createTask() {
        openCreateDialog("Mon");
        return null;
    }

    @Override
    public void openCreateDialog(String defaultDay) {
        openCreateDialog(defaultDay, "10:00");
    }

    @Override
    public void openCreateDialog(String defaultDay, String defaultTime) {
        if (editorOpen) return;
        editorOpen = true;

        String initialTime = (defaultTime == null || defaultTime.isBlank()) ? "10:00" : defaultTime;
        TaskModel template = new TaskModel(
                "",
                initialTime,
                "GĐ4",
                "",
                TaskManager.normalizeDay(defaultDay),
                0,
                0
        );

        TaskEditor editor = new TaskEditor(
                TaskEditor.Mode.CREATE,
                template,
                taskManager,
                modalHost,
                stylesheetUrl,
                submission -> {
                    TaskManager.SaveResult result = taskManager.createTask(
                            submission.title(),
                            submission.time(),
                            submission.place(),
                            submission.note(),
                            submission.dayOfWeek(),
                            submission.allowConflict()
                    );
                    if (result.saved() && result.task() != null) {
                        refreshUI(result.task().getId());
                        String targetLabel = result.task().getDayOfWeek().isBlank()
                                ? "Unscheduled"
                                : result.task().getDayOfWeek() + " at " + TimeUtils.normalizeDisplay(result.task().getTimeOfTask());
                        onToast.accept("Created \"" + result.task().getTitleTask() + "\" (" + targetLabel + ")", false);
                    }
                },
                null,
                null,
                () -> editorOpen = false
        );
        editor.show();
    }

    @Override
    public void openEditDialog(TaskModel model) {
        openEditDialogWithOverrideDay(model, null);
    }

    private void openEditDialogWithOverrideDay(TaskModel model, String overrideDay) {
        if (model == null || editorOpen) return;
        Optional<TaskModel> liveOpt = taskManager.findById(model.getId());
        if (liveOpt.isEmpty()) return;

        TaskModel live = liveOpt.get();
        TaskModel editorModel = (overrideDay == null)
                ? live
                : new TaskModel(
                        live.getId(),
                        live.getTitleTask(),
                        live.getTimeOfTask(),
                        live.getPlaceofTask(),
                        live.getNoteOfTask(),
                        overrideDay,
                        live.getLayoutX(),
                        live.getLayoutY()
                );

        editorOpen = true;
        final boolean[] transitionToCopy = {false};

        TaskEditor editor = new TaskEditor(
                TaskEditor.Mode.EDIT,
                editorModel,
                taskManager,
                modalHost,
                stylesheetUrl,
                submission -> {
                    TaskManager.SaveResult result = taskManager.updateTask(
                            live.getId(),
                            submission.title(),
                            submission.time(),
                            submission.place(),
                            submission.note(),
                            submission.dayOfWeek(),
                            submission.allowConflict()
                    );
                    if (result.saved() && result.task() != null) {
                        refreshUI(result.task().getId());
                        onToast.accept("Updated \"" + result.task().getTitleTask() + "\"", false);
                    }
                },
                () -> deleteTaskById(live.getId()),
                () -> transitionToCopy[0] = true,
                () -> {
                    editorOpen = false;
                    if (transitionToCopy[0]) {
                        Platform.runLater(() -> copyTask(live));
                    }
                }
        );
        editor.show();
    }

    @Override
    public void copyTask(TaskModel source) {
        if (source == null || editorOpen) return;

        Optional<TaskModel> copyOpt = taskManager.prepareCopy(source.getId());
        if (copyOpt.isEmpty()) return;

        TaskModel preparedCopy = copyOpt.get();
        List<TaskModel> conflicts = taskManager.findConflicts(
                preparedCopy.getId(),
                preparedCopy.getDayOfWeek(),
                preparedCopy.getTimeOfTask()
        );

        // If unscheduled or no conflict exists, duplicate directly with immediate feedback
        if (conflicts.isEmpty()) {
            TaskManager.SaveResult result = taskManager.duplicateTask(source.getId(), false);
            if (result.saved() && result.task() != null) {
                refreshUI(result.task().getId());
                onToast.accept("Copied \"" + result.task().getTitleTask() + "\" as a new task", false);
            }
            return;
        }

        // Inherited time slot is occupied (typically by the original task):
        // open Copy Task editor pre-filled with all inherited data & live conflict warning
        editorOpen = true;
        TaskEditor editor = new TaskEditor(
                TaskEditor.Mode.COPY,
                preparedCopy,
                taskManager,
                modalHost,
                stylesheetUrl,
                submission -> {
                    TaskManager.SaveResult result = taskManager.createTask(
                            submission.title(),
                            submission.time(),
                            submission.place(),
                            submission.note(),
                            submission.dayOfWeek(),
                            submission.allowConflict()
                    );
                    if (result.saved() && result.task() != null) {
                        refreshUI(result.task().getId());
                        String slot = result.task().getDayOfWeek().isBlank()
                                ? "Unscheduled"
                                : result.task().getDayOfWeek() + " at " + TimeUtils.normalizeDisplay(result.task().getTimeOfTask());
                        onToast.accept("Copied \"" + result.task().getTitleTask() + "\" to " + slot, false);
                    }
                },
                null,
                null,
                () -> editorOpen = false
        );
        editor.show();
    }

    @Override
    public void moveTaskToDay(String taskId, String targetDay) {
        Optional<TaskModel> existingOpt = taskManager.findById(taskId);
        if (existingOpt.isEmpty()) return;
        TaskModel existing = existingOpt.get();
        String cleanDay = TaskManager.normalizeDay(targetDay);

        if (cleanDay.equalsIgnoreCase(existing.getDayOfWeek().trim())) {
            return;
        }

        TaskManager.SaveResult result = taskManager.moveTaskToDay(taskId, cleanDay, false);
        if (result.saved()) {
            refreshUI(taskId);
            String label = cleanDay.isBlank() ? "Unscheduled" : cleanDay;
            onToast.accept("Moved \"" + existing.getTitleTask() + "\" to " + label, false);
            return;
        }

        if (!result.conflicts().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            Window owner = modalHost.getScene() != null ? modalHost.getScene().getWindow() : null;
            if (owner != null) {
                alert.initOwner(owner);
            }
            alert.setTitle("Scheduling Conflict");
            alert.setHeaderText("Cannot move cleanly to " + cleanDay + " at " + TimeUtils.normalizeDisplay(existing.getTimeOfTask()));
            alert.setContentText(
                    ScheduleConflictDetector.formatConflictSummary(
                            existing.getTitleTask(),
                            existing.getTimeOfTask(),
                            cleanDay,
                            result.conflicts()
                    ) + "\n\nChoose how you want to proceed:"
            );

            ButtonType adjustTimeBtn = new ButtonType("Adjust Time", ButtonBar.ButtonData.OK_DONE);
            ButtonType moveAnywayBtn = new ButtonType("Move Anyway", ButtonBar.ButtonData.YES);
            ButtonType cancelBtn = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(adjustTimeBtn, moveAnywayBtn, cancelBtn);

            if (stylesheetUrl != null) {
                alert.getDialogPane().getStylesheets().add(stylesheetUrl);
            }
            Button defaultBtn = (Button) alert.getDialogPane().lookupButton(adjustTimeBtn);
            if (defaultBtn != null) {
                defaultBtn.setDefaultButton(true);
            }

            Optional<ButtonType> choice = alert.showAndWait();
            if (choice.isEmpty() || choice.get() == cancelBtn) {
                return;
            }
            if (choice.get() == adjustTimeBtn) {
                openEditDialogWithOverrideDay(existing, cleanDay);
            } else if (choice.get() == moveAnywayBtn) {
                TaskManager.SaveResult forced = taskManager.moveTaskToDay(taskId, cleanDay, true);
                if (forced.saved()) {
                    refreshUI(taskId);
                    onToast.accept("Moved \"" + existing.getTitleTask() + "\" to " + cleanDay + " (time conflict)", true);
                }
            }
        }
    }

    @Override
    public void loadTask(TaskModel model) {
        if (model == null) return;
        taskManager.createTask(
                model.getTitleTask(),
                model.getTimeOfTask(),
                model.getPlaceofTask(),
                model.getNoteOfTask(),
                model.getDayOfWeek(),
                true
        );
        refreshUI(null);
    }

    @Override
    public void deleteTask(Task task) {
        if (task != null) {
            deleteTaskById(task.getTaskId());
        }
    }

    @Override
    public void deleteTaskById(String taskId) {
        Optional<TaskModel> existing = taskManager.findById(taskId);
        if (existing.isEmpty()) return;
        String title = existing.get().getTitleTask();
        if (taskManager.deleteTask(taskId)) {
            refreshUI(null);
            onToast.accept("Deleted \"" + title + "\"", false);
        }
    }

    @Override
    public void saveAll() {
        taskManager.saveAll();
    }

    @Override
    public List<Task> getAll() {
        return List.copyOf(renderedTasks);
    }

    @Override
    public TaskManager getTaskManager() {
        return taskManager;
    }

    @Override
    public void setFilter(String searchQuery, String placeFilter) {
        this.searchQuery = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        this.placeFilter = placeFilter == null ? "ALL" : placeFilter;
        refreshUI(null);
    }

    @Override
    public void refreshUI(String highlightTaskId) {
        renderedTasks.clear();
        Map<String, List<Task>> cardsByDay = new LinkedHashMap<>();
        boolean hasFilter = !searchQuery.isEmpty() || !"ALL".equalsIgnoreCase(placeFilter);

        for (String day : TaskManager.DAYS_OF_WEEK) {
            List<Task> dayCards = new ArrayList<>();
            for (TaskModel model : taskManager.getTasksForDay(day)) {
                if (!matchesFilter(model)) continue;
                Task card = buildCard(model);
                dayCards.add(card);
                renderedTasks.add(card);
            }
            cardsByDay.put(day, dayCards);
        }

        weekView.renderTasks(cardsByDay, highlightTaskId, hasFilter);
        onDataChanged.run();
    }

    private Task buildCard(TaskModel model) {
        boolean hasConflict = taskManager.hasConflict(model);
        Task card = new Task(model, hasConflict);
        card.onEdit = () -> openEditDialog(model);
        card.onCopy = () -> copyTask(model);
        card.onDelete = () -> deleteTaskById(model.getId());
        return card;
    }

    private boolean matchesFilter(TaskModel model) {
        if ("HOME".equalsIgnoreCase(placeFilter)) {
            if (!model.getPlaceofTask().toLowerCase(Locale.ROOT).contains("home")) {
                return false;
            }
        } else if ("SCHOOL".equalsIgnoreCase(placeFilter)) {
            if (model.getPlaceofTask().toLowerCase(Locale.ROOT).contains("home")) {
                return false;
            }
        }

        if (!searchQuery.isEmpty()) {
            String haystack = (model.getTitleTask() + " " + model.getPlaceofTask() + " "
                    + model.getNoteOfTask() + " " + model.getTimeOfTask() + " " + model.getDayOfWeek())
                    .toLowerCase(Locale.ROOT);
            return haystack.contains(searchQuery);
        }
        return true;
    }
}
