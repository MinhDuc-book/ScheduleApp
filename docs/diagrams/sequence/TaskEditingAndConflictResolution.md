# Sequence Diagram: Task Editing & Conflict Resolution

This diagram illustrates the editing workflow from all four entry points, highlighting how `TaskEditor` explicitly passes `excludeTaskId = live.getId()` so a task never conflicts with itself, keeps the editor stable on genuine conflicts without resetting user input, and supports transitioning directly from Edit mode into Delete or Copy Task.

```mermaid
sequenceDiagram
    actor User
    participant Entry as UI Entry (Task Card / ContextMenu / Sidebar Agenda)
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Editor as TaskEditor (EDIT)
    participant Detector as ScheduleConflictDetector
    participant Repo as JsonTaskRepository
    participant Week as Week
    participant App as HelloApplication

    User->>Entry: Double-click card / Click Edit icon / ContextMenu Edit / Click Agenda row
    Entry->>Service: openEditDialog(model)
    Service->>Manager: findById(model.getId())
    Manager-->>Service: Optional<TaskModel> live
    Service->>Service: editorOpen = true
    Service->>Editor: new TaskEditor(Mode.EDIT, live, excludeTaskId=live.getId()) & show()
    Editor-->>User: Display modal pre-populated with live task fields

    loop Live Conflict Check on Day or Time Change
        User->>Editor: Modify Title / Day / Time / Place / Note
        Editor->>Manager: findConflicts(live.getId(), selectedDay, enteredTime)
        Manager->>Detector: findConflicts(excludeTaskId, day, time, tasks)
        Note over Detector: Skips any task where other.getId().equals(excludeTaskId)\nCompares TimeUtils.isSameTimeSlot() ("9:50" == "09:50")
        Detector-->>Editor: List<TaskModel> conflicts (0, 1, or many)
        alt conflicts not empty
            Editor-->>User: Show inline Conflict Banner listing all conflicting tasks
        else conflicts empty (including unchanged time)
            Editor-->>User: Hide Conflict Banner
        end
    end

    alt User clicks Delete inside Edit modal
        User->>Editor: Click DeleteTaskButton
        Editor->>Editor: closeModal()
        Editor->>Service: onDelete -> deleteTaskById(live.getId())
    else User clicks Copy Task inside Edit modal
        User->>Editor: Click "Copy Task"
        Editor->>Service: transitionToCopy = true
        Editor->>Editor: closeModal()
        Editor->>Service: onClosed -> editorOpen = false & Platform.runLater(copyTask(live))
    else User cancels (Cancel / Backdrop / Esc)
        User->>Editor: Cancel
        Editor->>Editor: closeModal() (original TaskModel untouched)
    else User clicks "Save Changes"
        User->>Editor: Submit edit
        Editor->>Editor: Validate title & TimeUtils.isValidTime(time)
        alt Invalid input
            Editor-->>User: Show inline Error Banner (keep modal open)
        else Valid input
            Editor->>Manager: findConflicts(live.getId(), day, time)
            Manager-->>Editor: conflicts
            alt Genuine conflict with other task(s)
                Editor-->>User: Show Warning Alert (Keep Editing / Save Anyway)
                alt User selects Keep Editing
                    Editor-->>User: Remain in modal, keep user's entered time, focus timeField
                else User selects Save Anyway
                    Editor->>Editor: closeModal()
                    Editor->>Service: onSave(EditorSubmission(..., allowConflict=true))
                end
            else No conflict
                Editor->>Editor: closeModal()
                Editor->>Service: onSave(EditorSubmission(..., allowConflict=false))
            end

            opt Save confirmed
                Service->>Manager: updateTask(live.getId(), title, time, place, note, day, allowConflict)
                Manager->>Manager: Mutate existing TaskModel in-place (preserves UUID)
                Manager->>Repo: saveAll(tasks)
                Manager-->>Service: SaveResult.success(live)
                Service->>Service: refreshUI(live.getId())
                Service->>Week: renderTasks(cardsByDay, live.getId(), hasFilter)
                Service->>App: refreshSidebar() & showToast("Updated \"<title>\"", false)
            end
        end
    end
```
