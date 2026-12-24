package co.jinear.core.model.entity.account;

import co.jinear.core.converter.account.AccountFlagTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "account_flag")
public class AccountFlag extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "account_flag_id")
    private String accountFlagId;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Convert(converter = AccountFlagTypeConverter.class)
    @Column(name = "flag_type", nullable = false)
    private AccountFlagType flagType;

    @Column(name = "flag_value", nullable = false)
    private Integer flagValue;

    @JsonIgnore
    @ToString.Exclude
    @ManyToOne
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private Account account;
}
