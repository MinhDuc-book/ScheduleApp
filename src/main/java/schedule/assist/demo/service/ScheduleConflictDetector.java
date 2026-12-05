package schedule.assist.demo.service;

import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.util.TimeUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Pure scheduling conflict detection engine.
 * Explicitly distinguishes the task being edited/checked from all other tasks
 * using unique task IDs so a task can never conflict with itself.
 */
public final class ScheduleConflictDetector {

    private ScheduleConflictDetector() {}

    /**
     * Finds all tasks in {@code allTasks} that occupy the same day and time slot
     * as {@code candidate}, strictly excluding {@code candidate} itself (by ID and reference).
     */
    public static List<TaskModel> findConflicts(TaskModel candidate, Collection<TaskModel> allTasks) {
        if (candidate == null || allTasks == null) {
            return List.of();
        }
        return findConflicts(
                candidate.getId(),
                candidate.getDayOfWeek(),
                candidate.getTimeOfTask(),
                allTasks
        );
    }

    /**
     * Finds all tasks occupying the given {@code dayOfWeek} and {@code timeOfTask},
     * excluding the task whose ID equals {@code excludeTaskId} (if non-null/non-blank).
     */
    public static List<TaskModel> findConflicts(
            String excludeTaskId,
            String dayOfWeek,
            String timeOfTask,
            Collection<TaskModel> allTasks
    ) {
        List<TaskModel> conflicts = new ArrayList<>();
        if (allTasks == null || dayOfWeek == null || dayOfWeek.isBlank()
                || timeOfTask == null || timeOfTask.isBlank()) {
            return conflicts;
        }

        String normalizedDay = dayOfWeek.trim();
        for (TaskModel other : allTasks) {
            if (other == null) continue;

            // Never treat a task as conflicting with itself
            if (excludeTaskId != null && !excludeTaskId.isBlank()
                    && excludeTaskId.equals(other.getId())) {
                continue;
            }

            String otherDay = other.getDayOfWeek();
            if (otherDay == null || otherDay.isBlank()) {
                continue;
            }

            if (normalizedDay.equalsIgnoreCase(otherDay.trim())
                    && TimeUtils.isSameTimeSlot(timeOfTask, other.getTimeOfTask())) {
                conflicts.add(other);
            }
        }
        return conflicts;
    }

    /**
     * Checks whether a given task currently has any conflict among all tasks.
     */
    public static boolean hasConflict(TaskModel task, Collection<TaskModel> allTasks) {
        return !findConflicts(task, allTasks).isEmpty();
    }

    /**
     * Formats a clear, understandable conflict warning message for one or multiple conflicts.
     */
    public static String formatConflictSummary(
            String taskTitle,
            String timeOfTask,
            String dayOfWeek,
            List<TaskModel> conflicts
    ) {
        if (conflicts == null || conflicts.isEmpty()) {
            return "";
        }
        String displayTitle = (taskTitle == null || taskTitle.isBlank()) ? "This task" : taskTitle.trim();
        String displayTime = TimeUtils.normalizeDisplay(timeOfTask);
        if (conflicts.size() == 1) {
            TaskModel other = conflicts.get(0);
            return "\"" + displayTitle + "\" conflicts at " + displayTime
                    + " with \"" + other.getTitleTask() + "\" on " + dayOfWeek + ".";
        }
        String others = conflicts.stream()
                .map(t -> "\"" + t.getTitleTask() + "\"")
                .collect(Collectors.joining(", "));
        return "\"" + displayTitle + "\" conflicts at " + displayTime
                + " on " + dayOfWeek + " with " + conflicts.size() + " tasks: " + others + ".";
    }
}
