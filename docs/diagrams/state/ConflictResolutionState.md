# State Machine Diagram: Scheduling Conflict Detection & Resolution

This diagram models the conflict evaluation and user resolution workflow shared by `ScheduleConflictDetector`, `TaskManager`, `TaskEditor`, and `TaskServiceImpl` during task creation, editing, copying, and drag-and-drop rescheduling.

```mermaid
stateDiagram-v2
    [*] --> Idle

    Idle --> Evaluating : Day or Time edited / Save clicked /\nCopy initiated / Card dropped on day column

    state Evaluating {
        [*] --> CheckDayPresent
        CheckDayPresent --> SkipCheck : dayOfWeek is blank (Unscheduled)
        CheckDayPresent --> ScanOtherTasks : dayOfWeek in Mon..Sun
        ScanOtherTasks --> ScanOtherTasks : Skip task if other.id == excludeTaskId\nCompare normalized clock minutes ("9:50" == "09:50")
    }

    Evaluating --> SlotAvailable : 0 matching other tasks (or Unscheduled)
    Evaluating --> ConflictDetected : 1 or more matching other tasks found

    SlotAvailable --> CommittedClean : Save / Move / Duplicate succeeds\n(persisted to my_tasks.json)
    CommittedClean --> Idle

    state ConflictDetected {
        [*] --> SingleConflict : conflicts.size() == 1
        [*] --> MultipleConflicts : conflicts.size() >= 2
        SingleConflict : Summary names conflicting task, time & day
        MultipleConflicts : Summary lists count & all conflicting task titles
    }

    ConflictDetected --> ModalConflictPrompt : Triggered on Save inside TaskEditor\n(CREATE / EDIT / COPY)
    ConflictDetected --> CopyEditorOpened : Triggered by Copy Task on occupied slot\n(opens TaskEditor in Mode.COPY)
    ConflictDetected --> DragConflictPrompt : Triggered by Drag-and-Drop onto occupied day

    CopyEditorOpened --> Evaluating : User changes Day or Time in Copy modal

    ModalConflictPrompt --> EditorRetained : User chooses "Keep Editing"\n(entered time preserved, never reset)
    ModalConflictPrompt --> CommittedWithConflict : User chooses "Save Anyway"\n(allowConflict = true)
    EditorRetained --> Evaluating : User adjusts Day or Time

    DragConflictPrompt --> MoveAborted : User chooses "Cancel"\n(task stays on original day)
    DragConflictPrompt --> EditorOpenedForTargetDay : User chooses "Adjust Time"\n(opens Edit modal pre-set to targetDay)
    DragConflictPrompt --> CommittedWithConflict : User chooses "Move Anyway"\n(allowConflict = true, warning toast)

    EditorOpenedForTargetDay --> Evaluating : User adjusts time in Edit modal
    CommittedWithConflict --> Idle : Persisted & cards badged with "Time conflict"
    MoveAborted --> Idle
```
