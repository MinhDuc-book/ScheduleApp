# State Machine Diagram: Responsive Layout & Sidebar Visibility

This document models the two coupled layout state machines managed by `HelloApplication.applyResponsiveLayout()` and `HelloApplication.setSidebarVisible()` across screen resolutions (`1024×700`, `1366×768`, `1920×1080`, `2560×1440`, `3440×1440`) and user sidebar toggles.

## 1. Window Breakpoint State (`scene.widthProperty`)

```mermaid
stateDiagram-v2
    [*] --> Compact : width <= 1199px
    [*] --> Standard : 1200px <= width <= 1759px
    [*] --> Desktop : 1760px <= width <= 2299px
    [*] --> Ultrawide : width >= 2300px

    Compact : CSS class bp-compact
    Compact : searchBox 175px, weekRangeBadge hidden
    Compact : Horizontal scroll enabled when board < 1160px

    Standard : CSS class bp-standard
    Standard : searchBox 240px, weekRangeBadge visible
    Standard : Fits 1366x768 edge-to-edge

    Desktop : CSS class bp-desktop
    Desktop : searchBox 280px, sidebar 285px
    Desktop : Fits 1920x1080 with Overview panel

    Ultrawide : CSS class bp-ultrawide
    Ultrawide : searchBox 310px, sidebar 320px
    Ultrawide : Workspace & TopBar centered at max 2200px

    Compact --> Standard : Resize > 1199px
    Standard --> Compact : Resize <= 1199px
    Standard --> Desktop : Resize > 1759px
    Desktop --> Standard : Resize <= 1759px
    Desktop --> Ultrawide : Resize > 2299px
    Ultrawide --> Desktop : Resize <= 2299px
```

## 2. Overview Sidebar Visibility State

```mermaid
stateDiagram-v2
    [*] --> AutoHidden : userSidebarOverride is null AND width < 1760px AND no unscheduled tasks
    [*] --> AutoShown : userSidebarOverride is null AND (width >= 1760px OR unscheduled tasks exist)

    AutoHidden --> AutoShown : Window resized >= 1760px OR unscheduled task exists
    AutoShown --> AutoHidden : Window resized < 1760px AND no unscheduled tasks exist

    AutoHidden --> ManualShown : User clicks "Overview" (userSidebarOverride = true)
    AutoShown --> ManualHidden : User clicks "Overview" (userSidebarOverride = false)

    ManualShown --> ManualHidden : User clicks "Overview" (userSidebarOverride = false)
    ManualHidden --> ManualShown : User clicks "Overview" (userSidebarOverride = true)

    ManualShown : Sidebar stays visible across resizes
    ManualShown : boardScroll recalculates fitToWidth >= 1160px

    ManualHidden : Sidebar stays hidden across resizes
    ManualHidden : boardScroll recalculates fitToWidth >= 1160px
```
