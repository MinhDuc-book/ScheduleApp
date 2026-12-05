package schedule.assist.demo.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

public class DeleteTaskButton extends Button {

    public DeleteTaskButton() {
        super("Delete");
        this.getStyleClass().add("btn-danger");
        this.setTooltip(new Tooltip("Delete this task"));
    }
}
