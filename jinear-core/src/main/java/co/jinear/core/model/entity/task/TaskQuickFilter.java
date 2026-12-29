package co.jinear.core.model.entity.task;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.SQLRestriction;

import java.util.Set;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "task_quick_filter")
public class TaskQuickFilter extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_quick_filter_id")
    private String taskQuickFilterId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "name")
    private String name;

    @Convert(converter = TaskQuickFilterTypeConverter.class)
    @Column(name = "quick_filter_type")
    private TaskQuickFilterType quickFilterType;

    @Column(name = "order")
    private Integer order;

    @Column(name = "is_hidden")
    private Boolean isHidden = Boolean.FALSE;

    @OneToMany(mappedBy = "taskQuickFilter")
    @SQLRestriction("passive_id is null")
    @OrderBy("taskQuickFilterValueId ASC")
    private Set<TaskQuickFilterValue> activeValues;
}
