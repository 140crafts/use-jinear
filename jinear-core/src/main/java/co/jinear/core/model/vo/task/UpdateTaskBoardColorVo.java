package co.jinear.core.model.vo.task;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class UpdateTaskBoardColorVo {

    private String taskBoardId;
    private String color;
    private String performedBy;
    private String performedBySessionId;
}
