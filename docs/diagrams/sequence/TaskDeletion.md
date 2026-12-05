# Sequence Diagram: Task Deletion

This diagram traces task deletion across all three user entry points (card Trash icon, card right-click context menu, and `DeleteTaskButton` inside the Edit modal), showing removal from `TaskManager`, immediate JSON persistence, board and sidebar refresh (including clearing any resolved conflicts on remaining tasks), and toast confirmation.

```mermaid
sequenceDiagram
    actor User
    participant Entry as UI Entry (Task Trash Icon / ContextMenu / TaskEditor)
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Repo as JsonTaskRepository
    participant DM as DataManager
    participant Week as Week
    participant App as HelloApplication

    alt Click Trash icon or Right-Click -> Delete Task
        User->>Entry: Trigger Delete on Task card
        Entry->>Service: deleteTaskById(model.getId())
    else Click DeleteTaskButton inside TaskEditor (EDIT)
        User->>Entry: Click "Delete" button
        Entry->>Entry: closeModal() (fade-out 120ms)
        Entry->>Service: onDelete -> deleteTaskById(live.getId())
    end

    Service->>Manager: findById(taskId)
    alt Task not found
        Manager-->>Service: Optional.empty()
        Service-->>Entry: Return (no-op)
    else Task exists
        Manager-->>Service: Optional<TaskModel> existing
        Service->>Manager: deleteTask(taskId)
        Manager->>Manager: tasks.removeIf(t -> t.getId().equals(taskId))
        Manager->>Manager: saveAll()
        Manager->>Repo: saveAll(tasks)
        Repo->>DM: saveTasks(tasks) (atomic UTF-8 JSON write)
        Manager-->>Service: true (removed)

        Service->>Service: refreshUI(null)
        Note over Service: Re-evaluates hasConflict() for all remaining tasks\n(any previously conflicting sibling clears its warning badge)
        Service->>Week: renderTasks(cardsByDay, null, hasFilter)
        Week->>Week: layoutAllTimelines() (reclaims side-by-side lanes if any)
        Service->>App: onDataChanged -> refreshSidebar()
        Service->>App: onToast("Deleted \"<title>\"", false)
    end
```
