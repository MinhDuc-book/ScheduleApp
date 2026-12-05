# How to Use Schedule Assistant

This guide explains how to use every feature of **Schedule Assistant** from a user's perspective.

---

## 1. Getting Started

### Launching the Application
Launch Schedule Assistant using any of the following methods:
- Run `.\mvnw.cmd javafx:run` inside the `demo` folder.
- Run `java -jar target\demo-1.0-SNAPSHOT.jar` after building.
- Double-click `ScheduleAssistant.exe` inside `release_folder\ScheduleAssistant\` (if packaged).

On startup, Schedule Assistant automatically loads your saved tasks from `my_tasks.json`. On smaller laptop screens (`<= 1440px` wide), the window opens maximized automatically; on larger monitors, it opens centered at a balanced size and can be freely resized or dragged across monitors.

### Interface Overview

The main window is organized into four areas:

1. **Top Toolbar**:
   - **Brand & Current Week Badge**: Displays the app name and the current Monday–Sunday date range (automatically hidden on very narrow windows to preserve space).
   - **Search Box**: Filters visible tasks in real time across title, location, notes, time, and day.
   - **Location Filter Pills (`All` | `Campus` | `Home`)**: Shows all tasks, only campus/non-home tasks, or only `Home` tasks.
   - **`Overview` Button**: Toggles the right-hand Overview & Agenda sidebar on or off.
   - **`+ New Task` Button**: Opens the task creation modal.
   - **`Save & Exit` Button**: Saves all tasks to disk and closes the application cleanly.
2. **Weekly Time-Grid Board (`Mon` – `Sun`)**:
   - **Left `TIME` Axis**: Displays hourly markers from `07:00` to `20:00`.
   - **Day Column Headers**: Fixed at the top of the board, showing each day name (`Mon`–`Sun`), calendar date (`dd/MM`), a blue `Today` badge on the current day, a live task counter, and a `+` quick-add button.
   - **Hourly Grid Body**: Positions every scheduled task card at its exact start time along solid hour lines and dashed half-hour lines. Today's column also shows a blue horizontal line marking the current time (between `07:00` and `21:00`).
3. **Overview Sidebar (Right Panel)**:
   - Automatically appears on wider monitors (`>= 1760px`) or whenever you have unscheduled tasks, and can be toggled manually anytime via the **`Overview`** button.
   - Contains **Weekly Overview** counters (`Total Tasks`, `Today`, `Conflicts`), **Today's Agenda**, **Unscheduled Tasks** (when present), and a **Quick Actions** shortcut reference.
4. **Toast Notification Area (Bottom-Right)**:
   - Displays brief confirmation banners whenever you create, update, copy, move, or delete a task.

---

## 2. Managing Tasks

### 2.1. Creating a New Task

You can create a new task in **four ways**:
1. Click the **`+ New Task`** button in the top toolbar (defaults to today's day of week at `10:00`).
2. Press **`Ctrl + N`** anywhere in the main window (defaults to today at `10:00`).
3. Click the **`+`** button in any day column header (pre-selects that day at `10:00`).
4. **Double-click** an empty time slot inside any day column (pre-selects that day and the clicked time rounded to the nearest 30 minutes within `07:00 – 20:00`).

**Steps:**
1. Enter a **Title** *(required)*.
2. Choose a **Day of Week** pill (`Mon` – `Sun`), or select **`Unscheduled`** if you do not want to place it on a specific day yet.
3. Enter a **Time (HH:mm)** *(required)* in 24-hour format (e.g., `09:50`, `14:00`, `20:00`), or click one of the quick-time chips (`08:00`, `09:50`, `10:00`, `13:30`, `14:00`, `16:20`, `20:00`).
4. Enter a **Location / Place** (e.g., `GĐ4`, `GĐ3`, `Home`, `Room 406`), or click one of the quick chips (`Home`, `GĐ3`, `GĐ4`).
   - *Tip:* Any location containing the word **`Home`** (case-insensitive) is automatically styled with a **violet** accent and home icon; all other locations use a **cyan** campus accent and map-pin icon.
5. Optionally add multi-line **Notes**.
6. Click **`Create Task`** (or press `Enter` inside a text field, or `Ctrl + Enter` anywhere in the modal).

**What happens next:**
- If the time slot is free (or the task is `Unscheduled`), the task is saved immediately to `my_tasks.json`, appears at its scheduled hour on the grid, flashes briefly in green so you can spot it, updates the Overview sidebar, and shows a confirmation toast.
- Clicking **`Cancel`**, clicking the dark backdrop, or pressing **`Esc`** closes the dialog without adding a task.

---

### 2.2. Editing an Existing Task

You can open the **Edit Task** modal in **four ways**:
1. **Double-click** any task card on the weekly board.
2. Click the **pencil (Edit)** icon in the top-right corner of a task card.
3. **Right-click** a task card and choose **`Edit Task`**.
4. Click any task row inside the sidebar's **`Today's Agenda`** list.

**Steps:**
1. Modify any field: Title, Day of Week, Time, Location / Place, or Notes.
2. Click **`Save Changes`** (or press `Enter` / `Ctrl + Enter`).
3. To discard your edits, click **`Cancel`**, click outside the modal, or press **`Esc`**.

**Notes:**
- Editing a task without changing its day or time will **never** trigger a false conflict against itself.
- From the Edit modal footer, you can also directly click **`Delete`** or **`Copy Task`**.

---

### 2.3. Copying (Duplicating) a Task

The **Copy Task** feature creates a completely independent copy of an existing task inheriting its title, time, location, notes, and day.

You can copy a task in **three ways**:
1. Click the **Copy** icon (two overlapping squares) in the top-right corner of any task card.
2. **Right-click** a task card and choose **`Copy Task`**.
3. Open a task for editing and click **`Copy Task`** in the bottom-left of the modal.

**What happens next:**
- **When copying a scheduled task (on `Mon` – `Sun`)**:
  - Because the original task already occupies that day and time slot, Schedule Assistant opens the **Copy Task** modal pre-filled with all of the original task's details and immediately displays an amber **Scheduling Conflict Detected** banner.
  - Simply click another **Day of Week** pill (for example, switching `Mon` → `Wed`) or adjust the **Time**, and the conflict banner clears automatically.
  - Click **`Save Copy`** to create the new independent task (or confirm saving in the same slot if intentional).
- **When copying an unscheduled task**:
  - Because unscheduled tasks do not occupy a day/time slot, the duplicate is created immediately without conflict, saved to disk, highlighted, and confirmed with a toast message.

**Data Independence:**
- Editing or deleting the original task never affects the copy, and editing or deleting the copy never affects the original.

---

### 2.4. Deleting a Task

You can delete a task in **three ways**:
1. Click the **Trash** icon in the top-right corner of a task card.
2. **Right-click** a task card and choose **`Delete Task`**.
3. Open the task in the **Edit Task** modal and click **`Delete`**.

**What happens next:**
- The task is removed immediately from the board and `my_tasks.json`, the sidebar statistics update, and a confirmation toast appears.

---

### 2.5. Moving Tasks via Drag-and-Drop

You can reschedule a task to a different day without opening the editor:

1. Press and hold the left mouse button on any task card and drag it horizontally over another day column (`Mon` – `Sun`). The target day column highlights with a bright blue border.
2. Release the mouse button to drop the task.
   - The task keeps its original scheduled time and metadata while moving to the new day.
   - Dropping a task back onto its own current day makes no change and triggers no conflict warning.
3. **Unscheduling via Drag-and-Drop**: When the Overview sidebar is visible and shows the `UNSCHEDULED TASKS` section, you can also drag a scheduled task onto that section to remove its day assignment.

---

## 3. Handling Scheduling Conflicts

Schedule Assistant actively protects your schedule from accidental double-bookings on the same day and exact minute (e.g., `9:50` and `09:50` are recognized as identical).

### Inside the Create / Edit / Copy Modal
- As soon as you select a day and time already occupied by one or more other tasks, an amber **Scheduling Conflict Detected** banner appears inside the modal listing every conflicting task, and the time input highlights in amber.
- Your typed time is **never reset automatically**.
- If you click **Save** while a conflict exists, a confirmation dialog appears with two options:
  - **`Keep Editing`** *(default)*: Closes only the warning dialog and returns focus to the Time field with all your entries intact so you can adjust the day or time.
  - **`Save Anyway`**: Explicitly saves the task in the occupied slot.

### During Drag-and-Drop
- If you drop a task onto a day where another task already occupies the same time, a warning dialog offers three choices:
  - **`Adjust Time`** *(default)*: Opens the Edit modal pre-set to the destination day with the conflict banner visible so you can pick a free time.
  - **`Move Anyway`**: Completes the move and marks both overlapping cards with a conflict badge.
  - **`Cancel`**: Leaves the task on its original day unchanged.

### Visual Conflict Indicators
- Any tasks sharing the same day and minute display an amber border, a **`Time conflict`** badge on the card, and are counted in the sidebar's **Conflicts** stat card (colored amber when `> 0`, green when `0`).
- On the hourly grid, overlapping cards automatically appear **side-by-side** in the same time slot so both remain readable and clickable.

---

## 4. Search, Filtering, Inspection & Overview Sidebar

### Searching Tasks
- Type into the top toolbar search box (`Search tasks, places, notes...`) to filter the weekly board instantaneously.
- Search matches case-insensitively against task **title**, **location**, **notes**, **time**, and **day**.
- Click the **`✕`** button inside the search box to clear your query.

### Filtering by Location (`All` / `Campus` / `Home`)
- **`All`**: Displays all scheduled tasks.
- **`Campus`**: Displays all tasks whose location does not contain `"Home"`.
- **`Home`**: Displays only tasks whose location contains `"Home"` (case-insensitive).
- Search and location filters can be combined; they only filter what is displayed and never delete or modify your saved tasks.

### Viewing Full Details & Notes
- If a task has a custom note (anything other than empty or the default text `"Note"`), a 1-line preview appears directly on the card.
- Hover your mouse over any task card for ~0.5 seconds to view a tooltip containing the full title, time, day, location, complete multi-line note, and conflict status.

### Using the Overview Sidebar
- Click **`Overview`** in the top toolbar to show or hide the right-hand sidebar at any time.
- **Weekly Overview**: Shows total tasks across the week, tasks scheduled for today, and the count of tasks currently in conflict.
- **Today's Agenda**: Lists today's tasks in chronological order — click any row to edit it immediately.
- **Unscheduled Tasks**: Appears automatically whenever any task has no assigned day (`Unscheduled`), allowing you to edit, copy, delete, or drag it onto a day column.

---

## 5. Keyboard Shortcuts

| Shortcut | Context | Action |
| :--- | :--- | :--- |
| **`Ctrl + N`** | Main window | Open **Create New Task** modal (defaulting to today) |
| **`Double-click`** | Task card | Open **Edit Task** modal |
| **`Double-click`** | Empty time slot on grid | Open **Create New Task** modal for that day & snapped 30-min time |
| **`Right-click`** | Task card | Open context menu (`Edit Task`, `Copy Task`, `Delete Task`) |
| **`Enter`** | Modal text field (`Title`, `Time`, `Place`) | Validate and save |
| **`Ctrl + Enter`** | Anywhere inside modal (including `Notes`) | Validate and save |
| **`Esc`** | Inside modal | Cancel and close modal without saving |

---

## 6. Validation Rules & Restrictions

- **Title**: Cannot be empty or whitespace-only.
- **Time**: Must be a valid 24-hour clock time in `H:mm` or `HH:mm` format (`00:00` through `23:59`). Invalid inputs (such as `25:00` or `abc`) show an inline red error banner and prevent saving.
- **Display Range (`07:00 – 20:00`)**: Tasks outside `07:00 – 20:00` (for example, `06:00` or `21:30`) are still valid and saved with their exact time, but their card position on the weekly grid is clamped safely to the top (`07:00`) or bottom (`20:00`) edge so they remain visible.

---

## 7. Troubleshooting

### I don't see my old tasks when launching the app
- Schedule Assistant automatically searches for a non-empty `my_tasks.json` in:
  1. Your current working directory (`./my_tasks.json`)
  2. `./demo/my_tasks.json`
  3. The parent directory of the compiled JAR/classes folder
- Make sure your `my_tasks.json` file is in the `demo` folder (or alongside `ScheduleAssistant.exe` when running the packaged app) and contains valid JSON.

### The window feels cramped or horizontal scrolling appears
- Below `1160px` available board width (for example, on a narrow half-screen window or when the Overview sidebar is opened on a `1366×768` laptop), the board enables horizontal scrolling instead of squishing task cards. Close the **Overview** sidebar or widen the window to view all 7 days at once.

### My changes didn't save after a sudden power loss
- Schedule Assistant writes to `my_tasks.json` automatically via an atomic temp-file swap after every create, edit, copy, drag-move, and delete action, and again when you click **`Save & Exit`** or close the window. Always ensure the folder containing `my_tasks.json` is writable by your user account.

### A task shows a "Time conflict" badge
- Two or more tasks on the same day share the exact same hour and minute. Double-click either card to adjust its day or time; once the slot is unique, the badge clears automatically.
