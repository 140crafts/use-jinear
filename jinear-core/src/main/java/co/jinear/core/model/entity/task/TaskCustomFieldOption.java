package co.jinear.core.model.entity.task;

import co.jinear.core.model.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "task_custom_field_option")
public class TaskCustomFieldOption extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_custom_field_option_id")
    private String taskCustomFieldOptionId;

    @Column(name = "task_custom_field_id")
    private String taskCustomFieldId;

    @Column(name = "label")
    private String label;

    @Column(name = "color")
    private String color;

    @Column(name = "order")
    private Integer order;
}
