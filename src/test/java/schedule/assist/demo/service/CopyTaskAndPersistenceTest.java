package schedule.assist.demo.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.repository.JsonTaskRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CopyTaskAndPersistenceTest {

    @TempDir
    Path tempDir;

    @Test
    void copyScheduledTaskDetectsConflictAndPreservesAllMetadata() {
        Path dbFile = tempDir.resolve("tasks.json");
        TaskManager manager = new TaskManager(new JsonTaskRepository(dbFile));

        String richNote = "pwn.college: ROP -> Heap\nLập trình: xử lí string";
        TaskManager.SaveResult created = manager.createTask(
                "pwncollege/CyberEdu", "20:00", "Home", richNote, "Tue", false
        );
        assertTrue(created.saved());
        TaskModel original = created.task();

        // Direct duplicate without allowing conflict must report conflict with original (occupied slot)
        TaskManager.SaveResult conflictDup = manager.duplicateTask(original.getId(), false);
        assertFalse(conflictDup.saved(), "Must not silently create an overlapping duplicate");
        assertEquals(1, conflictDup.conflicts().size());
        assertEquals(original.getId(), conflictDup.conflicts().get(0).getId());
        assertNotNull(conflictDup.task());
        assertNotEquals(original.getId(), conflictDup.task().getId(), "Copy must get a brand-new unique ID");
        assertEquals(original.getTitleTask(), conflictDup.task().getTitleTask());
        assertEquals(original.getTimeOfTask(), conflictDup.task().getTimeOfTask());
        assertEquals(original.getPlaceofTask(), conflictDup.task().getPlaceofTask());
        assertEquals(richNote, conflictDup.task().getNoteOfTask());
        assertEquals("Tue", conflictDup.task().getDayOfWeek());

        // User reschedules the copy to Thu at 20:00 and saves
        TaskModel prepared = conflictDup.task();
        TaskManager.SaveResult savedCopy = manager.createTask(
                prepared.getTitleTask(),
                prepared.getTimeOfTask(),
                prepared.getPlaceofTask(),
                prepared.getNoteOfTask(),
                "Thu",
                false
        );
        assertTrue(savedCopy.saved());
        TaskModel copy = savedCopy.task();
        assertNotEquals(original.getId(), copy.getId());
        assertEquals(2, manager.getAll().size());

        // Edit original -> copy stays intact
        assertTrue(manager.updateTask(original.getId(), "Updated Original", "20:00", "GĐ4", "New note", "Tue", false).saved());
        TaskModel copyAfterOrigEdit = manager.findById(copy.getId()).orElseThrow();
        assertEquals("pwncollege/CyberEdu", copyAfterOrigEdit.getTitleTask());
        assertEquals("Home", copyAfterOrigEdit.getPlaceofTask());
        assertEquals(richNote, copyAfterOrigEdit.getNoteOfTask());

        // Edit copy -> original stays intact
        assertTrue(manager.updateTask(copy.getId(), "Edited Copy", "21:00", "Home", "Copy note", "Thu", false).saved());
        TaskModel origAfterCopyEdit = manager.findById(original.getId()).orElseThrow();
        assertEquals("Updated Original", origAfterCopyEdit.getTitleTask());
        assertEquals("20:00", origAfterCopyEdit.getTimeOfTask());

        // Reload from disk -> both persist accurately with UTF-8 Vietnamese preserved
        TaskManager reloaded = new TaskManager(new JsonTaskRepository(dbFile));
        reloaded.loadAll();
        assertEquals(2, reloaded.getAll().size());
        assertEquals("Updated Original", reloaded.findById(original.getId()).orElseThrow().getTitleTask());
        assertEquals("Edited Copy", reloaded.findById(copy.getId()).orElseThrow().getTitleTask());

        // Delete copy -> original remains intact after reload
        assertTrue(reloaded.deleteTask(copy.getId()));
        TaskManager reloadedAfterDelete = new TaskManager(new JsonTaskRepository(dbFile));
        reloadedAfterDelete.loadAll();
        assertEquals(1, reloadedAfterDelete.getAll().size());
        assertEquals(original.getId(), reloadedAfterDelete.getAll().get(0).getId());
    }

    @Test
    void copyUnscheduledTaskSucceedsImmediatelyWithUniqueId() {
        Path dbFile = tempDir.resolve("unscheduled.json");
        TaskManager manager = new TaskManager(new JsonTaskRepository(dbFile));

        TaskManager.SaveResult created = manager.createTask("Backlog Item", "10:00", "Home", "Optional details", "", false);
        assertTrue(created.saved());

        TaskManager.SaveResult dup = manager.duplicateTask(created.task().getId(), false);
        assertTrue(dup.saved());
        assertNotEquals(created.task().getId(), dup.task().getId());
        assertEquals("Backlog Item", dup.task().getTitleTask());
        assertEquals("Optional details", dup.task().getNoteOfTask());
        assertEquals(2, manager.getUnscheduledTasks().size());
    }

    @Test
    void existingRealUserDataDeserializesCompletelyWithoutLoss() {
        Path realTasksJson = Path.of("my_tasks.json");
        assertTrue(Files.exists(realTasksJson), "Real my_tasks.json must exist in demo directory");

        TaskManager readOnlyManager = new TaskManager(new JsonTaskRepository(realTasksJson));
        List<TaskModel> loaded = readOnlyManager.loadAll();

        assertEquals(19, loaded.size(), "All 19 existing user tasks must be preserved");
        Set<String> uniqueIds = new HashSet<>();
        for (TaskModel task : loaded) {
            assertNotNull(task.getId());
            assertFalse(task.getId().isBlank());
            assertTrue(uniqueIds.add(task.getId()), "Every loaded legacy task must get a distinct ID");
            assertFalse(task.getTitleTask().isBlank());
            assertFalse(task.getTimeOfTask().isBlank());
        }

        // Verify Vietnamese UTF-8 strings preserved verbatim
        assertTrue(loaded.stream().anyMatch(t -> "Thực hành HĐH".equals(t.getTitleTask()) && "GĐ4".equals(t.getPlaceofTask())));
        assertTrue(loaded.stream().anyMatch(t -> "Tư tưởng HCM".equals(t.getTitleTask())));
        assertTrue(loaded.stream().anyMatch(t -> "Mạng không dây".equals(t.getTitleTask())));
        assertTrue(loaded.stream().anyMatch(t -> "An toàn và ANM".equals(t.getTitleTask())));
    }
}
