package schedule.assist.demo.ui;

import javafx.scene.control.Button;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import schedule.assist.demo.service.TaskService;

import static schedule.assist.demo.ui.HelloApplication.SCREEN_H;
import static schedule.assist.demo.ui.HelloApplication.SCREEN_W;

public class AddTaskButton extends Button {

    private static final double BUTTON_SIZE = 55.0;

    private final String DEFAULT_STYLE =
            "-fx-background-color: #BBBBBB;" +
                    "-fx-background-radius: 30;" +
                    "-fx-text-fill: #000000;" +
                    "-fx-font-size: 28;" +
                    "-fx-font-weight: bold;" +
                    "-fx-cursor: hand;" +
                    "-fx-padding: 0;";

    private final String HOVER_STYLE =
            "-fx-background-color: #A0A0A0;" +
                    "-fx-background-radius: 30;" +
                    "-fx-text-fill: #000000;" +
                    "-fx-font-size: 28;" +
                    "-fx-font-weight: bold;" +
                    "-fx-cursor: hand;" +
                    "-fx-padding: 0;";

    public AddTaskButton(TaskService taskService) {
        super("+");

        this.setMinSize(BUTTON_SIZE, BUTTON_SIZE);
        this.setMaxSize(BUTTON_SIZE, BUTTON_SIZE);

        this.setStyle(DEFAULT_STYLE);

        // ── Glow xanh lá khi bình thường ─────────────────────────
        DropShadow defaultGlow = new DropShadow();
        defaultGlow.setOffsetX(0);
        defaultGlow.setOffsetY(0);
        defaultGlow.setRadius(15);
        defaultGlow.setSpread(0.3);
        this.setEffect(defaultGlow);

        // ── Glow mạnh hơn khi hover ───────────────────────────────
        DropShadow hoverGlow = new DropShadow();
        hoverGlow.setOffsetX(0);
        hoverGlow.setOffsetY(0);
        hoverGlow.setRadius(25);
        hoverGlow.setSpread(0.5);

        this.setOnMouseEntered(e -> {
            this.setStyle(HOVER_STYLE);
            this.setEffect(hoverGlow); //
        });

        this.setOnMouseExited(e -> {
            this.setStyle(DEFAULT_STYLE);
            this.setEffect(defaultGlow); //
        });

        // ── Tạo task mới ở giữa màn hình ─────────────────────────
        this.setOnAction(e -> {
            Task task = taskService.createTask();
            task.setLayoutX(SCREEN_W / 2 - 100);
            task.setLayoutY(SCREEN_H + 70);
        });
    }
}