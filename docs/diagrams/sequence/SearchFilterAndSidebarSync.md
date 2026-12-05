# Sequence Diagram: Search, Location Filtering, Sidebar Sync & Responsive Resize

This diagram documents two closely coupled interactive view workflows:
1. Non-destructive real-time keyword search and location filtering (`All` / `Campus` / `Home`) paired with sidebar synchronization.
2. Dynamic multi-monitor responsive layout adaptation when resizing the window or toggling the Overview sidebar.

```mermaid
sequenceDiagram
    actor User
    participant TopBar as HelloApplication (TopBar)
    participant Service as TaskServiceImpl
    participant Manager as TaskManager
    participant Week as Week
    participant Sidebar as HelloApplication (Sidebar)

    Note over User,Sidebar: Flow A — Live Search & Location Filtering

    alt User types in Search box or clicks Clear (✕)
        User->>TopBar: Change searchInput text
        TopBar->>TopBar: Toggle visibility of clearSearchBtn
        TopBar->>Service: setFilter(searchQuery, selectedPlaceFilter)
    else User clicks Location Filter Pill (All / Campus / Home)
        User->>TopBar: Select ToggleButton in filterGroup
        TopBar->>Service: setFilter(searchQuery, placeValue)
    end

    Service->>Service: Normalize searchQuery (trimmed, lowercase) & store placeFilter
    Service->>Service: refreshUI(null)
    loop For each day in Mon..Sun
        Service->>Manager: getTasksForDay(day)
        loop For each TaskModel in day
            Service->>Service: matchesFilter(model) (placeFilter + keyword across title/place/note/time/day)
            opt Matches active filter
                Service->>Manager: hasConflict(model) (evaluated against ALL tasks)
                Service->>Service: buildCard(model)
            end
        end
    end
    Service->>Week: renderTasks(filteredCardsByDay, null, hasFilter)
    Week->>Week: Update day count pills & layoutAllTimelines()
    Service->>Sidebar: onDataChanged -> refreshSidebar()
    Sidebar->>Manager: getAll(), getTasksForDay(today), getUnscheduledTasks()
    Sidebar->>Sidebar: Update Total/Today/Conflicts stats, Today's Agenda, Unscheduled list

    Note over User,Sidebar: Flow B — Window Resize & Overview Sidebar Toggle

    alt User resizes window / moves across monitors
        User->>TopBar: Resize Stage / Scene
        TopBar->>TopBar: applyResponsiveLayout(newWidth)
        TopBar->>TopBar: Swap CSS breakpoint (bp-compact / bp-standard / bp-desktop / bp-ultrawide)
        TopBar->>TopBar: Adjust searchBox width & weekRangeBadge visibility
        TopBar->>TopBar: boardScroll.setFitToWidth(availableBoardW >= 1160)
        opt userSidebarOverride == null
            TopBar->>Sidebar: Auto-show if width >= 1760 or unscheduled tasks exist
        end
        Week->>Week: viewportBounds / width listener -> applyEqualDayColumnWidths() & adapt hourHeight (60-86px)
        Week->>Week: layoutAllTimelines()
    else User clicks "Overview" button
        User->>TopBar: Click sidebarToggleBtn
        TopBar->>TopBar: userSidebarOverride = !sidebarVisible
        TopBar->>Sidebar: setSidebarVisible(userSidebarOverride)
        TopBar->>TopBar: Recalculate boardScroll.setFitToWidth(availableBoardW >= 1160)
    end
```
