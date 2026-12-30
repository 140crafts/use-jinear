package co.jinear.core.model.entity.account;

import co.jinear.core.converter.account.AccountTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.account.AccountType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.SQLRestriction;

import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "account")
public class Account extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "account_id")
    private String accountId;

    @Column(name = "email")
    private String email;

    @Column(name = "email_confirmed")
    private Boolean emailConfirmed;

    @Enumerated(EnumType.STRING)
    @Column(name = "locale_type")
    private LocaleType localeType;

    @Column(name = "time_zone")
    private String timeZone;

    @Column(name = "ghost")
    private Boolean ghost;

    @Convert(converter = AccountTypeConverter.class)
    @Column(name = "account_type")
    private AccountType accountType;

    @OneToMany(mappedBy = "account")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<AccountRole> roles;

    @OneToMany(mappedBy = "account")
    @SQLRestriction("passive_id is null")
    @OrderBy("createdDate ASC")
    private Set<AccountFlag> accountFlags;

    @OneToOne(mappedBy = "account")
    private Username username;

    @OneToOne(mappedBy = "account")
    private AccountPassword accountPassword;

    @OneToOne(mappedBy = "account")
    private AccountProfileMedia accountProfileMedia;

}
