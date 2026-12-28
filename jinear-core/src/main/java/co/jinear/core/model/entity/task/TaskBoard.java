package co.jinear.core.model.entity.task;

import co.jinear.core.converter.task.TaskBoardStateTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.SQLRestriction;

import java.time.ZonedDateTime;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "task_board")
public class TaskBoard extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_board_id")
    private String taskBoardId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "owner_id")
    private String ownerId;

    @Column(name = "title")
    private String title;

    @Column(name = "due_date")
    private ZonedDateTime dueDate;

    @Column(name = "state")
    @Convert(converter = TaskBoardStateTypeConverter.class)
    private TaskBoardStateType state;

    @Column(name = "color")
    private String color;

    @OneToMany(mappedBy = "taskBoard")
    @SQLRestriction("passive_id is null")
    @OrderBy("order asc")
    private Set<TaskBoardEntry> taskListEntries;
}
