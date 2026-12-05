package schedule.assist.demo.repository;

import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.util.DataManager;

import java.nio.file.Path;
import java.util.List;

public class JsonTaskRepository implements TaskRepository {

    private final Path filePath;

    public JsonTaskRepository() {
        this.filePath = null;
    }

    public JsonTaskRepository(Path filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<TaskModel> loadAll() {
        return filePath == null ? DataManager.loadTasks() : DataManager.loadTasks(filePath);
    }

    @Override
    public void saveAll(List<TaskModel> tasks) {
        if (filePath == null) {
            DataManager.saveTasks(tasks);
        } else {
            DataManager.saveTasks(tasks, filePath);
        }
    }
}
