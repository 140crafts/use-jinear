package co.jinear.core.model.request.account;

import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class AccountTourStateUpdateRequest extends BaseRequest {
    @NotNull
    private AccountTourState tourState;
}
