package co.jinear.core.model.vo.task;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.ZonedDateTime;

@Getter
@Setter
@ToString
public class InitializeTaskBoardVo {

    private String workspaceId;
    private String projectId;
    private String ownerId;
    private String ownerSessionId;
    private String title;
    private ZonedDateTime dueDate;
    private String color;
}
