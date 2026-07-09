package schedule.assist.demo.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;

public class Week {

    private final String[] dayNames = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};

    public HBox createWeekView() {
        HBox weekRow = new HBox(10);
        weekRow.setAlignment(Pos.CENTER);
        weekRow.setPadding(new Insets(20));
        weekRow.setMaxWidth(Double.MAX_VALUE);

        // Lấy ngày hôm nay và tìm thứ 2 của tuần này
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY);

        for (int i = 0; i < 7; i++) {
            LocalDate date = monday.plusDays(i);
            boolean isToday = date.equals(today);
            weekRow.getChildren().add(createDayCard(dayNames[i], date, isToday));
        }

        return weekRow;
    }

    private VBox createDayCard(String dayName, LocalDate date, boolean isToday) {
        VBox card = new VBox(6);
        card.setPrefSize(180, 690);
        card.setAlignment(Pos.TOP_CENTER);

        if (isToday) {
            card.setStyle(
                    "-fx-background-color: #EBF4FF;" +
                            "-fx-background-radius: 10;" +
                            "-fx-border-color: #4A90E2;" +
                            "-fx-border-radius: 10;" +
                            "-fx-border-width: 2;" +
                            "-fx-padding: 10;"
            );
        } else {
            card.setStyle(
                    "-fx-background-color: white;" +
                            "-fx-background-radius: 10;" +
                            "-fx-border-color: #ddd;" +
                            "-fx-border-radius: 10;" +
                            "-fx-border-width: 1;" +
                            "-fx-padding: 10;"
            );
        }

        // Label tên thứ
        Label dayLabel = new Label(dayName);
        dayLabel.setStyle(
                "-fx-font-weight: bold;" +
                        "-fx-font-size: 14px;" +
                        "-fx-text-fill: " + (isToday ? "#4A90E2" : "#2c3e50") + ";"
        );

        // Label số ngày / tháng
        String dateStr = date.format(DateTimeFormatter.ofPattern("dd/MM"));
        Label dateLabel = new Label(dateStr);
        dateLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: " + (isToday ? "#4A90E2" : "#999") + ";" +
                        "-fx-font-weight: " + (isToday ? "bold" : "normal") + ";"
        );

        // Badge "Hôm nay" nếu là ngày hiện tại
        if (isToday) {
            Label badge = new Label("Hôm nay");
            badge.setStyle(
                    "-fx-background-color: #4A90E2;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-size: 10px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-background-radius: 8;" +
                            "-fx-padding: 2 8;"
            );
            card.getChildren().addAll(dayLabel, dateLabel, badge);
        } else {
            card.getChildren().addAll(dayLabel, dateLabel);
        }

        return card;
    }
}