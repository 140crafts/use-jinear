package co.jinear.core.model.entity.project;

import co.jinear.core.converter.icon.AppIconEnumTypeConverter;
import co.jinear.core.converter.workspace.ProjectStateTypeConverter;
import co.jinear.core.converter.workspace.ProjectTaskVisibilityTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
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
public class Project extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "project_id")
    private String projectId;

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
    private ProjectVisibilityType visibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "join_method")
    private ProjectJoinMethodType joinMethod;

    @Convert(converter = ProjectTaskVisibilityTypeConverter.class)
    @Column(name = "task_visibility")
    private ProjectTaskVisibilityType taskVisibility;

    @Convert(converter = ProjectStateTypeConverter.class)
    @Column(name = "project_state")
    private ProjectStateType projectState;

    @Column(name = "icon")
    @Convert(converter = AppIconEnumTypeConverter.class)
    private AppIconEnumType icon;

    @Column(name = "icon_color")
    private String iconColor;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "workspace_id", insertable = false, updatable = false)
    private Workspace workspace;

    @OneToMany(mappedBy = "project")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<ProjectMember> projectMembers;

    @OneToMany(mappedBy = "project")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<ProjectWorkflowStatus> workflowStatuses;
}
