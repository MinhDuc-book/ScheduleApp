# State Machine Diagram: TaskEditor Modal Lifecycle

This state machine models the lifecycle of `TaskEditor` and the single-modal guard (`editorOpen`) inside `TaskServiceImpl`, capturing all three editor modes (`CREATE`, `EDIT`, `COPY`), live inline validation and conflict banners, non-destructive conflict confirmation, and clean modal handoff from `EDIT` to `COPY`.

```mermaid
stateDiagram-v2
    [*] --> Closed

    Closed --> Opening : openCreateDialog() / openEditDialog() / copyTask(conflict)\n[guard: editorOpen == false]
    Closed --> Closed : Modal request ignored\n[guard: editorOpen == true]

    state Opening {
        [*] --> ModeSelected
        ModeSelected --> FadeIn : FadeTransition 150ms (opacity 0 -> 1)\nInitial refreshConflictBanner()
    }

    Opening --> ActiveEditing : Fade-in started & field focused\n(titleField in CREATE/EDIT, timeField in COPY)

    state ActiveEditing {
        [*] --> CleanForm
        CleanForm --> ValidationError : Submit with blank title or invalid HH:mm time\n(inline red errorBanner shown)
        ValidationError --> CleanForm : User edits title, day, or time\n(clearError)

        CleanForm --> LiveConflictWarning : Day/Time matches another task\n(amber conflictBanner shown; own ID excluded in EDIT)
        LiveConflictWarning --> CleanForm : User selects free Day pill or non-conflicting Time
        LiveConflictWarning --> ValidationError : Submit with blank title or invalid HH:mm time
    }

    ActiveEditing --> ConfirmingConflict : Submit valid form while LiveConflictWarning active\n(Warning Alert shown)
    ConfirmingConflict --> ActiveEditing : User clicks "Keep Editing" or closes Alert\n(input preserved, timeField focused)
    ConfirmingConflict --> ClosingAndSaving : User clicks "Save Anyway"\n(allowConflict = true)

    ActiveEditing --> ClosingAndSaving : Submit valid form with no conflicts\n(allowConflict = false)
    ActiveEditing --> ClosingCancelled : Click Cancel / Close (✕) / Backdrop / Press Esc
    ActiveEditing --> ClosingForDelete : [Mode.EDIT] Click DeleteTaskButton
    ActiveEditing --> ClosingForCopyHandoff : [Mode.EDIT] Click "Copy Task"\n(transitionToCopy = true)

    ClosingAndSaving --> Closed : Fade-out 120ms, overlay removed,\nonSave() persists & refreshes UI, editorOpen = false
    ClosingCancelled --> Closed : Fade-out 120ms, overlay removed,\nno mutation, editorOpen = false
    ClosingForDelete --> Closed : Fade-out 120ms, overlay removed,\ndeleteTaskById() runs, editorOpen = false
    ClosingForCopyHandoff --> Opening : Fade-out 120ms, editorOpen = false,\nPlatform.runLater -> copyTask(live) opens Mode.COPY
```
