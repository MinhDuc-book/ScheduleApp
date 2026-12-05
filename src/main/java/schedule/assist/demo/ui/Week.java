package schedule.assist.demo.ui;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import schedule.assist.demo.util.TimeUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Responsive 7-day hourly time-grid calendar (07:00 – 20:00).
 * Positions every task accurately at its scheduled hour regardless of earlier gaps,
 * draws aligned hourly/half-hourly gridlines and a synchronized time axis,
 * and handles overlapping tasks cleanly side-by-side without visual clipping.
 */
public class Week {

    public static final String[] DAY_NAMES = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    public static final int START_HOUR = 7;
    public static final int END_HOUR = 20;
    private static final double END_HOUR_SPAN = 14.5; // 07:00..20:00 + 1.5h footer buffer so 20:00 cards fit completely
    private static final double TIME_AXIS_WIDTH = 56.0;
    private static final double TOP_PADDING = 10.0;
    private static final double BOTTOM_PADDING = 10.0;
    private static final double MIN_HOUR_HEIGHT = 60.0;
    private static final double MAX_HOUR_HEIGHT = 86.0;
    private static final double ESTIMATED_CARD_HEIGHT = 76.0;
    private static final double CARD_SIDE_MARGIN = 6.0;
    private static final double LANE_GAP = 4.0;

    private final VBox boardShell = new VBox();
    private final GridPane headerGrid = new GridPane();
    private final GridPane bodyGrid = new GridPane();
    private final ScrollPane verticalScroll = new ScrollPane();
    private final Pane timeAxisPane = new Pane();

    private final Map<String, Pane> dayTimelinePanes = new LinkedHashMap<>();
    private final Map<String, Label> dayCountLabels = new LinkedHashMap<>();
    private final Map<String, List<Task>> currentTasksByDay = new LinkedHashMap<>();
    private final Map<String, Boolean> dayIsToday = new LinkedHashMap<>();

    private Consumer<String> onAddForDay = day -> {};
    private BiConsumer<String, String> onAddAtTime = (day, time) -> {};
    private BiConsumer<String, String> onTaskDropped = (taskId, targetDay) -> {};

    private double currentHourHeight = MIN_HOUR_HEIGHT;
    private String pendingHighlightTaskId = null;

    public Week() {
        for (String day : DAY_NAMES) {
            currentTasksByDay.put(day, List.of());
        }
        buildBoard();
    }

    public void setOnAddForDay(Consumer<String> onAddForDay) {
        this.onAddForDay = onAddForDay != null ? onAddForDay : day -> {};
    }

    public void setOnAddAtTime(BiConsumer<String, String> onAddAtTime) {
        this.onAddAtTime = onAddAtTime != null ? onAddAtTime : (d, t) -> {};
    }

    public void setOnTaskDropped(BiConsumer<String, String> onTaskDropped) {
        this.onTaskDropped = onTaskDropped != null ? onTaskDropped : (id, day) -> {};
    }

    public Region getWeekGrid() {
        return boardShell;
    }

    public String getCurrentWeekRangeLabel() {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);
        DateTimeFormatter startFmt = DateTimeFormatter.ofPattern("MMM d");
        DateTimeFormatter endFmt = DateTimeFormatter.ofPattern("MMM d, yyyy");
        return monday.format(startFmt) + " – " + sunday.format(endFmt);
    }

    private void buildBoard() {
        boardShell.getStyleClass().add("week-board-shell");
        boardShell.setMinWidth(1148);
        boardShell.setMaxWidth(Double.MAX_VALUE);
        boardShell.setMaxHeight(Double.MAX_VALUE);

        setupGridColumns(headerGrid);
        setupGridColumns(bodyGrid);

        headerGrid.getStyleClass().add("week-header-row");
        headerGrid.setMaxWidth(Double.MAX_VALUE);
        bodyGrid.setMaxWidth(Double.MAX_VALUE);

        // Top-left corner header for time axis
        Label timeHeaderLabel = new Label("TIME");
        timeHeaderLabel.getStyleClass().add("time-axis-header-label");
        HBox timeHeaderCell = new HBox(timeHeaderLabel);
        timeHeaderCell.getStyleClass().add("time-axis-header");
        timeHeaderCell.setMinWidth(TIME_AXIS_WIDTH);
        timeHeaderCell.setPrefWidth(TIME_AXIS_WIDTH);
        timeHeaderCell.setMaxWidth(TIME_AXIS_WIDTH);
        headerGrid.add(timeHeaderCell, 0, 0);

        // Left vertical time axis body
        timeAxisPane.getStyleClass().add("time-axis-column");
        timeAxisPane.setMinWidth(TIME_AXIS_WIDTH);
        timeAxisPane.setPrefWidth(TIME_AXIS_WIDTH);
        timeAxisPane.setMaxWidth(TIME_AXIS_WIDTH);
        bodyGrid.add(timeAxisPane, 0, 0);

        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY);

        for (int i = 0; i < 7; i++) {
            String dayName = DAY_NAMES[i];
            LocalDate date = monday.plusDays(i);
            boolean isToday = date.equals(today);
            boolean isLast = (i == 6);
            dayIsToday.put(dayName, isToday);

            HBox headerCell = createDayHeaderCell(dayName, date, isToday, isLast);
            GridPane.setHgrow(headerCell, Priority.ALWAYS);
            headerGrid.add(headerCell, i + 1, 0);

            Pane timelinePane = createDayTimelinePane(dayName, isToday, isLast);
            GridPane.setHgrow(timelinePane, Priority.ALWAYS);
            bodyGrid.add(timelinePane, i + 1, 0);
            dayTimelinePanes.put(dayName, timelinePane);
        }

        verticalScroll.setContent(bodyGrid);
        verticalScroll.getStyleClass().add("day-scroll");
        verticalScroll.setFitToWidth(true);
        verticalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        verticalScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(verticalScroll, Priority.ALWAYS);

        // Keep header columns & all 7 day columns pixel-equal even when Today pill or scrollbar is present
        verticalScroll.viewportBoundsProperty().addListener((obs, oldB, newB) -> {
            if (newB == null) return;
            double vpW = newB.getWidth();
            double vpH = newB.getHeight();
            if (vpW > 0) {
                headerGrid.setMaxWidth(vpW);
                headerGrid.setPrefWidth(vpW);
                applyEqualDayColumnWidths(vpW);
            }
            if (vpH > 0) {
                double computed = (vpH - TOP_PADDING - BOTTOM_PADDING) / END_HOUR_SPAN;
                double nextHourH = Math.max(MIN_HOUR_HEIGHT, Math.min(MAX_HOUR_HEIGHT, computed));
                if (Math.abs(nextHourH - currentHourHeight) > 0.5) {
                    currentHourHeight = nextHourH;
                    layoutAllTimelines();
                }
            }
        });

        // Re-layout cards & gridlines cleanly whenever column widths change
        bodyGrid.widthProperty().addListener((obs, oldW, newW) -> {
            if (newW != null && newW.doubleValue() > 0) {
                applyEqualDayColumnWidths(newW.doubleValue());
                layoutAllTimelines();
            }
        });

        boardShell.getChildren().setAll(headerGrid, verticalScroll);
        layoutAllTimelines();
    }

    private void setupGridColumns(GridPane grid) {
        grid.getColumnConstraints().clear();
        ColumnConstraints timeCol = new ColumnConstraints();
        timeCol.setMinWidth(TIME_AXIS_WIDTH);
        timeCol.setPrefWidth(TIME_AXIS_WIDTH);
        timeCol.setMaxWidth(TIME_AXIS_WIDTH);
        timeCol.setHgrow(Priority.NEVER);
        grid.getColumnConstraints().add(timeCol);

        for (int i = 0; i < 7; i++) {
            ColumnConstraints dayCol = new ColumnConstraints();
            dayCol.setHgrow(Priority.ALWAYS);
            dayCol.setFillWidth(true);
            dayCol.setMinWidth(150);
            grid.getColumnConstraints().add(dayCol);
        }
    }

    private void applyEqualDayColumnWidths(double totalGridWidth) {
        double eachW = Math.max(150.0, (totalGridWidth - TIME_AXIS_WIDTH) / 7.0);
        for (int i = 1; i <= 7; i++) {
            if (i < headerGrid.getColumnConstraints().size()) {
                ColumnConstraints hc = headerGrid.getColumnConstraints().get(i);
                hc.setPrefWidth(eachW);
                hc.setMaxWidth(eachW);
            }
            if (i < bodyGrid.getColumnConstraints().size()) {
                ColumnConstraints bc = bodyGrid.getColumnConstraints().get(i);
                bc.setPrefWidth(eachW);
                bc.setMaxWidth(eachW);
            }
        }
    }

    private HBox createDayHeaderCell(String dayName, LocalDate date, boolean isToday, boolean isLast) {
        Label dayLabel = new Label(dayName);
        dayLabel.getStyleClass().add("day-name");
        dayLabel.setMinWidth(Region.USE_PREF_SIZE);

        String dateStr = date.format(DateTimeFormatter.ofPattern("dd/MM"));
        Label dateLabel = new Label(dateStr);
        dateLabel.getStyleClass().add("day-date");
        dateLabel.setMinWidth(Region.USE_PREF_SIZE);

        HBox dayTitleLine = new HBox(6, dayLabel);
        dayTitleLine.setAlignment(Pos.CENTER_LEFT);
        if (isToday) {
            Label todayPill = new Label("Today");
            todayPill.getStyleClass().add("today-pill");
            todayPill.setMinWidth(Region.USE_PREF_SIZE);
            dayTitleLine.getChildren().add(todayPill);
        }

        VBox titleGroup = new VBox(2, dayTitleLine, dateLabel);
        titleGroup.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label countLabel = new Label("0");
        countLabel.getStyleClass().add("day-count-pill");
        countLabel.setMinWidth(Region.USE_PREF_SIZE);
        dayCountLabels.put(dayName, countLabel);

        Button quickAddBtn = new Button("+");
        quickAddBtn.getStyleClass().add("day-add-btn");
        quickAddBtn.setTooltip(new Tooltip("Add task on " + dayName));
        quickAddBtn.setOnAction(e -> onAddForDay.accept(dayName));

        HBox header = new HBox(6, titleGroup, spacer, countLabel, quickAddBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("day-header-cell");
        if (isToday) {
            header.getStyleClass().add("day-header-cell-today");
        }
        if (isLast) {
            header.getStyleClass().add("day-header-cell-last");
        }
        return header;
    }

    private Pane createDayTimelinePane(String dayName, boolean isToday, boolean isLast) {
        Pane pane = new Pane();
        pane.getStyleClass().add("day-timeline-pane");
        if (isToday) {
            pane.getStyleClass().add("day-timeline-today");
        }
        if (isLast) {
            pane.getStyleClass().add("day-timeline-pane-last");
        }
        pane.setMinWidth(150);

        // Double-click empty time slot to create a task at that hour (rounded to 30 min)
        pane.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && e.getTarget() == pane) {
                String clickedTime = yToSnappedTime(e.getY());
                onAddAtTime.accept(dayName, clickedTime);
            }
        });

        // Drag-and-Drop support for moving tasks between days
        pane.setOnDragOver(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasContent(Task.TASK_ID_FORMAT) || db.hasString()) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });

        pane.setOnDragEntered(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasContent(Task.TASK_ID_FORMAT) || db.hasString()) {
                if (!pane.getStyleClass().contains("day-timeline-drop-target")) {
                    pane.getStyleClass().add("day-timeline-drop-target");
                }
            }
            e.consume();
        });

        pane.setOnDragExited(e -> {
            pane.getStyleClass().remove("day-timeline-drop-target");
            e.consume();
        });

        pane.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            boolean success = false;
            String draggedTaskId = null;
            if (db.hasContent(Task.TASK_ID_FORMAT)) {
                draggedTaskId = String.valueOf(db.getContent(Task.TASK_ID_FORMAT));
            } else if (db.hasString()) {
                draggedTaskId = db.getString();
            }
            if (draggedTaskId != null && !draggedTaskId.isBlank()) {
                onTaskDropped.accept(draggedTaskId, dayName);
                success = true;
            }
            pane.getStyleClass().remove("day-timeline-drop-target");
            e.setDropCompleted(success);
            e.consume();
        });

        // Also re-layout when individual column width updates
        pane.widthProperty().addListener((obs, o, n) -> {
            if (n != null && n.doubleValue() > 0) {
                layoutDayColumn(dayName, n.doubleValue());
            }
        });

        return pane;
    }

    public void renderTasks(Map<String, List<Task>> tasksByDay, String highlightTaskId, boolean hasActiveFilter) {
        this.pendingHighlightTaskId = highlightTaskId;
        for (String day : DAY_NAMES) {
            List<Task> list = tasksByDay.getOrDefault(day, List.of());
            currentTasksByDay.put(day, new ArrayList<>(list));
            Label countLbl = dayCountLabels.get(day);
            if (countLbl != null) {
                countLbl.setText(String.valueOf(list.size()));
            }
        }
        layoutAllTimelines();
    }

    private double getTotalTimelineHeight() {
        return TOP_PADDING + END_HOUR_SPAN * currentHourHeight + BOTTOM_PADDING;
    }

    /**
     * Converts a task time string (e.g. "9:50", "13:30", "20:00") into an exact Y pixel position
     * on the 07:00 – 20:00 timeline. Times outside 07:00..20:00 are safely clamped to the edges.
     */
    public double timeToY(String timeStr) {
        int mins = TimeUtils.parseToMinutes(timeStr);
        if (mins < 0) {
            mins = START_HOUR * 60;
        }
        int clamped = Math.max(START_HOUR * 60, Math.min(END_HOUR * 60, mins));
        double hoursFromStart = (clamped - START_HOUR * 60) / 60.0;
        return TOP_PADDING + hoursFromStart * currentHourHeight;
    }

    private String yToSnappedTime(double y) {
        double hoursFromStart = (y - TOP_PADDING) / currentHourHeight;
        int rawMins = START_HOUR * 60 + (int) Math.round(hoursFromStart * 60.0);
        int snapped = ((rawMins + 15) / 30) * 30;
        int clamped = Math.max(START_HOUR * 60, Math.min(END_HOUR * 60, snapped));
        return String.format("%02d:%02d", clamped / 60, clamped % 60);
    }

    private void layoutAllTimelines() {
        double totalH = getTotalTimelineHeight();
        timeAxisPane.setMinHeight(totalH);
        timeAxisPane.setPrefHeight(totalH);
        timeAxisPane.setMaxHeight(totalH);
        renderTimeAxisLabels();

        double bodyW = bodyGrid.getWidth();
        double fallbackColW = bodyW > TIME_AXIS_WIDTH ? (bodyW - TIME_AXIS_WIDTH) / 7.0 : 165.0;

        for (String day : DAY_NAMES) {
            Pane pane = dayTimelinePanes.get(day);
            if (pane == null) continue;
            pane.setMinHeight(totalH);
            pane.setPrefHeight(totalH);
            pane.setMaxHeight(totalH);
            double colW = pane.getWidth() > 0 ? pane.getWidth() : fallbackColW;
            layoutDayColumn(day, colW);
        }

        if (pendingHighlightTaskId != null) {
            String targetId = pendingHighlightTaskId;
            pendingHighlightTaskId = null;
            scrollToAndHighlightTask(targetId);
        }
    }

    private void renderTimeAxisLabels() {
        timeAxisPane.getChildren().clear();
        for (int hour = START_HOUR; hour <= END_HOUR; hour++) {
            double y = TOP_PADDING + (hour - START_HOUR) * currentHourHeight;
            Label lbl = new Label(String.format("%02d:00", hour));
            lbl.getStyleClass().add("time-axis-label");
            lbl.setPrefWidth(TIME_AXIS_WIDTH);
            lbl.setAlignment(Pos.CENTER_RIGHT);
            lbl.setLayoutX(0);
            lbl.setLayoutY(y - 8);
            timeAxisPane.getChildren().add(lbl);
        }
    }

    private void layoutDayColumn(String dayName, double colWidth) {
        Pane pane = dayTimelinePanes.get(dayName);
        if (pane == null || colWidth <= 0) return;

        pane.getChildren().clear();

        // 1. Hourly solid gridlines + half-hour subtle dashed gridlines (07:00 – 20:00)
        Color hourColor = Color.web("#1E293B");
        Color halfColor = Color.web("#1E293B", 0.45);
        for (int hour = START_HOUR; hour <= END_HOUR; hour++) {
            double y = TOP_PADDING + (hour - START_HOUR) * currentHourHeight;
            Line hourLine = new Line(0, y, colWidth, y);
            hourLine.setStroke(hourColor);
            hourLine.setStrokeWidth(1.0);
            hourLine.getStyleClass().add("hour-grid-line");
            hourLine.setMouseTransparent(true);
            pane.getChildren().add(hourLine);

            if (hour < END_HOUR) {
                double halfY = y + currentHourHeight * 0.5;
                Line halfLine = new Line(0, halfY, colWidth, halfY);
                halfLine.setStroke(halfColor);
                halfLine.setStrokeWidth(1.0);
                halfLine.getStrokeDashArray().setAll(3.0, 5.0);
                halfLine.getStyleClass().add("half-hour-grid-line");
                halfLine.setMouseTransparent(true);
                pane.getChildren().add(halfLine);
            }
        }

        // 2. Current time indicator line on Today's column
        if (Boolean.TRUE.equals(dayIsToday.get(dayName))) {
            LocalTime now = LocalTime.now();
            int nowMins = now.getHour() * 60 + now.getMinute();
            if (nowMins >= START_HOUR * 60 && nowMins <= END_HOUR * 60 + 60) {
                double nowY = TOP_PADDING + ((nowMins - START_HOUR * 60) / 60.0) * currentHourHeight;
                Line nowLine = new Line(0, nowY, colWidth, nowY);
                nowLine.setStroke(Color.web("#3B82F6"));
                nowLine.setStrokeWidth(1.8);
                nowLine.getStyleClass().add("now-time-line");
                nowLine.setMouseTransparent(true);

                Circle dot = new Circle(4, nowY, 3.5);
                dot.setFill(Color.web("#3B82F6"));
                dot.getStyleClass().add("now-time-dot");
                dot.setMouseTransparent(true);

                pane.getChildren().addAll(nowLine, dot);
            }
        }

        // 3. Position task cards accurately by their scheduled time, resolving overlaps side-by-side
        List<Task> tasks = new ArrayList<>(currentTasksByDay.getOrDefault(dayName, List.of()));
        if (tasks.isEmpty()) {
            return;
        }
        tasks.sort(Comparator.comparingInt(t -> TimeUtils.sortKey(t.getTimeOfTask())));

        record PositionedTask(Task card, double y, double endY) {}
        List<PositionedTask> items = new ArrayList<>();
        for (Task card : tasks) {
            double y = timeToY(card.getTimeOfTask());
            items.add(new PositionedTask(card, y, y + ESTIMATED_CARD_HEIGHT));
        }

        // Group vertically overlapping cards into clusters
        List<List<PositionedTask>> clusters = new ArrayList<>();
        List<PositionedTask> currentCluster = new ArrayList<>();
        double clusterMaxEnd = -1;

        for (PositionedTask item : items) {
            if (currentCluster.isEmpty() || item.y() < clusterMaxEnd - 2.0) {
                currentCluster.add(item);
                clusterMaxEnd = Math.max(clusterMaxEnd, item.endY());
            } else {
                clusters.add(currentCluster);
                currentCluster = new ArrayList<>();
                currentCluster.add(item);
                clusterMaxEnd = item.endY();
            }
        }
        if (!currentCluster.isEmpty()) {
            clusters.add(currentCluster);
        }

        double usableW = Math.max(80.0, colWidth - CARD_SIDE_MARGIN * 2);

        for (List<PositionedTask> cluster : clusters) {
            List<Double> laneEnds = new ArrayList<>();
            List<Integer> assignedLanes = new ArrayList<>();

            for (PositionedTask item : cluster) {
                int chosenLane = -1;
                for (int l = 0; l < laneEnds.size(); l++) {
                    if (laneEnds.get(l) <= item.y() + 1.0) {
                        chosenLane = l;
                        laneEnds.set(l, item.endY());
                        break;
                    }
                }
                if (chosenLane == -1) {
                    chosenLane = laneEnds.size();
                    laneEnds.add(item.endY());
                }
                assignedLanes.add(chosenLane);
            }

            int totalLanes = Math.max(1, laneEnds.size());
            double laneW = (usableW - (totalLanes - 1) * LANE_GAP) / totalLanes;

            for (int i = 0; i < cluster.size(); i++) {
                PositionedTask item = cluster.get(i);
                int lane = assignedLanes.get(i);
                double x = CARD_SIDE_MARGIN + lane * (laneW + LANE_GAP);

                Task card = item.card();
                card.setMinWidth(0);
                card.setPrefWidth(laneW);
                card.setMaxWidth(laneW);
                card.setLayoutX(x);
                card.setLayoutY(item.y());
                pane.getChildren().add(card);
            }
        }
    }

    private void scrollToAndHighlightTask(String taskId) {
        for (String day : DAY_NAMES) {
            for (Task card : currentTasksByDay.getOrDefault(day, List.of())) {
                if (taskId.equals(card.getTaskId())) {
                    Platform.runLater(() -> {
                        double totalH = getTotalTimelineHeight();
                        double vpH = verticalScroll.getViewportBounds().getHeight();
                        if (totalH > vpH && totalH > 0) {
                            double targetY = Math.max(0.0, card.getLayoutY() - 40.0);
                            double vVal = Math.max(0.0, Math.min(1.0, targetY / (totalH - vpH)));
                            verticalScroll.setVvalue(vVal);
                        }
                        card.flashHighlight();
                    });
                    return;
                }
            }
        }
    }
}