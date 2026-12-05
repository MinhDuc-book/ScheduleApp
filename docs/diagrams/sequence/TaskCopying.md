# Sequence Diagram: Task Copying (Duplication)

This diagram details the **Copy Task** feature across its three entry points (card Copy icon, context menu, and Edit modal footer), showing independent UUID generation via `TaskModel.copyWithNewId()` and the branching behavior between conflict-free duplication (unscheduled tasks) and conflict-aware duplication (scheduled tasks whose inherited slot is occupied).

```mermaid
sequenceDiagram
    actor User
    participant Entry as UI Entry (Task Copy Icon / ContextMenu / Edit Modal)
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Model as TaskModel
    participant Detector as ScheduleConflictDetector
    participant Editor as TaskEditor (COPY)
    participant Repo as JsonTaskRepository
    participant Week as Week
    participant App as HelloApplication

    User->>Entry: Activate "Copy Task"
    Entry->>Service: copyTask(source)
    Service->>Manager: prepareCopy(source.getId())
    Manager->>Model: source.copyWithNewId()
    Model-->>Manager: preparedCopy (brand-new UUID, all fields cloned)
    Manager-->>Service: Optional<TaskModel> preparedCopy

    Service->>Manager: findConflicts(preparedCopy.getId(), day, time)
    Manager->>Detector: findConflicts(newId, day, time, tasks)
    Detector-->>Service: List<TaskModel> conflicts

    alt No conflicts (e.g., source task is Unscheduled)
        Service->>Manager: duplicateTask(source.getId(), false)
        Manager->>Manager: Create new independent copy & append to tasks
        Manager->>Repo: saveAll(tasks) (atomic UTF-8 JSON write)
        Manager-->>Service: SaveResult.success(copy)
        Service->>Service: refreshUI(copy.getId())
        Service->>Week: renderTasks(cardsByDay, copy.getId(), hasFilter)
        Service->>App: refreshSidebar() & showToast("Copied \"<title>\" as a new task", false)
    else Slot occupied (conflicts with original or other tasks)
        Service->>Service: editorOpen = true
        Service->>Editor: new TaskEditor(Mode.COPY, preparedCopy, excludeTaskId=null) & show()
        Editor->>Editor: refreshConflictBanner() & focus/select timeField
        Editor-->>User: Show Copy Task modal with inherited fields & live Conflict Banner

        Note over User,Editor: User may click another Day pill or change Time (banner clears live)

        alt User cancels (Cancel / Backdrop / Esc)
            User->>Editor: Cancel
            Editor->>Editor: closeModal() (original task untouched, no copy created)
        else User clicks "Save Copy"
            User->>Editor: Submit copy
            Editor->>Editor: Validate title & time, check conflicts(null, day, time)
            opt Still conflicting
                Editor-->>User: Show Conflict Confirmation Alert (Keep Editing / Save Anyway)
            end
            opt Confirmed or conflict resolved
                Editor->>Editor: closeModal()
                Editor->>Service: onSave(EditorSubmission)
                Service->>Manager: createTask(title, time, place, note, day, allowConflict)
                Manager->>Manager: Insert independent TaskModel with new UUID
                Manager->>Repo: saveAll(tasks)
                Manager-->>Service: SaveResult.success(savedCopy)
                Service->>Service: refreshUI(savedCopy.getId())
                Service->>Week: renderTasks(cardsByDay, savedCopy.getId(), hasFilter)
                Week->>Week: scrollToAndHighlightTask(savedCopy.getId()) -> flashHighlight()
                Service->>App: refreshSidebar() & showToast("Copied \"<title>\" to <slot>", false)
            end
        end
    end
```
