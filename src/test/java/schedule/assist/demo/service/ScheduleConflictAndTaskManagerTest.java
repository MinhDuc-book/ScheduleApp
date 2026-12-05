package schedule.assist.demo.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schedule.assist.demo.model.TaskModel;
import schedule.assist.demo.repository.TaskRepository;
import schedule.assist.demo.util.TimeUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleConflictAndTaskManagerTest {

    private InMemoryTaskRepository repo;
    private TaskManager manager;

    static class InMemoryTaskRepository implements TaskRepository {
        List<TaskModel> storage = new ArrayList<>();

        @Override
        public List<TaskModel> loadAll() {
            return new ArrayList<>(storage);
        }

        @Override
        public void saveAll(List<TaskModel> tasks) {
            storage = new ArrayList<>(tasks);
        }
    }

    @BeforeEach
    void setUp() {
        repo = new InMemoryTaskRepository();
        repo.storage.add(new TaskModel("OS", "9:50", "GĐ4", "Note", "Mon", 25, 203));
        repo.storage.add(new TaskModel("Thực hành HĐH", "13:30", "GĐ4", "Bring laptop", "Mon", 25, 350));
        repo.storage.add(new TaskModel("An toàn và ANM", "13:30", "GĐ4", "Note", "Fri", 785, 350));
        manager = new TaskManager(repo);
        manager.loadAll();
    }

    @Test
    void editTaskWithoutChangingTimeNeverConflictsWithItself() {
        TaskModel os = manager.getTasksForDay("Mon").get(0);
        assertEquals("OS", os.getTitleTask());

        List<TaskModel> conflicts = manager.findConflicts(os.getId(), "Mon", "9:50");
        assertTrue(conflicts.isEmpty(), "A task must never conflict with itself");

        TaskManager.SaveResult res = manager.updateTask(
                os.getId(), "Operating Systems", "9:50", "GĐ4", "Updated note", "Mon", false
        );
        assertTrue(res.saved());
        assertTrue(res.conflicts().isEmpty());
        assertEquals("Operating Systems", manager.findById(os.getId()).orElseThrow().getTitleTask());
    }

    @Test
    void editTaskToAvailableSlotSucceeds() {
        TaskModel os = manager.getTasksForDay("Mon").get(0);

        TaskManager.SaveResult res = manager.updateTask(
                os.getId(), "OS", "11:00", "GĐ4", "Note", "Mon", false
        );
        assertTrue(res.saved());
        assertEquals("11:00", manager.findById(os.getId()).orElseThrow().getTimeOfTask());
    }

    @Test
    void editTaskToOccupiedTimeSlotDetectsConflictAndPreservesOriginalUntilConfirmed() {
        TaskModel os = manager.getTasksForDay("Mon").get(0);
        TaskModel lab = manager.getTasksForDay("Mon").get(1);
        assertEquals("13:30", lab.getTimeOfTask());

        // Attempt to move OS to 13:30 on Mon without allowConflict
        TaskManager.SaveResult res = manager.updateTask(
                os.getId(), "OS", "13:30", "GĐ4", "Note", "Mon", false
        );
        assertFalse(res.saved());
        assertEquals(1, res.conflicts().size());
        assertEquals(lab.getId(), res.conflicts().get(0).getId());

        // Original task must remain uncorrupted
        assertEquals("9:50", manager.findById(os.getId()).orElseThrow().getTimeOfTask());

        // Confirmed save proceeds cleanly
        TaskManager.SaveResult confirmed = manager.updateTask(
                os.getId(), "OS", "13:30", "GĐ4", "Note", "Mon", true
        );
        assertTrue(confirmed.saved());
        assertTrue(manager.hasConflict(manager.findById(os.getId()).orElseThrow()));
    }

    @Test
    void leadingZeroTimeFormatsAreTreatedAsSameSlot() {
        TaskModel lab = manager.getTasksForDay("Mon").get(1);
        assertTrue(TimeUtils.isSameTimeSlot("9:50", "09:50"));

        // OS is at "9:50" on Mon; editing lab to "09:50" on Mon must conflict with OS
        TaskManager.SaveResult res = manager.updateTask(
                lab.getId(), lab.getTitleTask(), "09:50", lab.getPlaceofTask(), lab.getNoteOfTask(), "Mon", false
        );
        assertFalse(res.saved());
        assertEquals(1, res.conflicts().size());
        assertEquals("OS", res.conflicts().get(0).getTitleTask());
    }

    @Test
    void editTaskWithMultipleConflictsReportsAllConflictingTasks() {
        // Add a second task at Mon 13:30 (with allowConflict = true)
        TaskManager.SaveResult extra = manager.createTask("Seminar", "13:30", "GĐ3", "", "Mon", true);
        assertTrue(extra.saved());

        // Now move OS (Mon 9:50) -> Mon 13:30: should conflict with BOTH "Thực hành HĐH" and "Seminar"
        TaskModel os = manager.getTasksForDay("Mon").get(0);
        TaskManager.SaveResult res = manager.updateTask(
                os.getId(), "OS", "13:30", "GĐ4", "Note", "Mon", false
        );
        assertFalse(res.saved());
        assertEquals(2, res.conflicts().size());

        String summary = ScheduleConflictDetector.formatConflictSummary("OS", "13:30", "Mon", res.conflicts());
        assertTrue(summary.contains("Thực hành HĐH"));
        assertTrue(summary.contains("Seminar"));
        assertTrue(summary.contains("2 tasks"));
    }

    @Test
    void createNewTaskWithConflictingTimeTriggersConflict() {
        TaskManager.SaveResult res = manager.createTask("New Meeting", "13:30", "Home", "", "Fri", false);
        assertFalse(res.saved());
        assertEquals(1, res.conflicts().size());
        assertEquals("An toàn và ANM", res.conflicts().get(0).getTitleTask());
        assertEquals(3, manager.getAll().size(), "Failed conflicting create must not insert ghost task");
    }

    @Test
    void dragMoveToSameDayNeverConflictsAndOccupiedDayWarns() {
        TaskModel os = manager.getTasksForDay("Mon").get(0);
        TaskModel lab = manager.getTasksForDay("Mon").get(1);

        // Same day move: no self-conflict
        assertTrue(manager.moveTaskToDay(os.getId(), "Mon", false).saved());

        // Move Mon 13:30 lab -> Fri (where An toàn và ANM occupies 13:30): conflict!
        TaskManager.SaveResult moveConflict = manager.moveTaskToDay(lab.getId(), "Fri", false);
        assertFalse(moveConflict.saved());
        assertEquals(1, moveConflict.conflicts().size());
        assertEquals("Mon", manager.findById(lab.getId()).orElseThrow().getDayOfWeek());

        // Move Mon 13:30 lab -> Tue (free): succeeds!
        TaskManager.SaveResult moveFree = manager.moveTaskToDay(lab.getId(), "Tue", false);
        assertTrue(moveFree.saved());
        assertEquals("Tue", manager.findById(lab.getId()).orElseThrow().getDayOfWeek());
    }
}
