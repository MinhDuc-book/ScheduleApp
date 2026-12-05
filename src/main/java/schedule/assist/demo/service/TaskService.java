package schedule.assist.demo.service;

import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.ui.Task;

import java.util.List;

public interface TaskService {
    Task createTask();
    void openCreateDialog(String defaultDay);
    void openCreateDialog(String defaultDay, String defaultTime);
    void openEditDialog(TaskModel model);
    void copyTask(TaskModel source);
    void moveTaskToDay(String taskId, String targetDay);
    void loadTask(TaskModel model);
    void deleteTask(Task task);
    void deleteTaskById(String taskId);
    void saveAll();
    List<Task> getAll();
    TaskManager getTaskManager();
    void setFilter(String searchQuery, String placeFilter);
    void refreshUI(String highlightTaskId);
}
