package schedule.assist.demo.service;

import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.repository.TaskRepository;
import schedule.assist.demo.util.TimeUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Core headless task & scheduling service.
 * Manages task CRUD, duplication, conflict checking, sorting, and persistence
 * independently of JavaFX UI nodes.
 */
public class TaskManager {

    public static final List<String> DAYS_OF_WEEK = List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");

    private final TaskRepository repository;
    private final List<TaskModel> tasks = new ArrayList<>();

    public record SaveResult(boolean saved, TaskModel task, List<TaskModel> conflicts, String errorMessage) {
        public static SaveResult success(TaskModel task) {
            return new SaveResult(true, task, List.of(), null);
        }

        public static SaveResult conflict(TaskModel candidate, List<TaskModel> conflicts) {
            return new SaveResult(false, candidate, List.copyOf(conflicts), null);
        }

        public static SaveResult error(String errorMessage) {
            return new SaveResult(false, null, List.of(), errorMessage);
        }
    }

    public TaskManager(TaskRepository repository) {
        this.repository = repository;
    }

    public List<TaskModel> loadAll() {
        tasks.clear();
        List<TaskModel> loaded = repository.loadAll();
        if (loaded != null) {
            for (TaskModel model : loaded) {
                if (model != null) {
                    model.getId(); // ensure backward-compatible UUID
                    tasks.add(model);
                }
            }
        }
        return getAll();
    }

    public List<TaskModel> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(tasks));
    }

    public Optional<TaskModel> findById(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return tasks.stream().filter(t -> id.equals(t.getId())).findFirst();
    }

    public List<TaskModel> getTasksForDay(String dayOfWeek) {
        if (dayOfWeek == null || dayOfWeek.isBlank()) {
            return getUnscheduledTasks();
        }
        List<TaskModel> result = new ArrayList<>();
        for (TaskModel task : tasks) {
            if (dayOfWeek.equalsIgnoreCase(task.getDayOfWeek().trim())) {
                result.add(task);
            }
        }
        result.sort(Comparator.comparingInt(t -> TimeUtils.sortKey(t.getTimeOfTask())));
        return result;
    }

    public List<TaskModel> getUnscheduledTasks() {
        List<TaskModel> result = new ArrayList<>();
        for (TaskModel task : tasks) {
            if (task.getDayOfWeek().isBlank()) {
                result.add(task);
            }
        }
        result.sort(Comparator.comparingInt(t -> TimeUtils.sortKey(t.getTimeOfTask())));
        return result;
    }

    /**
     * Finds all tasks conflicting with the given day and time, strictly excluding {@code excludeTaskId}.
     */
    public List<TaskModel> findConflicts(String excludeTaskId, String dayOfWeek, String timeOfTask) {
        return ScheduleConflictDetector.findConflicts(excludeTaskId, dayOfWeek, timeOfTask, tasks);
    }

    /**
     * Checks whether an existing task currently shares its day+time with any other task.
     */
    public boolean hasConflict(TaskModel task) {
        return ScheduleConflictDetector.hasConflict(task, tasks);
    }

    /**
     * Creates a new task after checking conflicts.
     */
    public SaveResult createTask(
            String title,
            String time,
            String place,
            String note,
            String dayOfWeek,
            boolean allowConflict
    ) {
        String cleanTitle = title == null ? "" : title.trim();
        String cleanTime = time == null ? "" : time.trim();
        String cleanPlace = place == null ? "" : place.trim();
        String cleanNote = note == null ? "" : note.trim();
        String cleanDay = normalizeDay(dayOfWeek);

        if (cleanTitle.isEmpty()) {
            return SaveResult.error("Task title is required.");
        }
        if (!TimeUtils.isValidTime(cleanTime)) {
            return SaveResult.error("Please enter a valid time in HH:mm format (e.g. 09:30 or 14:00).");
        }

        TaskModel newTask = new TaskModel(
                cleanTitle,
                cleanTime,
                cleanPlace,
                cleanNote,
                cleanDay,
                legacyLayoutX(cleanDay),
                TimeUtils.legacyLayoutY(cleanTime)
        );

        List<TaskModel> conflicts = findConflicts(newTask.getId(), cleanDay, cleanTime);
        if (!conflicts.isEmpty() && !allowConflict) {
            return SaveResult.conflict(newTask, conflicts);
        }

        tasks.add(newTask);
        saveAll();
        return SaveResult.success(newTask);
    }

    /**
     * Updates an existing task by ID. Explicitly excludes the edited task itself from conflict checks.
     * Does NOT mutate the existing task if validation fails or conflict is not confirmed.
     */
    public SaveResult updateTask(
            String taskId,
            String title,
            String time,
            String place,
            String note,
            String dayOfWeek,
            boolean allowConflict
    ) {
        Optional<TaskModel> existingOpt = findById(taskId);
        if (existingOpt.isEmpty()) {
            return SaveResult.error("Task not found.");
        }
        TaskModel existing = existingOpt.get();

        String cleanTitle = title == null ? "" : title.trim();
        String cleanTime = time == null ? "" : time.trim();
        String cleanPlace = place == null ? "" : place.trim();
        String cleanNote = note == null ? "" : note.trim();
        String cleanDay = normalizeDay(dayOfWeek);

        if (cleanTitle.isEmpty()) {
            return SaveResult.error("Task title is required.");
        }
        if (!TimeUtils.isValidTime(cleanTime)) {
            return SaveResult.error("Please enter a valid time in HH:mm format (e.g. 09:30 or 14:00).");
        }

        List<TaskModel> conflicts = findConflicts(existing.getId(), cleanDay, cleanTime);
        if (!conflicts.isEmpty() && !allowConflict) {
            TaskModel preview = new TaskModel(
                    existing.getId(),
                    cleanTitle,
                    cleanTime,
                    cleanPlace,
                    cleanNote,
                    cleanDay,
                    legacyLayoutX(cleanDay),
                    TimeUtils.legacyLayoutY(cleanTime)
            );
            return SaveResult.conflict(preview, conflicts);
        }

        existing.setTitleTask(cleanTitle);
        existing.setTimeOfTask(cleanTime);
        existing.setPlaceofTask(cleanPlace);
        existing.setNoteOfTask(cleanNote);
        existing.setDayOfWeek(cleanDay);
        existing.setLayoutX(legacyLayoutX(cleanDay));
        existing.setLayoutY(TimeUtils.legacyLayoutY(cleanTime));

        saveAll();
        return SaveResult.success(existing);
    }

    /**
     * Moves an existing task to a target day (e.g., via drag-and-drop), keeping its time and metadata.
     */
    public SaveResult moveTaskToDay(String taskId, String targetDay, boolean allowConflict) {
        Optional<TaskModel> existingOpt = findById(taskId);
        if (existingOpt.isEmpty()) {
            return SaveResult.error("Task not found.");
        }
        TaskModel existing = existingOpt.get();
        String cleanDay = normalizeDay(targetDay);

        // Moving to the same day it already belongs to never conflicts with itself
        if (cleanDay.equalsIgnoreCase(existing.getDayOfWeek().trim())) {
            return SaveResult.success(existing);
        }

        List<TaskModel> conflicts = findConflicts(existing.getId(), cleanDay, existing.getTimeOfTask());
        if (!conflicts.isEmpty() && !allowConflict) {
            return SaveResult.conflict(existing, conflicts);
        }

        existing.setDayOfWeek(cleanDay);
        existing.setLayoutX(legacyLayoutX(cleanDay));
        saveAll();
        return SaveResult.success(existing);
    }

    /**
     * Prepares an independent copy of an existing task with a brand-new unique ID
     * without mutating the original or adding to the task list yet.
     */
    public Optional<TaskModel> prepareCopy(String sourceTaskId) {
        return findById(sourceTaskId).map(TaskModel::copyWithNewId);
    }

    /**
     * Duplicates an existing task directly, respecting scheduling conflict detection.
     * If the inherited slot is occupied and {@code allowConflict} is false, returns a conflict result
     * containing the prepared copy and all conflicting tasks so the UI can warn the user.
     */
    public SaveResult duplicateTask(String sourceTaskId, boolean allowConflict) {
        Optional<TaskModel> copyOpt = prepareCopy(sourceTaskId);
        if (copyOpt.isEmpty()) {
            return SaveResult.error("Source task not found.");
        }
        TaskModel copy = copyOpt.get();
        List<TaskModel> conflicts = findConflicts(copy.getId(), copy.getDayOfWeek(), copy.getTimeOfTask());
        if (!conflicts.isEmpty() && !allowConflict) {
            return SaveResult.conflict(copy, conflicts);
        }

        tasks.add(copy);
        saveAll();
        return SaveResult.success(copy);
    }

    public boolean deleteTask(String taskId) {
        boolean removed = tasks.removeIf(t -> t.getId().equals(taskId));
        if (removed) {
            saveAll();
        }
        return removed;
    }

    public void saveAll() {
        repository.saveAll(new ArrayList<>(tasks));
    }

    public static String normalizeDay(String dayOfWeek) {
        if (dayOfWeek == null || dayOfWeek.isBlank()) {
            return "";
        }
        String trimmed = dayOfWeek.trim();
        for (String day : DAYS_OF_WEEK) {
            if (day.equalsIgnoreCase(trimmed)) {
                return day;
            }
        }
        return trimmed;
    }

    private static double legacyLayoutX(String dayOfWeek) {
        int index = DAYS_OF_WEEK.indexOf(dayOfWeek);
        if (index < 0) {
            return 25.0;
        }
        return 25.0 + index * 190.0;
    }
}
