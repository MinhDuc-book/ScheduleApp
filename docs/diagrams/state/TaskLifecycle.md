# State Machine Diagram: Task Lifecycle

This state machine models the verified lifecycle of a task (`TaskModel` + `Task` UI card) from creation, duplication, or JSON load through scheduling, conflict states, drag-and-drop, visual highlight, and permanent deletion.

> **Source Scope Note:** Schedule Assistant does not implement a completion checkbox or reminder state; every state below corresponds directly to fields and CSS/UI states verified in `TaskModel`, `TaskManager`, `Task`, and `Week`.

```mermaid
stateDiagram-v2
    [*] --> Unscheduled : Loaded from JSON or created/copied\nwith blank dayOfWeek ("")
    [*] --> ScheduledClean : Loaded from JSON or created/copied\non free Mon-Sun slot
    [*] --> ScheduledConflicted : Loaded from JSON or saved with\nallowConflict=true on occupied slot

    state Unscheduled {
        [*] --> InSidebarUnscheduled
        InSidebarUnscheduled : Rendered in Sidebar "UNSCHEDULED TASKS"
        InSidebarUnscheduled : Excluded from day-slot conflict checks
    }

    state ScheduledClean {
        [*] --> PlacedOnTimeGrid
        PlacedOnTimeGrid : Positioned at timeToY(timeOfTask) on 07:00-20:00 grid
        PlacedOnTimeGrid : Styled as Campus (cyan) or Home (violet)
    }

    state ScheduledConflicted {
        [*] --> PlacedWithConflictBadge
        PlacedWithConflictBadge : Amber border & "Time conflict" badge
        PlacedWithConflictBadge : Side-by-side lane layout if overlapping
    }

    Unscheduled --> ScheduledClean : Edit or drag onto free Mon-Sun slot
    Unscheduled --> ScheduledConflicted : Edit or drag onto occupied slot\n[user confirms Save/Move Anyway]

    ScheduledClean --> Unscheduled : Edit to "Unscheduled" or drag to Unscheduled zone
    ScheduledConflicted --> Unscheduled : Edit to "Unscheduled" or drag to Unscheduled zone

    ScheduledClean --> ScheduledConflicted : Edited/moved to occupied slot [confirmed]\nOR another task saved into same slot
    ScheduledConflicted --> ScheduledClean : Edited/moved to free slot\nOR conflicting sibling edited/deleted

    ScheduledClean --> Highlighted : Created, updated, copied, or moved\n(scrollToAndHighlightTask)
    ScheduledConflicted --> Highlighted : Created, updated, copied, or moved\n(allowConflict=true)
    Highlighted --> ScheduledClean : 1800ms PauseTransition ends [no conflict]
    Highlighted --> ScheduledConflicted : 1800ms PauseTransition ends [has conflict]

    Unscheduled --> BeingDragged : Primary mouse drag detected (opacity 0.5)
    ScheduledClean --> BeingDragged : Primary mouse drag detected (opacity 0.5)
    ScheduledConflicted --> BeingDragged : Primary mouse drag detected (opacity 0.5)
    BeingDragged --> Unscheduled : Dropped on Unscheduled zone or cancelled
    BeingDragged --> ScheduledClean : Dropped on free day or cancelled
    BeingDragged --> ScheduledConflicted : Dropped on occupied day [Move Anyway] or cancelled

    Unscheduled --> Deleted : Delete action (Trash / ContextMenu / Edit Modal)
    ScheduledClean --> Deleted : Delete action (Trash / ContextMenu / Edit Modal)
    ScheduledConflicted --> Deleted : Delete action (Trash / ContextMenu / Edit Modal)
    Deleted --> [*] : Removed from TaskManager & persisted to my_tasks.json
```
