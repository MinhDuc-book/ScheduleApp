# Architecture & Design Diagrams Index

## 1. Introduction

This page serves as the central navigation hub for all architectural and behavioral diagrams of **Schedule Assistant**. Every diagram is authored in **Mermaid** markdown (`.md`) so it renders natively on GitHub and stays directly aligned with the Java 25 / JavaFX 21 codebase in `src/main/java/schedule/assist/demo/`.

### Notation Used
- **Use Case Diagram** (`flowchart LR`): Actors, system boundary, feature groups, `<<include>>` mandatory dependencies, and `<<extend>>` conditional extensions.
- **Sequence Diagrams** (`sequenceDiagram`): Exact runtime method calls across UI components, services, conflict detection, models, and JSON persistence, including `alt`/`else`, `opt`, and `loop` blocks.
- **State Machine Diagrams** (`stateDiagram-v2`): Meaningful entity, modal, conflict, and responsive layout lifecycles with verified states and transition triggers.
- **Class Diagrams** (`classDiagram`): Verified packages, classes, interfaces, records, enums, fields, methods, inheritance, implementation, composition, aggregation, and dependencies.

---

## 2. Use Case Diagram

| Diagram | Description | File |
| :--- | :--- | :--- |
| **System Use Case Diagram** | Complete map of primary (`User`) and secondary (`Local File System`, `System Clock & Display`) actors and all 14 verified feature areas with `<<include>>` and `<<extend>>` relationships. | [docs/diagrams/UseCase.md](docs/diagrams/UseCase.md) |

---

## 3. Sequence Diagrams

### Application Lifecycle & Persistence
| Diagram | Description | File |
| :--- | :--- | :--- |
| **Application Startup, Smart Data Load & Save/Exit** | Traces `Launcher` → `HelloApplication` startup, `DataManager.resolveDefaultPath()` fallback chain, UTF-8 Gson deserialization with lazy UUID generation, initial `07:00 – 20:00` time-grid render, and atomic save on `Save & Exit` or window close. | [docs/diagrams/sequence/ApplicationStartupAndPersistence.md](docs/diagrams/sequence/ApplicationStartupAndPersistence.md) |

### Core Task Management (CRUD & Duplication)
| Diagram | Description | File |
| :--- | :--- | :--- |
| **Task Creation** | Traces all 4 creation triggers (`+ New Task`, `Ctrl+N`, per-day `+`, empty time-slot double-click), single-modal guard, form validation, live/save conflict checking, atomic JSON persistence, auto-scroll highlight, and toast notification. | [docs/diagrams/sequence/TaskCreation.md](docs/diagrams/sequence/TaskCreation.md) |
| **Task Editing & Conflict Resolution** | Traces all 4 edit entry points, self-conflict exclusion (`excludeTaskId = live.getId()`), minute-normalized conflict checks, stable `Keep Editing` vs. `Save Anyway` confirmation, and in-modal transitions to Delete or Copy Task. | [docs/diagrams/sequence/TaskEditingAndConflictResolution.md](docs/diagrams/sequence/TaskEditingAndConflictResolution.md) |
| **Task Copying (Duplication)** | Traces all 3 copy triggers, independent deep-cloning with a new UUID (`TaskModel.copyWithNewId()`), immediate duplication for unscheduled tasks, and conflict-aware `Mode.COPY` editor flow for scheduled tasks. | [docs/diagrams/sequence/TaskCopying.md](docs/diagrams/sequence/TaskCopying.md) |
| **Task Deletion** | Traces all 3 deletion entry points, removal from `TaskManager`, immediate JSON persistence, conflict badge recalculation for remaining tasks, lane reclamation on the time-grid, and toast confirmation. | [docs/diagrams/sequence/TaskDeletion.md](docs/diagrams/sequence/TaskDeletion.md) |

### Scheduling, Navigation & Responsive UI
| Diagram | Description | File |
| :--- | :--- | :--- |
| **Drag-and-Drop Rescheduling & Unscheduling** | Traces JavaFX `Dragboard` drag initiation, drop handling on `Week` day columns and the sidebar `Unscheduled Tasks` drop zone, same-day no-op handling, and the 3-way conflict dialog (`Adjust Time`, `Move Anyway`, `Cancel`). | [docs/diagrams/sequence/DragAndDropRescheduling.md](docs/diagrams/sequence/DragAndDropRescheduling.md) |
| **Search, Location Filtering, Sidebar Sync & Responsive Resize** | Traces live non-mutating keyword search and `All` / `Campus` / `Home` filtering, Overview sidebar statistics/agenda refresh, window-width CSS breakpoint transitions, and manual sidebar toggling. | [docs/diagrams/sequence/SearchFilterAndSidebarSync.md](docs/diagrams/sequence/SearchFilterAndSidebarSync.md) |

---

## 4. State Machine Diagrams

| Diagram | Description | File |
| :--- | :--- | :--- |
| **Task Lifecycle** | Models valid states of a `TaskModel` / `Task` card: `Unscheduled`, `ScheduledClean`, `ScheduledConflicted`, transient `Highlighted` arrival flash, `BeingDragged`, and terminal `Deleted`. | [docs/diagrams/state/TaskLifecycle.md](docs/diagrams/state/TaskLifecycle.md) |
| **TaskEditor Modal Lifecycle** | Models `TaskEditor` states (`Closed`, `Opening`, `ActiveEditing` with validation error & live conflict sub-states, `ConfirmingConflict`, fade-out closing states, `editorOpen` guard, and `EDIT → COPY` handoff). | [docs/diagrams/state/TaskEditorModalState.md](docs/diagrams/state/TaskEditorModalState.md) |
| **Conflict Detection & Resolution Lifecycle** | Models slot evaluation (`SkipCheck` for unscheduled, self-excluded minute comparison), single vs. multiple conflict detection, and user resolution paths across modal save, copy, and drag-and-drop. | [docs/diagrams/state/ConflictResolutionState.md](docs/diagrams/state/ConflictResolutionState.md) |
| **Responsive Layout & Sidebar Visibility** | Models parallel state machines for the 4 window width breakpoints (`Compact`, `Standard`, `Desktop`, `Ultrawide`) and `Overview` sidebar visibility (`AutoHidden`, `AutoShown`, `ManualShown`, `ManualHidden`). | [docs/diagrams/state/ResponsiveLayoutState.md](docs/diagrams/state/ResponsiveLayoutState.md) |

---

## 5. Class Diagrams

| Diagram | Modules Covered | File |
| :--- | :--- | :--- |
| **Class Diagrams (3 Views)** | 1) Layered Architecture Overview across all packages; 2) Domain, Service, Repository & Utility (`model`, `repository`, `service`, `util`); 3) JavaFX UI Layer (`ui`, including legacy unused `HelloController` note). | [docs/diagrams/ClassDiagram.md](docs/diagrams/ClassDiagram.md) |

---

## 6. Diagram Maintenance Guidelines

To keep documentation accurate as **Schedule Assistant** evolves:

1. **Update diagrams in the same change as code edits**:
   - Adding/changing a user action → update `docs/diagrams/UseCase.md` and `HowToUse.md`.
   - Adding/changing a workflow or method call order → update or add a diagram in `docs/diagrams/sequence/` and register it in Section 3 above.
   - Adding a new entity status (e.g., task completion or reminders) → update `docs/diagrams/state/TaskLifecycle.md` or add a dedicated state diagram in `docs/diagrams/state/`.
   - Adding/renaming classes, interfaces, or fields → update `docs/diagrams/ClassDiagram.md`.
2. **Keep diagrams focused**: Avoid merging unrelated features into a single diagram; split large workflows into separate files under `docs/diagrams/sequence/` or `docs/diagrams/state/`.
3. **Verify relative links & Mermaid rendering**: Preview `.md` files on GitHub (or a Mermaid-enabled IDE preview) before merging to confirm valid syntax and working relative links.

---

*Back to main documentation: [README.md](README.md) · [HowToUse.md](HowToUse.md)*
