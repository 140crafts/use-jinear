package co.jinear.core.model.dto.account;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class AccountFlagDto extends BaseDto {
    private String accountFlagId;
    private String accountId;
    private AccountFlagType flagType;
    private Integer flagValue;
}
