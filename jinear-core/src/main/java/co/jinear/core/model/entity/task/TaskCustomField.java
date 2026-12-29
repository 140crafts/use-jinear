package co.jinear.core.model.entity.task;

import co.jinear.core.converter.icon.AppIconEnumTypeConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "task_custom_field")
public class TaskCustomField extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_custom_field_id")
    private String taskCustomFieldId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Convert(converter = TaskCustomFieldTypeConverter.class)
    @Column(name = "field_type")
    private TaskCustomFieldType fieldType;

    @Column(name = "order")
    private Integer order;

    @Column(name = "allow_multiple_values")
    private Boolean allowMultipleValues;

    @Column(name = "members_can_add_options")
    private Boolean membersCanAddOptions;

    @Column(name = "max_decimal_places")
    private Integer maxDecimalPlaces;

    @Column(name = "required")
    private Boolean required;

    @Column(name = "show_on_card")
    private Boolean showOnCard;

    @Convert(converter = AppIconEnumTypeConverter.class)
    @Column(name = "icon")
    private AppIconEnumType icon;

    @Column(name = "icon_color")
    private String iconColor;
}
