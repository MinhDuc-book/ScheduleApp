package schedule.assist.demo.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import schedule.assist.demo.model.TaskModel;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class DataManager {
    private static final String FILE_NAME = "my_tasks.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Resolves the active my_tasks.json path smartly across working directories
     * (e.g., running from repo root "ScheduleAssistant", module dir "demo", or packaged app/target).
     */
    public static Path resolveDefaultPath() {
        Path direct = Path.of(FILE_NAME).toAbsolutePath().normalize();
        if (hasNonEmptyTaskData(direct)) {
            return direct;
        }

        Path demoSubdir = Path.of("demo", FILE_NAME).toAbsolutePath().normalize();
        if (hasNonEmptyTaskData(demoSubdir)) {
            return demoSubdir;
        }

        // Fallback: check relative to compiled classes / JAR location (e.g. target/ or app/)
        try {
            Path codeLocation = Path.of(DataManager.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path baseDir = Files.isDirectory(codeLocation) ? codeLocation : codeLocation.getParent();
            if (baseDir != null) {
                Path parent = baseDir.getParent();
                if (parent != null) {
                    Path siblingInParent = parent.resolve(FILE_NAME).normalize();
                    if (hasNonEmptyTaskData(siblingInParent)) {
                        return siblingInParent;
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall through to default path
        }

        return direct;
    }

    private static boolean hasNonEmptyTaskData(Path path) {
        if (path == null || !Files.exists(path)) {
            return false;
        }
        try {
            if (Files.size(path) == 0) {
                return false;
            }
            String content = Files.readString(path, StandardCharsets.UTF_8).trim();
            return !content.isEmpty() && !content.equals("[]");
        } catch (IOException e) {
            return false;
        }
    }

    public static void saveTasks(List<TaskModel> taskList) {
        saveTasks(taskList, resolveDefaultPath());
    }

    public static void saveTasks(List<TaskModel> taskList, Path path) {
        try {
            Path absPath = path.toAbsolutePath();
            Path parent = absPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = absPath.resolveSibling(absPath.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                gson.toJson(taskList, writer);
            }
            try {
                Files.move(tempFile, absPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                Files.move(tempFile, absPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<TaskModel> loadTasks() {
        return loadTasks(resolveDefaultPath());
    }

    public static List<TaskModel> loadTasks(Path path) {
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try {
            if (Files.size(path) == 0) {
                return new ArrayList<>();
            }
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Type listType = new TypeToken<ArrayList<TaskModel>>() {}.getType();
            List<TaskModel> result = gson.fromJson(reader, listType);
            if (result == null) {
                return new ArrayList<>();
            }
            for (TaskModel model : result) {
                if (model != null) {
                    model.getId(); // Ensure backward-compatible UUID generation on load
                }
            }
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
}