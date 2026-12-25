package co.jinear.core.model.entity.project;

import co.jinear.core.converter.workspace.ProjectMemberRoleTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
// Star and order changes write every membership of the account. A full update would undo a star or a removal that another request saves at the same time.
@DynamicUpdate
@Table(name = "project_member")
public class ProjectMember extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "project_member_id")
    private String projectMemberId;

    @Column(name = "account_id")
    private String accountId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "project_id")
    private String projectId;

    @Convert(converter = ProjectMemberRoleTypeConverter.class)
    @Column(name = "role")
    private ProjectMemberRoleType role;

    @ColumnDefault("false")
    @Column(name = "is_starred", nullable = false)
    private Boolean isStarred = Boolean.FALSE;

    @Column(name = "order")
    private Integer order;

    @ManyToOne
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private Account account;

    @ManyToOne
    @JoinColumn(name = "workspace_id", insertable = false, updatable = false)
    private Workspace workspace;

    @ManyToOne
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

}
