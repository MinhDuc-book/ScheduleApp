package schedule.assist.demo.model;

import java.util.Objects;
import java.util.UUID;

public class TaskModel {
    private String id;
    private String titleTask = "Sự kiện";
    private String timeOfTask = "10:00";
    private String placeofTask = "GĐ3";
    private String noteOfTask = "Chuẩn bị laptop";
    private String dayOfWeek = "";

    private double layoutX;
    private double layoutY;

    public TaskModel() {}  // Gson cần cái này để deserialize

    public TaskModel(String title, String time, String place, String note, String dayOfWeek, double x, double y) {
        this(UUID.randomUUID().toString(), title, time, place, note, dayOfWeek, x, y);
    }

    public TaskModel(String id, String title, String time, String place, String note, String dayOfWeek, double x, double y) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
        this.titleTask = title != null ? title : "";
        this.timeOfTask = time != null ? time : "";
        this.placeofTask = place != null ? place : "";
        this.noteOfTask = note != null ? note : "";
        this.dayOfWeek = dayOfWeek != null ? dayOfWeek : "";
        this.layoutX = x;
        this.layoutY = y;
    }

    /**
     * Backward-compatible lazy ID assignment for legacy JSON entries that had no id field.
     */
    public String getId() {
        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
        }
        return id;
    }

    public void setId(String id) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
    }

    public String getDayOfWeek() {
        return dayOfWeek != null ? dayOfWeek : "";
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek != null ? dayOfWeek : "";
    }

    public String getTitleTask() {
        return titleTask != null ? titleTask : "";
    }

    public void setTitleTask(String titleTask) {
        this.titleTask = titleTask != null ? titleTask : "";
    }

    public String getTimeOfTask() {
        return timeOfTask != null ? timeOfTask : "";
    }

    public void setTimeOfTask(String timeOfTask) {
        this.timeOfTask = timeOfTask != null ? timeOfTask : "";
    }

    public String getPlaceofTask() {
        return placeofTask != null ? placeofTask : "";
    }

    public void setPlaceofTask(String placeofTask) {
        this.placeofTask = placeofTask != null ? placeofTask : "";
    }

    public String getNoteOfTask() {
        return noteOfTask != null ? noteOfTask : "";
    }

    public void setNoteOfTask(String noteOfTask) {
        this.noteOfTask = noteOfTask != null ? noteOfTask : "";
    }

    public double getLayoutX() {
        return this.layoutX;
    }

    public void setLayoutX(double layoutX) {
        this.layoutX = layoutX;
    }

    public double getLayoutY() {
        return this.layoutY;
    }

    public void setLayoutY(double layoutY) {
        this.layoutY = layoutY;
    }

    /**
     * Creates an independent deep copy of this task with a brand-new unique ID,
     * preserving all task metadata (title, time, place, note, dayOfWeek, coordinates).
     */
    public TaskModel copyWithNewId() {
        return new TaskModel(
                UUID.randomUUID().toString(),
                this.getTitleTask(),
                this.getTimeOfTask(),
                this.getPlaceofTask(),
                this.getNoteOfTask(),
                this.getDayOfWeek(),
                this.layoutX,
                this.layoutY
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskModel that)) return false;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }
}
