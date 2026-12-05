package schedule.assist.demo.ui;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import schedule.assist.demo.service.TaskService;

public class StopButton extends Button {

    public StopButton(TaskService taskService) {
        super("Save & Exit");
        this.getStyleClass().add("btn-secondary");
        this.setTooltip(new Tooltip("Save all tasks and close Schedule Assistant"));
        this.setOnAction(e -> {
            taskService.saveAll();
            Platform.exit();
        });
    }
}