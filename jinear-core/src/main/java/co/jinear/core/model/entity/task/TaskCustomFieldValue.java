package co.jinear.core.model.entity.task;

import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.account.Account;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "task_custom_field_value")
public class TaskCustomFieldValue extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "task_custom_field_value_id")
    private String taskCustomFieldValueId;

    @Column(name = "task_id")
    private String taskId;

    @Column(name = "task_custom_field_id")
    private String taskCustomFieldId;

    @Column(name = "text_value")
    private String textValue;

    @Column(name = "number_value", precision = 24, scale = 6)
    private BigDecimal numberValue;

    @Column(name = "date_value")
    private LocalDate dateValue;

    @Column(name = "boolean_value")
    private Boolean booleanValue;

    @Column(name = "option_id")
    private String optionId;

    @Column(name = "account_id")
    private String accountId;

    @ManyToOne
    @JoinColumn(name = "task_custom_field_id", insertable = false, updatable = false)
    private TaskCustomField taskCustomField;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "option_id", insertable = false, updatable = false)
    private TaskCustomFieldOption option;

    @ManyToOne
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", insertable = false, updatable = false)
    private Task task;
}
