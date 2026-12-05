# Sequence Diagram: Drag-and-Drop Rescheduling & Unscheduling

This diagram traces native JavaFX `Dragboard` drag-and-drop from a `Task` card onto either a target day column (`Mon` – `Sun`) in `Week` or the `Unscheduled Tasks` drop zone in `HelloApplication`'s sidebar, including the three-way conflict resolution flow (`Adjust Time`, `Move Anyway`, `Cancel`).

```mermaid
sequenceDiagram
    actor User
    participant Card as Task (Drag Source)
    participant Target as Drop Target (Week Day Pane / Sidebar Unscheduled)
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Detector as ScheduleConflictDetector
    participant Repo as JsonTaskRepository
    participant Editor as TaskEditor (EDIT)
    participant Week as Week
    participant App as HelloApplication

    User->>Card: Press & drag Task card
    Card->>Card: startDragAndDrop(TransferMode.MOVE)
    Card->>Card: Put taskId under Task.TASK_ID_FORMAT & set snapshot DragView
    Card->>Card: setOpacity(0.5)

    User->>Target: Drag over target column / unscheduled zone
    Target->>Target: Accept TransferMode.MOVE & apply drop-target highlight

    User->>Target: Drop Task card
    Target->>Target: Extract draggedTaskId & remove highlight
    Target->>Service: moveTaskToDay(draggedTaskId, targetDay)
    Card->>Card: onDragDone -> setOpacity(1.0)

    Service->>Manager: findById(taskId)
    Manager-->>Service: existing TaskModel

    alt targetDay equals existing.getDayOfWeek()
        Service-->>Target: Return immediately (no-op, no self-conflict)
    else Moving to a different day (or unscheduling "")
        Service->>Manager: moveTaskToDay(taskId, cleanDay, allowConflict=false)
        Manager->>Detector: findConflicts(existing.getId(), cleanDay, time, tasks)
        Detector-->>Manager: List<TaskModel> conflicts

        alt No conflicts (free slot or unscheduled "")
            Manager->>Manager: existing.setDayOfWeek(cleanDay) & update legacyLayoutX
            Manager->>Repo: saveAll(tasks)
            Manager-->>Service: SaveResult.success(existing)
            Service->>Service: refreshUI(taskId)
            Service->>Week: renderTasks(cardsByDay, taskId, hasFilter)
            Service->>App: refreshSidebar() & showToast("Moved \"<title>\" to <day>", false)
        else Conflict detected on targetDay
            Manager-->>Service: SaveResult.conflict(existing, conflicts)
            Note over Manager: Original TaskModel remains unchanged on its source day
            Service-->>User: Show Warning Alert (Adjust Time / Move Anyway / Cancel)

            alt User selects Cancel (or closes dialog)
                Service-->>User: Abort move (card stays on original day)
            else User selects Adjust Time
                Service->>Editor: openEditDialogWithOverrideDay(existing, cleanDay)
                Editor-->>User: Open Edit modal pre-set to cleanDay with live Conflict Banner
            else User selects Move Anyway
                Service->>Manager: moveTaskToDay(taskId, cleanDay, allowConflict=true)
                Manager->>Manager: existing.setDayOfWeek(cleanDay) & saveAll()
                Manager->>Repo: saveAll(tasks)
                Manager-->>Service: SaveResult.success(existing)
                Service->>Service: refreshUI(taskId)
                Service->>Week: renderTasks(cardsByDay, taskId, hasFilter)
                Note over Week: Overlapping cards render side-by-side in shared slot
                Service->>App: refreshSidebar() & showToast("Moved \"<title>\" to <day> (time conflict)", true)
            end
        end
    end
```
