package co.jinear.core.model.entity.workspace;

import co.jinear.core.converter.workspace.WorkspaceActivityTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

@Getter
@Setter
@Entity
@Table(name = "workspace_activity")
public class WorkspaceActivity extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "workspace_activity_id")
    private String workspaceActivityId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "task_id")
    private String taskId;

    @Column(name = "board_id")
    private String boardId;

    @Column(name = "notebook_id")
    private String notebookId;

    @Column(name = "note_id")
    private String noteId;

    @Column(name = "material_id")
    private String materialId;

    @Convert(converter = WorkspaceActivityTypeConverter.class)
    @Column(name = "activity_type")
    private WorkspaceActivityType type;

    @Column(name = "performed_by")
    private String performedBy;

    @Column(name = "performed_by_session_id")
    private String performedBySessionId;

    @Column(name = "related_object_id")
    private String relatedObjectId;

    @Column(name = "old_state")
    private String oldState;

    @Column(name = "new_state")
    private String newState;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "performed_by", insertable = false, updatable = false)
    private Account performedByAccount;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "performed_by_session_id", insertable = false, updatable = false)
    private SessionInfo performedBySession;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "related_object_id", insertable = false, updatable = false)
    private Account relatedAccount;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "task_id", insertable = false, updatable = false)
    private Task relatedTask;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "board_id", insertable = false, updatable = false)
    private TaskBoard taskBoard;

}
