package schedule.assist.demo.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;

public class Week {

    private final String[] dayNames = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    public HBox createWeekView() {
        HBox weekRow = new HBox(10);
        weekRow.setAlignment(Pos.CENTER);
        weekRow.setPadding(new Insets(40));
        weekRow.setMaxWidth(Double.MAX_VALUE);

        for (int i = 0; i < 7; i++) {
            VBox card = createDayCard(dayNames[i]);
            HBox.setHgrow(card, Priority.ALWAYS); // giãn đều theo chiều ngang
            weekRow.getChildren().add(card);
        }

        return weekRow;
    }

    private VBox createDayCard(String dayName) {
        VBox card = new VBox(10);
        card.setPrefSize(180, 670);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setAlignment(Pos.TOP_CENTER);
        card.setStyle(
                "-fx-background-color: #BBBBBB;" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 10;"
        );

        // ── Glow effect cho viền ──────────────────────────────
        DropShadow glow = new DropShadow();
        glow.setOffsetX(0);
        glow.setOffsetY(5);
        glow.setRadius(14);
        glow.setSpread(0.0);
        card.setEffect(glow);

        Label label = new Label(dayName);
        label.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #000000;");

        card.getChildren().add(label);
        return card;
    }
}