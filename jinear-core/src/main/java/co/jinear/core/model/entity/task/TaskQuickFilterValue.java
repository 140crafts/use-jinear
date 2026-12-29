package co.jinear.core.model.entity.task;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterRelativeTimespanConverter;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.enumtype.task.TaskQuickFilterValueType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

@Getter
@Setter
@Entity
@Table(name = "task_quick_filter_value")
public class TaskQuickFilterValue extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_quick_filter_value_id")
    private String taskQuickFilterValueId;

    @Column(name = "task_quick_filter_id")
    private String taskQuickFilterId;

    @Convert(converter = TaskQuickFilterValueTypeConverter.class)
    @Column(name = "value_type")
    private TaskQuickFilterValueType valueType;

    @Column(name = "topic_id")
    private String topicId;

    @Column(name = "account_id")
    private String accountId;

    @Column(name = "is_current_account")
    private Boolean isCurrentAccount = Boolean.FALSE;

    @Column(name = "workflow_status_id")
    private String workflowStatusId;

    @Enumerated(EnumType.STRING)
    @Column(name = "workflow_state_group")
    private ProjectWorkflowStateGroup workflowStateGroup;

    @Convert(converter = TaskQuickFilterRelativeTimespanConverter.class)
    @Column(name = "relative_timespan")
    private TaskQuickFilterRelativeTimespan relativeTimespan;

    @Column(name = "timespan_start")
    private ZonedDateTime timespanStart;

    @Column(name = "timespan_end")
    private ZonedDateTime timespanEnd;

    @Column(name = "task_custom_field_id")
    private String taskCustomFieldId;

    @Column(name = "task_custom_field_option_id")
    private String taskCustomFieldOptionId;

    @Column(name = "boolean_value")
    private Boolean booleanValue;

    @Column(name = "number_from", precision = 24, scale = 6)
    private BigDecimal numberFrom;

    @Column(name = "number_to", precision = 24, scale = 6)
    private BigDecimal numberTo;

    @Column(name = "date_from")
    private LocalDate dateFrom;

    @Column(name = "date_to")
    private LocalDate dateTo;

    @ManyToOne
    @JoinColumn(name = "task_quick_filter_id", insertable = false, updatable = false)
    private TaskQuickFilter taskQuickFilter;
}
