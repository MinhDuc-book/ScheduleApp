package schedule.assist.demo.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import schedule.assist.demo.service.TaskService;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

public class AddTaskButton extends Button {

    public AddTaskButton(TaskService taskService) {
        super("+ New Task");
        this.getStyleClass().add("btn-primary");
        this.setTooltip(new Tooltip("Create a new task (Ctrl+N)"));
        this.setOnAction(e -> {
            String today = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            taskService.openCreateDialog(today);
        });
    }
}