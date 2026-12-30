package co.jinear.core.model.enumtype.account;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AccountType {

    USER(0),
    AGENT(1);

    private final int value;
}
