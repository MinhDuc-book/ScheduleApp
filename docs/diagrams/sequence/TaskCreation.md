# Sequence Diagram: Task Creation

This diagram traces all four entry points for creating a task (`+ New Task`, `Ctrl+N`, day header `+`, and double-clicking an empty time slot on the `07:00 – 20:00` grid), including input validation, live and save-time conflict checking, atomic persistence, card highlight scrolling, and toast feedback.

```mermaid
sequenceDiagram
    actor User
    participant UI as Trigger UI (AddTaskButton / HelloApplication / Week)
    participant Service as TaskServiceImpl
    participant Editor as TaskEditor (CREATE)
    participant Manager as TaskManager
    participant Detector as ScheduleConflictDetector
    participant Repo as JsonTaskRepository
    participant Week as Week
    participant App as HelloApplication

    alt Click "+ New Task" or press Ctrl+N
        User->>UI: Click button / Press Ctrl+N
        UI->>Service: openCreateDialog(todayName)
    else Click "+" on a Day Header
        User->>UI: Click day "+" button
        UI->>Service: openCreateDialog(dayName)
    else Double-click empty time slot on grid
        User->>UI: Double-click Pane at Y
        UI->>UI: yToSnappedTime(Y) (nearest 30 min in 07:00-20:00)
        UI->>Service: openCreateDialog(dayName, snappedTime)
    end

    alt Editor already open (editorOpen == true)
        Service-->>UI: Return early (prevent stacked modals)
    else No modal open
        Service->>Service: editorOpen = true
        Service->>Editor: new TaskEditor(Mode.CREATE, template, ...) & show()
        Editor-->>User: Display centered modal (fade-in 150ms)

        loop While User edits Day or Time
            User->>Editor: Select Day pill / Type Time / Click quick chip
            Editor->>Manager: findConflicts(null, selectedDay, enteredTime)
            Manager->>Detector: findConflicts(null, day, time, tasks)
            Detector-->>Editor: List<TaskModel> conflicts
            alt conflicts not empty
                Editor-->>User: Show live amber Conflict Banner & amber time border
            else No conflicts
                Editor-->>User: Hide Conflict Banner
            end
        end

        alt User cancels (Cancel / Backdrop / Esc)
            User->>Editor: Cancel action
            Editor->>Editor: closeModal() (fade-out 120ms)
            Editor->>Service: onClosed -> editorOpen = false
        else User clicks "Create Task" (or Enter / Ctrl+Enter)
            User->>Editor: Submit form
            Editor->>Editor: Validate title non-blank & TimeUtils.isValidTime(time)
            alt Validation fails
                Editor-->>User: Show inline red Error Banner & focus invalid field
            else Valid input
                Editor->>Manager: findConflicts(null, day, time)
                Manager-->>Editor: conflicts
                alt Conflicts exist
                    Editor-->>User: Show Conflict Confirmation Alert (Keep Editing / Save Anyway)
                    alt User chooses Keep Editing
                        Editor-->>User: Keep modal open, preserve entered time, focus timeField
                    else User chooses Save Anyway
                        Editor->>Editor: closeModal()
                        Editor->>Service: onSave(EditorSubmission(..., allowConflict=true))
                    end
                else No conflicts
                    Editor->>Editor: closeModal()
                    Editor->>Service: onSave(EditorSubmission(..., allowConflict=false))
                end

                opt Submission accepted
                    Service->>Manager: createTask(title, time, place, note, day, allowConflict)
                    Manager->>Manager: Create TaskModel (new UUID) & add to tasks
                    Manager->>Repo: saveAll(tasks) (atomic UTF-8 JSON write)
                    Manager-->>Service: SaveResult.success(newTask)
                    Service->>Service: refreshUI(newTask.getId())
                    Service->>Week: renderTasks(cardsByDay, newTaskId, hasFilter)
                    Week->>Week: scrollToAndHighlightTask(newTaskId) -> flashHighlight()
                    Service->>App: onDataChanged -> refreshSidebar()
                    Service->>App: onToast("Created \"<title>\" (...)", false)
                end
            end
        end
    end
```
