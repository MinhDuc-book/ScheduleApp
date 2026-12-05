package schedule.assist.demo.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;

public class Week {

    private final String[] dayNames = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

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
                    "-fx-background-color: #2A3D4AFF;" +
                            "-fx-background-radius: 10;" +
                            "-fx-border-color: #4A90E2;" +
                            "-fx-border-radius: 10;" +
                            "-fx-border-width: 2;" +
                            "-fx-padding: 10;"
            );
        } else {
            card.setStyle(
                    "-fx-background-color: #2A3D4AFF;" +
                            "-fx-background-radius: 10;" +
                            "-fx-border-color: #00E8FF;" +   // viền cyan giống task
                            "-fx-border-radius: 10;" +
                            "-fx-border-width: 1;" +
                            "-fx-padding: 10;"
            );
        }

        DropShadow glow = new DropShadow();
        glow.setColor(Color.web("#00E8FF", 0.5)); // cyan, 50% opacity
        glow.setOffsetX(0);
        glow.setOffsetY(0);
        glow.setRadius(15);
        glow.setSpread(0.2); // nhẹ hơn task (task là 0.9) để không bị chói
        card.setEffect(glow);

        // Label tên thứ
        Label dayLabel = new Label(dayName);
        dayLabel.setStyle(
                "-fx-font-weight: bold;" +
                        "-fx-font-size: 14px;" +
                        "-fx-text-fill: " + (isToday ? "white" : "white") + ";"
        );

        // Label số ngày / tháng
        String dateStr = date.format(DateTimeFormatter.ofPattern("dd/MM"));
        Label dateLabel = new Label(dateStr);
        dateLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: " + (isToday ? "#4A90E2" : "#999") + ";" +
                        "-fx-font-weight: " + (isToday ? "bold" : "normal") + ";"
        );

        card.getChildren().addAll(dayLabel, dateLabel);

        return card;
    }
}