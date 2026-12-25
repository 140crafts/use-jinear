package co.jinear.core.model.entity.team;

import co.jinear.core.converter.workspace.TeamStateTypeConverter;
import co.jinear.core.converter.workspace.TeamTaskVisibilityTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.team.TeamJoinMethodType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamVisibilityType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.hibernate.annotations.SQLRestriction;

import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "project")
public class Team extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "project_id")
    private String teamId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "initialized_by")
    private String initializedBy;

    @Column(name = "name")
    private String name;

    @Column(name = "tag")
    private String tag;

    @Column(name = "username")
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility")
    private TeamVisibilityType visibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "join_method")
    private TeamJoinMethodType joinMethod;

    @Convert(converter = TeamTaskVisibilityTypeConverter.class)
    @Column(name = "task_visibility")
    private TeamTaskVisibilityType taskVisibility;

    @Convert(converter = TeamStateTypeConverter.class)
    @Column(name = "project_state")
    private TeamStateType teamState;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "workspace_id", insertable = false, updatable = false)
    private Workspace workspace;

    @OneToMany(mappedBy = "team")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<TeamMember> teamMembers;

    @OneToMany(mappedBy = "team")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<TeamWorkflowStatus> workflowStatuses;
}
